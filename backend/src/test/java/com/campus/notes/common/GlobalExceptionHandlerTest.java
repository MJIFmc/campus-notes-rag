/**
 * 文件作用：以直接调用处理方法的单元测试，逐条锁定 GlobalExceptionHandler 对业务异常、请求参数异常与 ResponseStatusException 的映射约定。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 复用同一个 handler 实例，直接调用 handleBusinessException / handleMissingParameter / handleMissingHeader / handleTypeMismatch / handleMediaTypeNotSupported / handleUnexpected 等分支，不经过 MockMvc。
 * 2. 断言业务异常按 ErrorCode 映射为 CONFLICT 等状态码与对应 code；缺失参数、缺失请求头、类型不匹配、媒体类型不支持统一为 400 + PARAM_INVALID。
 * 3. 针对 handleResponseStatus 覆盖 429、404、403、401、409 等客户端状态码的 code 与 message 回退规则，并验证 5xx 服务端状态被降级为 500 + INTERNAL_ERROR，避免内部细节外泄。
 * 4. 辅助方法 parameter() 通过反射 sampleHandler 构造 MethodParameter，供需要 MethodParameter 参数的异常构造器使用。
 */
package com.campus.notes.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void businessExceptionMapsToStatusAndCode() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleBusinessException(new BusinessException(ErrorCode.USERNAME_EXISTS));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo("USERNAME_EXISTS");
    }

    @Test
    void unexpectedExceptionMapsTo500() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleUnexpected(new RuntimeException("boom"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
    }

    @Test
    void missingParameterMapsTo400ParamInvalid() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleMissingParameter(
                new MissingServletRequestParameterException("page", "int"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo("PARAM_INVALID");
    }

    @Test
    void missingHeaderMapsTo400ParamInvalid() throws Exception {
        ResponseEntity<ApiResponse<Void>> response = handler.handleMissingHeader(
                new MissingRequestHeaderException("Authorization", parameter()));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo("PARAM_INVALID");
    }

    @Test
    void typeMismatchMapsTo400ParamInvalid() throws Exception {
        ResponseEntity<ApiResponse<Void>> response = handler.handleTypeMismatch(
                new MethodArgumentTypeMismatchException("abc", Integer.class, "page", parameter(), null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo("PARAM_INVALID");
    }

    @Test
    void unsupportedMediaTypeMapsTo400ParamInvalid() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleMediaTypeNotSupported(
                new HttpMediaTypeNotSupportedException(
                        MediaType.TEXT_PLAIN, List.of(MediaType.APPLICATION_JSON)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo("PARAM_INVALID");
    }

    @Test
    void responseStatusExceptionUsesClientStatus() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getBody().code()).isEqualTo("TOO_MANY_REQUESTS");
        assertThat(response.getBody().message()).isEqualTo("请求过于频繁");
    }

    @Test
    void responseStatusExceptionNotFoundMapsToResourceNotFound() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "笔记不存在"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(response.getBody().message()).isEqualTo("笔记不存在");
    }

    @Test
    void responseStatusExceptionForbiddenMapsToForbidden() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.FORBIDDEN));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().code()).isEqualTo("FORBIDDEN");
        assertThat(response.getBody().message()).isEqualTo(ErrorCode.FORBIDDEN.getDefaultMessage());
    }

    @Test
    void responseStatusExceptionUnauthorizedMapsToUnauthorized() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().code()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void responseStatusExceptionConflictMapsToConflict() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.CONFLICT));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo("CONFLICT");
        assertThat(response.getBody().message()).isEqualTo(ErrorCode.CONFLICT.getDefaultMessage());
    }

    @Test
    void responseStatusExceptionWithServerStatusMapsTo500() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "down"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
    }

    private static MethodParameter parameter() throws NoSuchMethodException {
        return new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("sampleHandler", String.class), 0);
    }

    @SuppressWarnings("unused")
    private static void sampleHandler(String value) {
    }
}
