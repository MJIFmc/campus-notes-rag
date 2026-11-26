package com.campus.notes.common;

import java.util.UUID;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;

@RestController
public class ApiErrorController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<ApiResponse<Void>> error(HttpServletRequest request) {
        int status = resolveStatus(request);
        ErrorCode code = mapStatus(status);
        String requestId = resolveRequestId(request);
        return ResponseEntity.status(status)
                .header(RequestIdFilter.HEADER, requestId)
                .body(new ApiResponse<>(code.name(), code.getDefaultMessage(), null, requestId));
    }

    private static int resolveStatus(HttpServletRequest request) {
        Object attribute = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        return attribute instanceof Integer status ? status : HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    private static String resolveRequestId(HttpServletRequest request) {
        Object attribute = request.getAttribute(RequestIdFilter.MDC_KEY);
        if (attribute instanceof String requestId && !requestId.isBlank()) {
            return requestId;
        }
        return UUID.randomUUID().toString();
    }

    private static ErrorCode mapStatus(int status) {
        return switch (status) {
            case 400 -> ErrorCode.PARAM_INVALID;
            case 401 -> ErrorCode.UNAUTHORIZED;
            case 403 -> ErrorCode.FORBIDDEN;
            case 404 -> ErrorCode.RESOURCE_NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 409 -> ErrorCode.USERNAME_EXISTS;
            default -> ErrorCode.INTERNAL_ERROR;
        };
    }
}
