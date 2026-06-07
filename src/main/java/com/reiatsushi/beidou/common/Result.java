package com.reiatsushi.beidou.common;

import lombok.Data;

@Data
public class Result<T> {
    private Integer code; // 状态码: 200成功, 500失败
    private String msg;   // 提示信息
    private T data;       // 数据内容

    // 成功时调用的方法
    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.code = 200;
        r.msg = "操作成功";
        r.data = data;
        return r;
    }

    // 失败时调用的方法
    public static <T> Result<T> error(String msg) {
        Result<T> r = new Result<>();
        r.code = 500;
        r.msg = msg;
        return r;
    }
}