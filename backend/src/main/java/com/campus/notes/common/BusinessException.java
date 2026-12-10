/**
 * 文件作用：承载可预期的业务失败，把 ErrorCode 与提示文案一起抛出，交由全局异常处理器翻译成 HTTP 响应
 * 所属层次：基础设施（统一响应/异常处理/请求追踪/限流）
 * 代码逻辑：
 * 1. 继承 RuntimeException，属于非受检异常，业务代码可直接抛出而无需在方法签名上声明
 * 2. 持有 final 的 ErrorCode 字段，构造时未指定文案则用 errorCode.getDefaultMessage() 作为异常消息
 * 3. 提供带自定义 message 的重载构造，用于覆盖默认提示（如补充具体字段或名称）
 * 4. getErrorCode() 暴露错误码，供 GlobalExceptionHandler 据此决定响应状态码与 code 字段
 */
package com.campus.notes.common;

public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
