package com.winter.cloud.common.export.web;

import com.winter.cloud.common.core.web.domain.R;
import com.winter.cloud.common.core.web.domain.AjaxResult;
import com.winter.cloud.common.export.domain.ExportSubmitResult;
import com.winter.cloud.common.export.domain.ExportTaskInfo;
import com.winter.cloud.common.export.service.ExportFacade;

import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller 侧薄封装，便于业务接口统一返回结构。
 */
public final class ExportTaskSupport {

    private ExportTaskSupport() {
    }

    /**
     * 异步提交结果转 AjaxResult：{ taskId, mode, progress, status }
     */
    public static AjaxResult toAjax(ExportSubmitResult result) {
        if (result == null) {
            return AjaxResult.error("导出结果为空");
        }
        if (!result.isAsync()) {
            // 同步已写响应，通常控制器不应再写 body；此处仅兜底
            return AjaxResult.success("同步导出完成");
        }
        return AjaxResult.success(toView(result.getTask()));
    }

    public static AjaxResult taskAjax(ExportTaskInfo task) {
        return AjaxResult.success(toView(task));
    }

    public static R<Map<String, Object>> taskR(ExportTaskInfo task) {
        return R.ok(toView(task));
    }

    public static Map<String, Object> toView(ExportTaskInfo task) {
        Map<String, Object> map = new HashMap<>(12);
        if (task == null) {
            return map;
        }
        map.put("taskId", task.getTaskId());
        map.put("bizType", task.getBizType());
        map.put("status", task.getStatus() == null ? null : task.getStatus().name());
        map.put("progress", task.getProgress());
        map.put("fileName", task.getFileName());
        map.put("totalRows", task.getTotalRows());
        map.put("errorMsg", task.getErrorMsg());
        map.put("createTime", task.getCreateTime());
        map.put("finishTime", task.getFinishTime());
        return map;
    }

    public static void download(ExportFacade facade, String taskId, Long userId, HttpServletResponse response) {
        facade.download(taskId, userId, response);
    }
}
