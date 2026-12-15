package com.winter.cloud.common.core.exception;

import com.winter.cloud.common.core.exception.argument.ArgumentNullException;

/**
 * 异常工具
 */
public final class ExceptionUtils {

    private ExceptionUtils() {
    }

    /**
     * 检查非空
     *
     * @param value     值
     * @param paramName 参数名
     * @return 原值
     */
    public static <T> T checkNotNull(T value, String paramName) {
        if (value == null) {
            throw new ArgumentNullException(paramName, String.format("参数 %s 的值为 null。", paramName));
        }
        return value;
    }

    /**
     * 抛出 ValidException 异常
     *
     * @param message 消息
     * @return 不会返回
     */
    public static ValidException throwValidException(String message) {
        return throwValidException(message, null);
    }

    /**
     * 抛出 ValidException 异常
     *
     * @param message 消息
     * @param cause   源
     * @return 不会返回
     */
    public static ValidException throwValidException(String message, Throwable cause) {
        throw new ValidException(cause, message);
    }
}
