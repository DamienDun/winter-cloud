package com.winter.cloud.common.export.store;

import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地落盘实现（单机兜底；多节点请使用文件服务对象存储）。
 */
public class LocalExportObjectStore implements ExportObjectStore {

    private static final Logger log = LoggerFactory.getLogger(LocalExportObjectStore.class);

    @Override
    public String upload(Path localFile, String downloadFileName) {
        if (localFile == null || !Files.exists(localFile)) {
            throw new ServiceException("导出临时文件不存在");
        }
        return localFile.toAbsolutePath().toString();
    }

    @Override
    public void downloadTo(String storedUrl, OutputStream out) {
        if (StringUtils.isEmpty(storedUrl)) {
            throw new ServiceException("导出文件不存在");
        }
        if (HttpUrlExportSupport.looksLikeUrl(storedUrl)) {
            HttpUrlExportSupport.copyUrlTo(storedUrl, out);
            return;
        }
        Path path = Paths.get(storedUrl);
        if (!Files.exists(path)) {
            throw new ServiceException("导出文件已清理");
        }
        try {
            Files.copy(path, out);
            out.flush();
        } catch (IOException e) {
            throw new ServiceException("读取导出文件失败");
        }
    }

    @Override
    public void delete(String storedUrl) {
        if (StringUtils.isEmpty(storedUrl) || HttpUrlExportSupport.looksLikeUrl(storedUrl)) {
            return;
        }
        try {
            Files.deleteIfExists(Paths.get(storedUrl));
        } catch (IOException e) {
            log.warn("删除本地导出文件失败: {}", storedUrl);
        }
    }

    @Override
    public boolean isRemote() {
        return false;
    }
}
