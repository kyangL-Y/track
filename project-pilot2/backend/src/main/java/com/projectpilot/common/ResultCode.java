package com.projectpilot.common;

import lombok.Getter;

@Getter
public enum ResultCode {
    SUCCESS(200, "操作成功"),
    UNAUTHORIZED(401, "未登录或token已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    BAD_REQUEST(400, "请求参数错误"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // 业务错误码
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_PASSWORD_ERROR(1002, "密码错误"),
    USER_ALREADY_EXISTS(1003, "用户已存在"),
    USER_EMAIL_ALREADY_EXISTS(1004, "邮箱已被使用"),
    PROJECT_NOT_FOUND(2001, "项目不存在"),
    CLIENT_NOT_FOUND(3001, "客户不存在"),
    FILE_UPLOAD_ERROR(4001, "文件上传失败"),
    AI_SERVICE_ERROR(5001, "AI服务调用失败");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
