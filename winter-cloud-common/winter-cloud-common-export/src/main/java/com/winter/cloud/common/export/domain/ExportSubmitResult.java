package com.winter.cloud.common.export.domain;

import java.io.Serializable;

/**
 * 导出提交结果：同步时 mode=SYNC（已写响应）；异步时返回 taskId
 */
public class ExportSubmitResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private ExportMode mode;
    private String taskId;
    private ExportTaskInfo task;

    public static ExportSubmitResult syncDone() {
        ExportSubmitResult r = new ExportSubmitResult();
        r.setMode(ExportMode.SYNC);
        return r;
    }

    public static ExportSubmitResult async(ExportTaskInfo task) {
        ExportSubmitResult r = new ExportSubmitResult();
        r.setMode(ExportMode.ASYNC);
        r.setTaskId(task == null ? null : task.getTaskId());
        r.setTask(task);
        return r;
    }

    public boolean isAsync() {
        return mode == ExportMode.ASYNC;
    }

    public ExportMode getMode() {
        return mode;
    }

    public void setMode(ExportMode mode) {
        this.mode = mode;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public ExportTaskInfo getTask() {
        return task;
    }

    public void setTask(ExportTaskInfo task) {
        this.task = task;
    }
}
