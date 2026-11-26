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
