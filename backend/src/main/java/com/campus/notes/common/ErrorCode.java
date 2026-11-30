package com.campus.notes.common;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    PARAM_INVALID(HttpStatus.BAD_REQUEST, "参数不合法"),
    AUTH_FAILED(HttpStatus.UNAUTHORIZED, "账号或密码错误"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "未登录或登录已过期"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "没有权限"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "资源不存在"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "请求方法不支持"),
    USERNAME_EXISTS(HttpStatus.CONFLICT, "用户名已存在"),
    NAME_CONFLICT(HttpStatus.CONFLICT, "名称已存在"),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "版本冲突"),
    CONFLICT(HttpStatus.CONFLICT, "冲突"),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "服务器内部错误");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }

    public static ErrorCode fromStatus(int status) {
        return switch (status) {
            case 400 -> PARAM_INVALID;
            case 401 -> UNAUTHORIZED;
            case 403 -> FORBIDDEN;
            case 404 -> RESOURCE_NOT_FOUND;
            case 405 -> METHOD_NOT_ALLOWED;
            case 409 -> CONFLICT;
            case 429 -> TOO_MANY_REQUESTS;
            default -> status >= 400 && status < 500 ? PARAM_INVALID : INTERNAL_ERROR;
        };
    }
}
