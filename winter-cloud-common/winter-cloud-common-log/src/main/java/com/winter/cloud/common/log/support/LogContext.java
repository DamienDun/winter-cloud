package com.winter.cloud.common.log.support;

import com.winter.cloud.common.core.utils.ServletUtils;

import javax.servlet.http.HttpServletRequest;

/**
 * 操作日志运行时上下文：支持同一 @Log 方法按业务动态改标题。
 */
public final class LogContext {

    /** request attribute：覆盖 @Log.title */
    public static final String DYNAMIC_TITLE = "winter.log.dynamicTitle";

    private LogContext() {
    }

    public static void setTitle(String title) {
        HttpServletRequest request = ServletUtils.getRequest();
        if (request != null && title != null && !title.isEmpty()) {
            request.setAttribute(DYNAMIC_TITLE, title);
        }
    }

    public static String getTitle() {
        HttpServletRequest request = ServletUtils.getRequest();
        if (request == null) {
            return null;
        }
        Object v = request.getAttribute(DYNAMIC_TITLE);
        return v == null ? null : String.valueOf(v);
    }
}
