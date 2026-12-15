package com.winter.cloud.common.core.exception.user;

/**
 * 验证码错误异常类（用户模块）
 *
 * @author winter
 */
public class CaptchaException extends UserException {
    private static final long serialVersionUID = 1L;

    public CaptchaException() {
        super("user.jcaptcha.error", null);
    }
}
