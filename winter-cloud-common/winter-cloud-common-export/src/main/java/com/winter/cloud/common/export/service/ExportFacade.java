package com.winter.cloud.common.export.service;

import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.constant.HttpStatus;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.uuid.IdUtils;
import com.winter.cloud.common.export.config.ExportProperties;
import com.winter.cloud.common.export.domain.ExportMode;
import com.winter.cloud.common.export.domain.ExportProgressReporter;
import com.winter.cloud.common.export.domain.ExportSubmitResult;
import com.winter.cloud.common.export.domain.ExportTaskInfo;
import com.winter.cloud.common.export.domain.ExportTaskStatus;
import com.winter.cloud.common.export.handler.ExportHandler;
import com.winter.cloud.common.export.store.ExportTaskStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;

import javax.servlet.http.HttpServletResponse;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 导出门面：同步写响应 / 异步任务落盘 + 进度查询 / 下载。
 * <p>
 * 业务侧实现 {@link ExportHandler} 并注册为 Spring Bean 即可。
 * </p>
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ExportFacade {

    private static final Logger log = LoggerFactory.getLogger(ExportFacade.class);

    private final ExportProperties properties;
    private final ExportTaskStore taskStore;
    private final ExportFileService fileService;
    private final TaskExecutor exportExecutor;
    private final Map<String, ExportHandler> handlerMap;

    public ExportFacade(ExportProperties properties,
                        ExportTaskStore taskStore,
                        ExportFileService fileService,
                        TaskExecutor exportExecutor,
                        List<ExportHandler> handlers) {
        this.properties = properties;
        this.taskStore = taskStore;
        this.fileService = fileService;
        this.exportExecutor = exportExecutor;
        this.handlerMap = handlers == null
                ? new ConcurrentHashMap<>()
                : handlers.stream().collect(Collectors.toMap(ExportHandler::bizType, Function.identity(), (a, b) -> a));
    }

    public ExportHandler requireHandler(String bizType) {
        ExportHandler handler = handlerMap.get(bizType);
        if (handler == null) {
            throw new ServiceException("未注册的导出业务类型: " + bizType);
        }
        return handler;
    }

    /**
     * 按预估行数自动选择同步或异步。
     * <ul>
     *   <li>同步：直接写入 response，返回 mode=SYNC</li>
     *   <li>异步：提交任务并返回 taskId</li>
     * </ul>
     */
    public <Q, T> ExportSubmitResult exportAuto(String bizType, Q query, Long userId, HttpServletResponse response) {
        ExportHandler<Q, T> handler = requireHandler(bizType);
        ExportMode mode = decideMode(handler, query);
        if (mode == ExportMode.SYNC) {
            exportSync(handler, query, response);
            return ExportSubmitResult.syncDone();
        }
        return ExportSubmitResult.async(submitAsync(handler, query, userId));
    }

    /** 强制同步导出到 HTTP 响应（EasyExcel 流式写出） */
    public <Q, T> void exportSync(ExportHandler<Q, T> handler, Q query, HttpServletResponse response) {
        if (handler == null || response == null) {
            throw new ServiceException("导出参数不能为空");
        }
        try {
            String fileName = normalizeFileName(handler.fileName(query));
            String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + encoded);
            response.addHeader(Constants.RESP_ACCESS_CONTROL_EXPOSE_HEADERS, Constants.RESP_HEADER_CODE);
            response.addHeader(Constants.RESP_HEADER_CODE, String.valueOf(HttpStatus.SUCCESS));
            // 与异步共用 writeExcel，保证 EasyExcel + 进度回调一致
            handler.writeExcel(query, response.getOutputStream(), ExportProgressReporter.NOOP, null, properties.getFetchSize());
            response.getOutputStream().flush();
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("同步导出失败 bizType={}", handler.bizType(), e);
            throw new ServiceException("导出失败: " + e.getMessage());
        }
    }

    /** 强制异步导出，立即返回任务 */
    public <Q, T> ExportTaskInfo submitAsync(String bizType, Q query, Long userId) {
        return submitAsync(requireHandler(bizType), query, userId);
    }

    public <Q, T> ExportTaskInfo submitAsync(ExportHandler<Q, T> handler, Q query, Long userId) {
        if (handler == null) {
            throw new ServiceException("导出处理器不能为空");
        }
        if (userId != null && properties.getMaxRunningPerUser() > 0) {
            long active = taskStore.countActiveByUser(userId);
            if (active >= properties.getMaxRunningPerUser()) {
                throw new ServiceException("导出任务过多，请稍后再试");
            }
        }
        String taskId = IdUtils.fastSimpleUUID();
        ExportTaskInfo task = new ExportTaskInfo();
        task.setTaskId(taskId);
        task.setBizType(handler.bizType());
        task.setUserId(userId);
        task.setStatus(ExportTaskStatus.PENDING);
        task.setProgress(0);
        task.setFileName(normalizeFileName(handler.fileName(query)));
        task.setCreateTime(System.currentTimeMillis());
        Long estimate = null;
        try {
            estimate = handler.estimateCount(query);
        } catch (Exception e) {
            log.warn("预估导出行数失败 bizType={}: {}", handler.bizType(), e.getMessage());
        }
        task.setTotalRows(estimate);
        taskStore.save(task);

        final Long estimateFinal = estimate;
        exportExecutor.execute(() -> runAsyncJob(handler, query, taskId, estimateFinal));
        return task;
    }

    public ExportTaskInfo getTask(String taskId) {
        return getTask(taskId, null);
    }

    /**
     * 查询任务；userId 非空时校验归属。
     */
    public ExportTaskInfo getTask(String taskId, Long userId) {
        ExportTaskInfo task = taskStore.get(taskId);
        if (task == null) {
            throw new ServiceException("导出任务不存在或已过期");
        }
        if (userId != null && task.getUserId() != null && !userId.equals(task.getUserId())) {
            throw new ServiceException("无权查看该导出任务");
        }
        return task;
    }

    /**
     * 下载已完成的导出文件；会校验归属用户（userId 非空时）。
     * filePath 存的是对象存储访问地址，任意节点均可下载。
     */
    public void download(String taskId, Long userId, HttpServletResponse response) {
        ExportTaskInfo task = getTask(taskId, userId);
        if (task.getStatus() != ExportTaskStatus.SUCCESS) {
            throw new ServiceException("导出未完成或已失败");
        }
        if (StringUtils.isEmpty(task.getFilePath())) {
            throw new ServiceException("导出文件不存在");
        }
        try {
            String encoded = URLEncoder.encode(task.getFileName(), StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + encoded);
            fileService.downloadTo(task.getFilePath(), response.getOutputStream());
            response.getOutputStream().flush();
            // 默认下载后删除对象：每次导出均为独立 task，条件也可能不同
            if (properties.isDeleteAfterDownload()) {
                fileService.deleteStoredQuietly(task.getFilePath());
                task.setFilePath(null);
                taskStore.save(task);
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("下载导出文件失败 taskId={}", taskId, e);
            throw new ServiceException("下载失败");
        }
    }

    public ExportMode decideMode(ExportHandler<?, ?> handler, Object query) {
        Long estimate;
        try {
            estimate = ((ExportHandler) handler).estimateCount(query);
        } catch (Exception e) {
            estimate = null;
        }
        if (estimate == null) {
            return properties.isAsyncWhenUnknown() ? ExportMode.ASYNC : ExportMode.SYNC;
        }
        return estimate <= properties.getSyncMaxRows() ? ExportMode.SYNC : ExportMode.ASYNC;
    }

    private <Q, T> void runAsyncJob(ExportHandler<Q, T> handler, Q query, String taskId, Long estimate) {
        ExportTaskInfo task = taskStore.get(taskId);
        if (task == null) {
            return;
        }
        task.setStatus(ExportTaskStatus.RUNNING);
        task.setProgress(5);
        taskStore.save(task);
        Path staging = fileService.resolveTaskFile(taskId);
        String storedUrl = null;
        try {
            // 写 Excel：10%~85% 由 Handler 分批回调；上传：90%；成功：100%
            ExportProgressReporter writeProgress = percent -> updateTaskProgress(taskId, percent);
            try (OutputStream os = Files.newOutputStream(staging)) {
                handler.writeExcel(query, os, writeProgress, estimate, properties.getFetchSize());
            }
            updateTaskProgress(taskId, 90);

            // 本地写完后上传 file/MinIO，任务只存访问 URL，多节点可下载
            storedUrl = fileService.publish(staging, task.getFileName());
            task = taskStore.get(taskId);
            if (task == null) {
                fileService.deleteStoredQuietly(storedUrl);
                return;
            }
            task.setStatus(ExportTaskStatus.SUCCESS);
            task.setProgress(100);
            task.setFilePath(storedUrl);
            task.setFinishTime(System.currentTimeMillis());
            taskStore.save(task);
            if (task.getUserId() != null) {
                taskStore.unbindUserTask(task.getUserId(), taskId);
            }
        } catch (Exception e) {
            log.error("异步导出失败 taskId={} bizType={}", taskId, handler.bizType(), e);
            fileService.deleteQuietly(staging.toAbsolutePath().toString());
            fileService.deleteStoredQuietly(storedUrl);
            ExportTaskInfo failed = taskStore.get(taskId);
            if (failed != null) {
                failed.setStatus(ExportTaskStatus.FAILED);
                failed.setProgress(100);
                failed.setErrorMsg(e.getMessage() == null ? "导出失败" : e.getMessage());
                failed.setFinishTime(System.currentTimeMillis());
                taskStore.save(failed);
                if (failed.getUserId() != null) {
                    taskStore.unbindUserTask(failed.getUserId(), taskId);
                }
            }
        }
    }

    /** 进度只升不降，避免分批回调把上传阶段进度打回去 */
    private void updateTaskProgress(String taskId, int progress) {
        if (progress < 0) {
            return;
        }
        int capped = Math.min(99, progress);
        ExportTaskInfo task = taskStore.get(taskId);
        if (task == null || task.getStatus() != ExportTaskStatus.RUNNING) {
            return;
        }
        Integer current = task.getProgress();
        if (current != null && capped <= current) {
            return;
        }
        task.setProgress(capped);
        taskStore.save(task);
    }

    private String normalizeFileName(String name) {
        String n = StringUtils.isEmpty(name) ? "export" : name.trim();
        n = n.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (!n.toLowerCase().endsWith(".xlsx")) {
            n = n + ".xlsx";
        }
        return n;
    }
}
