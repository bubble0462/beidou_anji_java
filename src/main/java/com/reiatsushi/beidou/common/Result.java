package com.reiatsushi.beidou.common;

import lombok.Data;

@Data
public class Result<T> {
    private Integer code; // 状态码
    private String msg;   // 提示信息
    private T data;       // 数据内容

    /**
     * 成功响应（带数据）
     */
    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.code = ErrorCode.SUCCESS.getCode();
        r.msg = ErrorCode.SUCCESS.getMsg();
        r.data = data;
        return r;
    }

    /**
     * 成功响应（无数据）
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 错误响应（自定义消息）
     */
    public static <T> Result<T> error(String msg) {
        Result<T> r = new Result<>();
        r.code = ErrorCode.INTERNAL_ERROR.getCode();
        r.msg = msg;
        return r;
    }

    /**
     * 错误响应（错误码 + 自定义消息）
     */
    public static <T> Result<T> error(int code, String msg) {
        Result<T> r = new Result<>();
        r.code = code;
        r.msg = msg;
        return r;
    }

    /**
     * 错误响应（使用错误码枚举）
     */
    public static <T> Result<T> error(ErrorCode errorCode) {
        Result<T> r = new Result<>();
        r.code = errorCode.getCode();
        r.msg = errorCode.getMsg();
        return r;
    }

    /**
     * 错误响应（错误码枚举 + 自定义详情）
     */
    public static <T> Result<T> error(ErrorCode errorCode, String detail) {
        Result<T> r = new Result<>();
        r.code = errorCode.getCode();
        r.msg = errorCode.getMsg() + ": " + detail;
        return r;
    }

    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return code != null && code == ErrorCode.SUCCESS.getCode();
    }
}
