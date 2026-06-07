package com.reiatsushi.beidou.exception;

import com.reiatsushi.beidou.common.ErrorCode;
import lombok.Getter;

/**
 * 业务异常
 * 用于 Controller/Service 中主动抛出已知业务错误
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMsg());
        this.code = errorCode.getCode();
    }

    public BusinessException(ErrorCode errorCode, String detail) {
        super(errorCode.getMsg() + ": " + detail);
        this.code = errorCode.getCode();
    }

    public BusinessException(int code, String msg) {
        super(msg);
        this.code = code;
    }
}
