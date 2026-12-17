package com.winter.cloud.common.export.service;

import com.winter.cloud.common.core.config.WinterConfig;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.export.config.ExportProperties;
import com.winter.cloud.common.export.store.ExportObjectStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;

/**
 * 导出文件：本地 staging 生成 → 上传对象存储 → 下载/删除走存储。
 */
public class ExportFileService {

    private static final Logger log = LoggerFactory.getLogger(ExportFileService.class);

    private final ExportProperties properties;
    private final ExportObjectStore objectStore;
    private final WinterConfig winterConfig;

    public ExportFileService(ExportProperties properties, ExportObjectStore objectStore, WinterConfig winterConfig) {
        this.properties = properties;
        this.objectStore = objectStore;
        this.winterConfig = winterConfig;
    }

    /**
     * 解析 staging 目录：优先 winter.export.file-dir，否则 winter.profile/winter-export
     */
    public String resolveFileDir() {
        String configured = properties.getFileDir();
        if (StringUtils.isNotEmpty(configured) && !configured.startsWith("null/") && !"null".equals(configured)) {
            return configured;
        }
        return winterConfig.resolveUnderProfile("winter-export");
    }

    /**
     * 本地 staging 使用 .export 后缀，避免部分终端对 .xlsx 透明加密导致写坏；
     * 上传到 file 后仍以 xlsx 文件名保存。
     */
    public Path resolveTaskFile(String taskId) {
        ensureDir();
        return Paths.get(resolveFileDir(), taskId + ".export");
    }

    public void ensureDir() {
        String dirPath = resolveFileDir();
        File dir = new File(dirPath);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new ServiceException("无法创建导出目录: " + dirPath);
        }
    }

    /**
     * 将 staging 文件上传到对象存储并删除本地临时文件，返回跨节点可访问地址。
     */
    public String publish(Path stagingFile, String downloadFileName) {
        if (stagingFile == null || !Files.exists(stagingFile)) {
            throw new ServiceException("导出临时文件不存在");
        }
        try {
            return objectStore.upload(stagingFile, downloadFileName);
        } finally {
            deleteLocalQuietly(stagingFile);
        }
    }

    public void downloadTo(String storedUrl, OutputStream out) {
        objectStore.downloadTo(storedUrl, out);
    }

    public void deleteStoredQuietly(String storedUrl) {
        if (StringUtils.isEmpty(storedUrl)) {
            return;
        }
        try {
            objectStore.delete(storedUrl);
        } catch (Exception e) {
            log.warn("删除导出存储文件失败: {}", storedUrl);
        }
    }

    /** 兼容旧调用：删除本地路径或忽略 URL */
    public void deleteQuietly(String filePath) {
        if (StringUtils.isEmpty(filePath)) {
            return;
        }
        if (filePath.startsWith("http://") || filePath.startsWith("https://")) {
            deleteStoredQuietly(filePath);
            return;
        }
        deleteLocalQuietly(Paths.get(filePath));
    }

    private void deleteLocalQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("删除导出临时文件失败: {}", path);
        }
    }

    /**
     * 清理本地 staging 残留（上传中断等）；远程对象依赖下载后删除 + 桶生命周期。
     */
    public int cleanupExpiredFiles(long retainSeconds) {
        Path dir = Paths.get(resolveFileDir());
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        long retainMs = Math.max(60L, retainSeconds) * 1000L;
        long cutoff = System.currentTimeMillis() - retainMs;
        int deleted = 0;
        deleted += cleanupByGlob(dir, "*.export", cutoff);
        deleted += cleanupByGlob(dir, "*.xlsx", cutoff);
        return deleted;
    }

    private int cleanupByGlob(Path dir, String glob, long cutoff) {
        int deleted = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, glob)) {
            for (Path path : stream) {
                try {
                    BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
                    long mtime = attrs.lastModifiedTime().toMillis();
                    if (mtime > 0 && mtime < cutoff && Files.deleteIfExists(path)) {
                        deleted++;
                    }
                } catch (IOException e) {
                    log.warn("清理导出临时文件失败: {}", path);
                }
            }
        } catch (IOException e) {
            log.warn("扫描导出目录失败: {} glob={}", dir, glob, e);
        }
        return deleted;
    }
}
