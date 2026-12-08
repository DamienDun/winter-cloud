package com.winter.cloud.common.export.service;

import com.winter.cloud.common.export.config.ExportProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 导出目录过期文件定时清理（与 Redis 任务 TTL 对齐，避免本地残留）。
 */
public class ExportFileCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(ExportFileCleanupScheduler.class);

    private final ExportFileService fileService;
    private final ExportProperties properties;

    public ExportFileCleanupScheduler(ExportFileService fileService, ExportProperties properties) {
        this.fileService = fileService;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${winter.export.cleanup-interval-ms:3600000}", initialDelay = 60000)
    public void cleanupExpiredFiles() {
        if (!properties.isCleanupEnabled()) {
            return;
        }
        int deleted = fileService.cleanupExpiredFiles(properties.resolveFileRetainSeconds());
        if (deleted > 0) {
            log.info("导出过期文件清理完成, deleted={}", deleted);
        }
    }
}
