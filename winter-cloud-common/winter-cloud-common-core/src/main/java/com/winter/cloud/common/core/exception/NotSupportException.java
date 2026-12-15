package com.winter.cloud.common.core.exception;

import com.winter.cloud.common.core.exception.base.BaseException;

/**
 * 由于不支持引发的异常
 */
public class NotSupportException extends BaseException {

    private static final long serialVersionUID = 3287227748986662769L;

    public NotSupportException(String defaultMessage) {
        super("notsupport", String.valueOf(WinterError.SystemErrorCode.NOT_SUPPORT_ERRORCODE), null, defaultMessage);
    }

    public NotSupportException(Throwable cause, String defaultMessage) {
        super(cause, defaultMessage);
    }
}
