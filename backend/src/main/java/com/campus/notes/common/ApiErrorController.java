/**
 * 文件作用：接管 Spring Boot 容器的 /error 错误转发，把框架层错误也转成统一 JSON 响应体
 * 所属层次：基础设施（统一响应/异常处理/请求追踪/限流）
 * 代码逻辑：
 * 1. 实现 ErrorController 并以 @RequestMapping("/error") 接收 Servlet 容器 forward 过来的错误请求
 * 2. resolveStatus 从 RequestDispatcher.ERROR_STATUS_CODE 属性取原始 HTTP 状态码，属性缺失或类型不符时降级为 500
 * 3. 用 ErrorCode.fromStatus 把状态码映射成错误码，再由 resolveRequestId 复用 RequestIdFilter 写入的追踪号，取不到则新生成 UUID
 * 4. 返回 ApiResponse&lt;Void&gt;，同时回写 RequestIdFilter.HEADER（X-Request-Id）响应头，使错误响应与正常响应结构、链路标识一致
 */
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
        ErrorCode code = ErrorCode.fromStatus(status);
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
}
