package com.winter.cloud.file.controller;

import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.domain.R;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.file.FileUtils;
import com.winter.cloud.common.core.web.controller.BaseController;
import com.winter.cloud.common.core.web.domain.AjaxResult;
import com.winter.cloud.common.core.web.page.TableDataInfo;
import com.winter.cloud.common.export.domain.ExportTaskInfo;
import com.winter.cloud.common.export.service.ExportFacade;
import com.winter.cloud.common.export.web.ExportTaskSupport;
import com.winter.cloud.common.security.utils.SecurityUtils;
import com.winter.cloud.file.domain.dto.FileDownloadZipInput;
import com.winter.cloud.file.domain.dto.FileDownloadZipSpecifyNameInput;
import com.winter.cloud.file.domain.dto.FileUploadInput;
import com.winter.cloud.file.domain.entity.ResourceFile;
import com.winter.cloud.file.export.ResourceFileExportHandler;
import com.winter.cloud.file.service.IFileService;
import com.winter.cloud.file.service.IResourceFileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 文件请求处理（上传/下载/删除/资源记录查询），统一走配置选定的存储实现
 *
 * @author winter
 */
@Tag(name = "文件服务")
@RestController
public class FileController extends BaseController {
    private static final Logger log = LoggerFactory.getLogger(FileController.class);
    @Autowired
    private IFileService fileService;

    @Autowired
    private IResourceFileService resourceFileService;

    @Autowired
    private ExportFacade exportFacade;

    /**
     * 资源文件分页列表
     */
    @Operation(summary = "资源文件分页查询")
    @GetMapping("/list")
    public TableDataInfo list(ResourceFile query) {
        startPage();
        List<ResourceFile> list = resourceFileService.selectResourceFileList(query);
        return getDataTable(list);
    }

    /**
     * 资源文件异步导出（按当前筛选条件导出全部匹配记录）
     */
    @Operation(summary = "资源文件异步导出")
    @PostMapping("/export")
    public AjaxResult export(@RequestBody(required = false) ResourceFile query) {
        ExportTaskInfo task = exportFacade.submitAsync(
                ResourceFileExportHandler.BIZ_TYPE, query == null ? new ResourceFile() : query, SecurityUtils.getUserId());
        return ExportTaskSupport.taskAjax(task);
    }

    /**
     * 查询导出任务进度
     */
    @Operation(summary = "资源文件导出任务进度")
    @GetMapping("/export/task/{taskId}")
    public AjaxResult exportTask(@PathVariable("taskId") String taskId) {
        return ExportTaskSupport.taskAjax(exportFacade.getTask(taskId));
    }

    /**
     * 下载已完成的导出文件
     */
    @Operation(summary = "资源文件导出文件下载")
    @GetMapping("/export/download/{taskId}")
    public void exportDownload(@PathVariable("taskId") String taskId, HttpServletResponse response) {
        ExportTaskSupport.download(exportFacade, taskId, SecurityUtils.getUserId(), response);
    }

    /**
     * 资源文件详情
     */
    @Operation(summary = "资源文件详情")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") String id) {
        return success(resourceFileService.selectById(Long.valueOf(id)));
    }

    /**
     * 按主键删除资源文件（同时删除对象存储）
     */
    @Operation(summary = "按主键删除资源文件")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable String ids) {
        if (ids == null || ids.trim().isEmpty()) {
            return error("删除主键不能为空");
        }
        Long[] idArr = Arrays.stream(ids.split(Constants.ENGLISH_COMMA)).map(String::trim).filter(s -> !s.isEmpty()).map(Long::valueOf).toArray(Long[]::new);
        int rows = 0;
        for (Long id : idArr) {
            ResourceFile record = resourceFileService.selectById(id);
            if (record == null) {
                continue;
            }
            String fileUrl = StringUtils.isNotEmpty(record.getPath()) ? record.getPath() : record.getRelativePath();
            try {
                if (StringUtils.isNotEmpty(fileUrl) && FileUtils.validateFilePath(fileUrl)) {
                    fileService.deleteFile(fileUrl);
                } else {
                    resourceFileService.deleteByIds(new Long[]{id});
                }
                rows++;
            } catch (Exception e) {
                log.error("删除资源文件失败, id={}", id, e);
                // 存储删除失败时仍清理库记录，避免脏数据残留
                resourceFileService.deleteByIds(new Long[]{id});
                rows++;
            }
        }
        return toAjax(rows);
    }

    /**
     * 文件上传（对齐 portal CommonController：encrypt/watermark/module/fileMd5 等）
     * Feign 仅传 file 时其余字段走默认值（encrypt=true，watermark 读系统参数）。
     * 返回 ResourceFile；JSON 仍带 url/name 兼容旧前端与 SysFile 反序列化。
     */
    @Operation(summary = "上传文件")
    @PostMapping("upload")
    public R<ResourceFile> upload(@Valid FileUploadInput input) {
        try {
            return R.ok(fileService.uploadFile(input));
        } catch (Exception e) {
            log.error("上传文件失败", e);
            return R.fail(e.getMessage());
        }
    }

    /**
     * 批量上传（默认 encrypt/watermark 策略与单文件一致）
     */
    @Operation(summary = "批量上传文件")
    @PostMapping("uploads")
    public AjaxResult uploads(List<MultipartFile> files) {
        try {
            List<String> urls = new ArrayList<>();
            List<String> fileNames = new ArrayList<>();
            List<String> newFileNames = new ArrayList<>();
            List<String> originalFilenames = new ArrayList<>();
            for (MultipartFile file : files) {
                FileUploadInput input = new FileUploadInput();
                input.setFile(file);
                ResourceFile resourceFile = fileService.uploadFile(input);
                urls.add(resourceFile.getPath());
                fileNames.add(resourceFile.getRelativePath());
                newFileNames.add(FileUtils.getName(resourceFile.getRelativePath()));
                originalFilenames.add(resourceFile.getOriginName());
            }
            AjaxResult ajax = AjaxResult.success();
            ajax.put("urls", StringUtils.join(urls, Constants.ENGLISH_COMMA));
            ajax.put("fileNames", StringUtils.join(fileNames, Constants.ENGLISH_COMMA));
            ajax.put("newFileNames", StringUtils.join(newFileNames, Constants.ENGLISH_COMMA));
            ajax.put("originalFilenames", StringUtils.join(originalFilenames, Constants.ENGLISH_COMMA));
            return ajax;
        } catch (Exception e) {
            log.error("批量文件上传失败", e);
            return AjaxResult.error(e.getMessage());
        }
    }

    /**
     * 文件删除（Feign / RemoteFileService）
     */
    @Operation(summary = "删除文件")
    @DeleteMapping("delete")
    public R<Boolean> delete(String fileUrl) {
        try {
            if (!FileUtils.validateFilePath(fileUrl)) {
                throw new Exception(StringUtils.format("资源文件({})非法，不允许删除。 ", fileUrl));
            }
            fileService.deleteFile(fileUrl);
            return R.ok();
        } catch (Exception e) {
            log.error("删除文件失败", e);
            return R.fail(e.getMessage());
        }
    }

    /**
     * 下载文件（由配置的存储实现处理）
     *
     * @param path   对象路径或访问 URL
     * @param delete 下载后是否删除
     */
    @Operation(summary = "下载文件")
    @GetMapping("download")
    public void download(String path, Boolean delete, HttpServletResponse response) {
        try {
            if (StringUtils.isEmpty(path)) {
                throw new Exception("文件路径不能为空");
            }
            if (!fileService.existFile(path)) {
                throw new Exception(StringUtils.format("文件({})不存在。 ", path));
            }
            fileService.downloadFile(path, response);
            if (Boolean.TRUE.equals(delete)) {
                fileService.deleteFile(path);
            }
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }

    /**
     * 资源下载（同 download，统一走配置的存储实现）
     */
    @Operation(summary = "资源下载")
    @GetMapping("download/resource")
    public void downloadResource(String resource, HttpServletResponse response) {
        try {
            if (StringUtils.isEmpty(resource)) {
                throw new Exception("资源路径不能为空");
            }
            if (!fileService.existFile(resource)) {
                throw new Exception(StringUtils.format("资源文件({})不存在。 ", resource));
            }
            fileService.downloadFile(resource, response);
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }

    /**
     * 多个文件打包下载 zip（对齐 portal CommonController#downloadZip）
     */
    @Operation(summary = "多个文件打包下载zip")
    @PostMapping("downloadZip")
    public void downloadZip(@RequestBody @Valid FileDownloadZipInput input, HttpServletResponse response) {
        fileService.downloadZip(input, response);
    }

    /**
     * 指定 zip 内文件名的多文件打包下载（对齐 portal CommonController#downloadZipSpecifyName）
     */
    @Operation(summary = "指定名称,多个文件打包下载zip")
    @PostMapping("downloadZipSpecifyName")
    public void downloadZipSpecifyName(@RequestBody @Valid FileDownloadZipSpecifyNameInput input,
                                       HttpServletResponse response) {
        fileService.downloadZipSpecifyName(input, response);
    }
}