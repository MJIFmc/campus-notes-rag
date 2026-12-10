/**
 * 文件作用：以纯单元测试验证 ApiErrorController 把 Servlet 容器错误状态转换为统一 JSON 错误响应的映射规则。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 直接 new ApiErrorController()，用 MockHttpServletRequest 设置 RequestDispatcher.ERROR_STATUS_CODE 属性后调用 error(request)，不启动 Spring 容器。
 * 2. 覆盖 404、405、401、403、409、418、500 等状态码，断言 HTTP 状态与响应体 code 的对应关系（RESOURCE_NOT_FOUND、METHOD_NOT_ALLOWED、UNAUTHORIZED、FORBIDDEN、CONFLICT、PARAM_INVALID、INTERNAL_ERROR）。
 * 3. 校验 409 等场景下 message 回落为 ErrorCode 的默认文案，保证错误提示不丢失。
 * 4. 验证 requestId 优先复用 RequestIdFilter.MDC_KEY 属性，并同步写入响应头 RequestIdFilter.HEADER；属性缺失时生成新值且 body 与 header 保持一致。
 */
package com.campus.notes.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import jakarta.servlet.RequestDispatcher;

class ApiErrorControllerTest {

    @Test
    void maps404ToUnifiedJson() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 404);

        var response = new ApiErrorController().error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void maps405ToUnifiedJson() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 405);

        var response = new ApiErrorController().error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody().code()).isEqualTo("METHOD_NOT_ALLOWED");
    }

    @Test
    void maps409ToGenericConflict() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 409);

        var response = new ApiErrorController().error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo("CONFLICT");
        assertThat(response.getBody().message()).isEqualTo(ErrorCode.CONFLICT.getDefaultMessage());
    }

    @Test
    void maps401ToUnauthorized() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 401);

        var response = new ApiErrorController().error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().code()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void maps403ToForbidden() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 403);

        var response = new ApiErrorController().error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().code()).isEqualTo("FORBIDDEN");
    }

    @Test
    void mapsUnknownClientErrorToParamInvalid() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 418);

        var response = new ApiErrorController().error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.I_AM_A_TEAPOT);
        assertThat(response.getBody().code()).isEqualTo("PARAM_INVALID");
    }

    @Test
    void mapsServerErrorToInternalError() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 500);

        var response = new ApiErrorController().error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
    }

    @Test
    void reusesRequestIdAttributeForBodyAndHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 404);
        request.setAttribute(RequestIdFilter.MDC_KEY, "request-id-from-filter");

        var response = new ApiErrorController().error(request);

        assertThat(response.getBody().requestId()).isEqualTo("request-id-from-filter");
        assertThat(response.getHeaders().getFirst(RequestIdFilter.HEADER))
                .isEqualTo("request-id-from-filter");
    }

    @Test
    void generatesMatchingRequestIdWhenAttributeMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 500);

        var response = new ApiErrorController().error(request);

        assertThat(response.getBody().requestId()).isNotBlank();
        assertThat(response.getHeaders().getFirst(RequestIdFilter.HEADER))
                .isEqualTo(response.getBody().requestId());
    }
}
