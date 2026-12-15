package com.winter.cloud.common.core.exception;

import com.winter.cloud.common.core.exception.base.BaseException;

/**
 * 由于验证引发的异常
 */
public class ValidException extends BaseException {

    private static final long serialVersionUID = 3287227748986662769L;

    public ValidException(String defaultMessage) {
        super("valid", String.valueOf(WinterError.SystemErrorCode.VALIDATION_ERRORCODE), null, defaultMessage);
    }

    public ValidException(Throwable cause, String defaultMessage) {
        super(cause, defaultMessage);
    }
}
