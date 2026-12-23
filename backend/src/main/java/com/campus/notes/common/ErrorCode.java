/**
 * 文件作用：枚举系统统一错误码，绑定 HTTP 状态码与默认提示文案，作为业务异常、鉴权失败、限流等场景的统一出口
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 每个枚举项携带 HttpStatus 与 defaultMessage，覆盖 400/401/403/404/405/409/429/500 等常见场景（含用户名已存在、名称冲突、版本冲突）
 * 2. 提供 getStatus() 与 getDefaultMessage()，供 GlobalExceptionHandler、ApiResponse.fail 直接取用
 * 3. fromStatus(int) 用 switch 表达式把 HTTP 状态码反向映射为错误码，未被枚举覆盖的 4xx 归为 PARAM_INVALID，其余一律 INTERNAL_ERROR
 * 4. 响应体 code 字段使用 name()，与前端约定的错误码字符串保持一致
 */
package com.campus.notes.common;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    PARAM_INVALID(HttpStatus.BAD_REQUEST, "参数不合法"),
    PAYLOAD_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "请求体过大"),
    AUTH_FAILED(HttpStatus.UNAUTHORIZED, "账号或密码错误"),
    CAPTCHA_INVALID(HttpStatus.BAD_REQUEST, "验证码错误或已过期"),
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
            case 413 -> PAYLOAD_TOO_LARGE;
            case 429 -> TOO_MANY_REQUESTS;
            default -> status >= 400 && status < 500 ? PARAM_INVALID : INTERNAL_ERROR;
        };
    }
}
