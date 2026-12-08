package com.winter.cloud.file.export;

import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.export.config.ExportProperties;
import com.winter.cloud.common.export.store.ExportObjectStore;
import com.winter.cloud.common.export.store.HttpUrlExportSupport;
import com.winter.cloud.common.export.store.PathMultipartFile;
import com.winter.cloud.file.domain.dto.FileUploadInput;
import com.winter.cloud.file.domain.entity.ResourceFile;
import com.winter.cloud.file.service.IFileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * file 服务进程内直连 {@link IFileService}，避免 Feign 自调用。
 */
public class FileModuleExportObjectStore implements ExportObjectStore {

    private static final Logger log = LoggerFactory.getLogger(FileModuleExportObjectStore.class);

    private final IFileService fileService;
    private final ExportProperties properties;

    public FileModuleExportObjectStore(IFileService fileService, ExportProperties properties) {
        this.fileService = fileService;
        this.properties = properties;
    }

    @Override
    public String upload(Path localFile, String downloadFileName) {
        if (localFile == null || !Files.exists(localFile)) {
            throw new ServiceException("导出临时文件不存在");
        }
        String name = StringUtils.isEmpty(downloadFileName) ? localFile.getFileName().toString() : downloadFileName;
        if (!name.toLowerCase().endsWith(".xlsx")) {
            name = name + ".xlsx";
        }
        try {
            FileUploadInput input = new FileUploadInput();
            input.setFile(new PathMultipartFile(localFile, name));
            // 导出结果不要加密/水印；不写资源表，下载后删对象即可
            input.setEncrypt(false);
            input.setWatermark(false);
            input.setPersistRecord(false);
            input.setModule(properties.getStorageModule());
            input.setUploadFolderPath(properties.getStorageFolder());
            ResourceFile record = fileService.uploadFile(input);
            if (record == null || StringUtils.isEmpty(record.getPath())) {
                throw new ServiceException("导出文件上传失败");
            }
            log.info("导出文件已写入对象存储, path={}", record.getPath());
            return record.getPath();
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("导出文件上传失败: " + e.getMessage());
        }
    }

    @Override
    public void downloadTo(String storedUrl, OutputStream out) {
        // 统一走访问 URL，保证与其它节点行为一致
        HttpUrlExportSupport.copyUrlTo(storedUrl, out);
    }

    @Override
    public void delete(String storedUrl) {
        if (StringUtils.isEmpty(storedUrl)) {
            return;
        }
        try {
            fileService.deleteFile(storedUrl);
        } catch (Exception e) {
            log.warn("删除导出对象失败 url={}: {}", storedUrl, e.getMessage());
        }
    }
}
