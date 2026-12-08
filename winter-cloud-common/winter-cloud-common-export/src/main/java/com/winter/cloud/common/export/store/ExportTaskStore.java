package com.winter.cloud.common.export.store;

import com.winter.cloud.common.export.domain.ExportTaskInfo;

/**
 * 导出任务存储抽象
 */
public interface ExportTaskStore {

    void save(ExportTaskInfo task);

    ExportTaskInfo get(String taskId);

    /** 当前用户进行中（PENDING/RUNNING）任务数 */
    long countActiveByUser(Long userId);

    void bindUserTask(Long userId, String taskId);

    void unbindUserTask(Long userId, String taskId);
}
