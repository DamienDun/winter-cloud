package com.winter.cloud.common.core.exception;

import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.enums.BaseResultEnum;

/**
 * 业务异常类
 */
public class BusinessException extends RuntimeException {

    private BaseResultEnum resultEnum;

    public BusinessException() {
    }

    public BusinessException(BaseResultEnum resultEnum) {
        super(resultEnum.getMsg());
        this.resultEnum = resultEnum;
    }

    public BusinessException(BaseResultEnum resultEnum, String... appendMsgs) {
        super(joinMsg(resultEnum.getMsg(), appendMsgs));
        this.resultEnum = resultEnum;
    }

    private static String joinMsg(String msg, String... appendMsgs) {
        StringBuilder sb = new StringBuilder();
        sb.append(msg);
        for (String appendMsg : appendMsgs) {
            sb.append(Constants.COLON).append(appendMsg);
        }
        return sb.toString();
    }

    public BaseResultEnum getResultEnum() {
        return resultEnum;
    }

    public void setResultEnum(BaseResultEnum resultEnum) {
        this.resultEnum = resultEnum;
    }
}
