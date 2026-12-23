/**
 * 文件作用：全局兜底并翻译各类异常为统一的 ApiResponse 响应，避免堆栈与框架细节泄漏给前端
 * 所属层次：基础设施（统一响应/异常处理/请求追踪/限流）
 * 代码逻辑：
 * 1. 以 @RestControllerAdvice 声明全局处理；handleBusinessException 直接采用 BusinessException 携带的 ErrorCode 决定状态码与文案
 * 2. 参数类异常统一归口为 400 PARAM_INVALID：字段校验失败用 describe 拼成「字段: 提示」并以分号连接，为空则回退默认文案；报文不可读、缺参、缺头、类型不匹配、媒体类型不支持/不可接受均只返回默认文案
 * 3. handleResponseStatus 对 4xx 保留 ResponseStatusException 的原始状态码并优先使用其 reason，5xx 则记录 error 日志后降级为 INTERNAL_ERROR
 * 4. 资源未找到（404）、请求方法不支持（405）、AccessDeniedException（403）分别映射到对应 ErrorCode
 * 5. handleUnexpected 捕获 Exception 兜底，日志带上 MDC 中的 requestId；私有方法 badRequest/fail 统一构造 ResponseEntity，保证状态码与响应体 code 一致
 */
package com.campus.notes.common;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        ErrorCode code = ex.getErrorCode();
        return ResponseEntity.status(code.getStatus())
                .body(ApiResponse.fail(code, ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::describe)
                .collect(Collectors.joining("; "));
        if (message.isBlank()) {
            message = ErrorCode.PARAM_INVALID.getDefaultMessage();
        }
        return badRequest(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        return badRequest(ErrorCode.PARAM_INVALID.getDefaultMessage());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(MissingServletRequestParameterException ex) {
        return badRequest(ErrorCode.PARAM_INVALID.getDefaultMessage());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingHeader(MissingRequestHeaderException ex) {
        return badRequest(ErrorCode.PARAM_INVALID.getDefaultMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return badRequest(ErrorCode.PARAM_INVALID.getDefaultMessage());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return badRequest(ErrorCode.PARAM_INVALID.getDefaultMessage());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaTypeNotAcceptable(HttpMediaTypeNotAcceptableException ex) {
        return badRequest(ErrorCode.PARAM_INVALID.getDefaultMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(ErrorCode.PAYLOAD_TOO_LARGE.getStatus())
                .body(ApiResponse.fail(ErrorCode.PAYLOAD_TOO_LARGE, "上传内容超过大小限制"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleResponseStatus(ResponseStatusException ex) {
        HttpStatusCode status = ex.getStatusCode();
        if (status.is4xxClientError()) {
            ErrorCode code = ErrorCode.fromStatus(status.value());
            String message = ex.getReason() != null
                    ? ex.getReason()
                    : code.getDefaultMessage();
            return ResponseEntity.status(status)
                    .body(ApiResponse.fail(code, message));
        }
        log.error("Response status exception, requestId={}", MDC.get(RequestIdFilter.MDC_KEY), ex);
        return fail(ErrorCode.INTERNAL_ERROR);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(NoResourceFoundException ex) {
        return fail(ErrorCode.RESOURCE_NOT_FOUND);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return fail(ErrorCode.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return fail(ErrorCode.FORBIDDEN);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Unexpected exception, requestId={}", MDC.get(RequestIdFilter.MDC_KEY), ex);
        return fail(ErrorCode.INTERNAL_ERROR);
    }

    private static String describe(FieldError error) {
        String defaultMessage = error.getDefaultMessage();
        return defaultMessage == null ? error.getField() : error.getField() + ": " + defaultMessage;
    }

    private static ResponseEntity<ApiResponse<Void>> badRequest(String message) {
        return ResponseEntity.status(ErrorCode.PARAM_INVALID.getStatus())
                .body(ApiResponse.fail(ErrorCode.PARAM_INVALID, message));
    }

    private static ResponseEntity<ApiResponse<Void>> fail(ErrorCode code) {
        return ResponseEntity.status(code.getStatus()).body(ApiResponse.fail(code));
    }
}
