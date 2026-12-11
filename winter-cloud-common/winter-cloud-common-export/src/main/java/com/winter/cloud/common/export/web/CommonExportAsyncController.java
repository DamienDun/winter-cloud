package com.winter.cloud.common.export.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.web.domain.AjaxResult;
import com.winter.cloud.common.export.domain.ExportTaskInfo;
import com.winter.cloud.common.export.handler.ExportHandler;
import com.winter.cloud.common.export.service.ExportFacade;
import com.winter.cloud.common.log.annotation.Log;
import com.winter.cloud.common.log.enums.BusinessType;
import com.winter.cloud.common.log.support.LogContext;
import com.winter.cloud.common.security.auth.AuthUtil;
import com.winter.cloud.common.security.utils.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;

/**
 * 异步导出公共接口：业务只实现 ExportHandler。
 * <ul>
 *   <li>POST /export/{bizType} — 提交：Handler.permission 鉴权 + 写操作日志</li>
 *   <li>GET /export/task/{taskId} — 进度：仅校验任务归属</li>
 *   <li>GET /export/download/{taskId} — 下载：仅校验任务归属</li>
 * </ul>
 */
@RestController
@RequestMapping("/export")
public class CommonExportAsyncController {

    private final ExportFacade exportFacade;
    private final ObjectMapper objectMapper;

    public CommonExportAsyncController(ExportFacade exportFacade, ObjectMapper objectMapper) {
        this.exportFacade = exportFacade;
        this.objectMapper = objectMapper;
    }

    /**
     * 提交异步导出。权限与日志标题由对应 ExportHandler 声明。
     */
    @Log(title = "异步导出", businessType = BusinessType.EXPORT)
    @PostMapping("/{bizType}")
    public AjaxResult submit(@PathVariable("bizType") String bizType,
                             @RequestBody(required = false) JsonNode body) {
        ExportHandler<?, ?> handler = exportFacade.requireHandler(bizType);
        String permission = handler.permission();
        if (StringUtils.isNotEmpty(permission)) {
            AuthUtil.checkPermi(permission);
        }
        // 覆盖 @Log 默认标题，操作日志显示为「操作日志」「资源文件」等业务名
        LogContext.setTitle(handler.logTitle());
        Object query = toQuery(body, handler.queryClass());
        ExportTaskInfo task = exportFacade.submitAsync(bizType, query, SecurityUtils.getUserId());
        return ExportTaskSupport.taskAjax(task);
    }

    @GetMapping("/task/{taskId}")
    public AjaxResult task(@PathVariable("taskId") String taskId) {
        return ExportTaskSupport.taskAjax(exportFacade.getTask(taskId, SecurityUtils.getUserId()));
    }

    @GetMapping("/download/{taskId}")
    public void download(@PathVariable("taskId") String taskId, HttpServletResponse response) {
        ExportTaskSupport.download(exportFacade, taskId, SecurityUtils.getUserId(), response);
    }

    private Object toQuery(JsonNode body, Class<?> queryClass) {
        if (queryClass == null) {
            throw new ServiceException("导出处理器未声明 queryClass");
        }
        try {
            if (body == null || body.isNull() || (body.isObject() && body.size() == 0)) {
                return queryClass.getDeclaredConstructor().newInstance();
            }
            return objectMapper.convertValue(body, queryClass);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("导出查询条件解析失败: " + e.getMessage());
        }
    }
}
