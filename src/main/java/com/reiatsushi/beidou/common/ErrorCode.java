package com.reiatsushi.beidou.common;

import lombok.Getter;

/**
 * 统一错误码枚举
 */
@Getter
public enum ErrorCode {

    // 成功
    SUCCESS(200, "操作成功"),

    // 客户端错误 4xx
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),

    // 服务端错误 5xx
    INTERNAL_ERROR(500, "服务器内部错误"),
    SERIAL_UNAVAILABLE(501, "串口未连接或不可用"),
    DB_ERROR(502, "数据库操作失败"),

    // 业务错误 6xx
    LOGIN_FAILED(600, "用户名或密码错误"),
    USER_NOT_FOUND(601, "用户不存在"),
    DEVICE_NOT_FOUND(602, "设备不存在"),
    FENCE_NOT_FOUND(603, "围栏不存在"),
    FENCE_SYNC_FAILED(604, "围栏同步失败"),
    MESSAGE_SEND_FAILED(605, "短报文发送失败");

    private final int code;
    private final String msg;

    ErrorCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
