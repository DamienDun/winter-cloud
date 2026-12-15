package com.winter.cloud.common.export.store;

import com.winter.cloud.common.core.web.domain.R;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.export.config.ExportProperties;
import com.winter.cloud.system.api.RemoteFileService;
import com.winter.cloud.system.api.domain.SysFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 通过 Feign 调用文件服务上传/删除，下载走对象访问 URL（支持多节点）。
 */
public class RemoteFileExportObjectStore implements ExportObjectStore {

    private static final Logger log = LoggerFactory.getLogger(RemoteFileExportObjectStore.class);

    private final RemoteFileService remoteFileService;
    private final ExportProperties properties;

    public RemoteFileExportObjectStore(RemoteFileService remoteFileService, ExportProperties properties) {
        this.remoteFileService = remoteFileService;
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
            MultipartFile multipart = new PathMultipartFile(localFile, name);
            // 不加密、不水印、不写资源表；落到 export 目录，下载后删对象
            R<SysFile> result = remoteFileService.upload(multipart, Boolean.FALSE,
                    properties.getStorageModule(), properties.getStorageFolder(), Boolean.FALSE, Boolean.FALSE);
            if (result == null || !R.isSuccess(result) || result.getData() == null
                    || StringUtils.isEmpty(result.getData().getUrl())) {
                String msg = result == null ? "空响应" : result.getMsg();
                throw new ServiceException("导出文件上传失败: " + msg);
            }
            log.info("导出文件已上传 file 服务, module={}, url={}", properties.getStorageModule(), result.getData().getUrl());
            return result.getData().getUrl();
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("导出文件上传失败: " + e.getMessage());
        }
    }

    @Override
    public void downloadTo(String storedUrl, OutputStream out) {
        HttpUrlExportSupport.copyUrlTo(storedUrl, out);
    }

    @Override
    public void delete(String storedUrl) {
        if (StringUtils.isEmpty(storedUrl)) {
            return;
        }
        try {
            R<Boolean> result = remoteFileService.delete(storedUrl);
            if (result == null || result.getCode() != R.SUCCESS) {
                log.warn("删除导出文件失败 url={}, msg={}", storedUrl, result == null ? null : result.getMsg());
            }
        } catch (Exception e) {
            log.warn("删除导出文件异常 url={}: {}", storedUrl, e.getMessage());
        }
    }
}
