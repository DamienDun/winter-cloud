package com.winter.cloud.common.export.domain;

/**
 * 导出任务状态
 */
public enum ExportTaskStatus {
    /** 排队中 */
    PENDING,
    /** 执行中 */
    RUNNING,
    /** 成功 */
    SUCCESS,
    /** 失败 */
    FAILED,
    /** 已取消（预留） */
    CANCELLED
}
