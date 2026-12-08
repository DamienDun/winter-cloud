package com.winter.cloud.common.export.domain;

/**
 * 导出执行模式
 */
public enum ExportMode {
    /** 同步直接写响应 */
    SYNC,
    /** 异步任务落盘后下载 */
    ASYNC
}
