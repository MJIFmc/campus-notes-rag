/**
 * 文件作用：为每个进入的 HTTP 请求生成链路追踪号，写入 MDC、响应头与请求属性，串联日志与错误响应
 * 所属层次：基础设施（统一响应/异常处理/请求追踪/限流）
 * 代码逻辑：
 * 1. 继承 OncePerRequestFilter 并标注 @Order(Ordered.HIGHEST_PRECEDENCE)，保证在其他过滤器与安全链路之前执行且每请求只跑一次
 * 2. doFilterInternal 为每次请求生成 UUID，分别放入 MDC（日志打印）、request attribute（供 ApiErrorController 读取）和 X-Request-Id 响应头（前端排障）
 * 3. 用 try/finally 在 filterChain.doFilter 结束后执行 MDC.remove，防止线程池复用导致追踪号串到下个请求
 * 4. 对外暴露 MDC_KEY、HEADER 常量，供 ApiResponse、GlobalExceptionHandler 等复用同一键名约定
 */
package com.campus.notes.common;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String MDC_KEY = "requestId";
    public static final String HEADER = "X-Request-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString();
        MDC.put(MDC_KEY, requestId);
        request.setAttribute(MDC_KEY, requestId);
        response.setHeader(HEADER, requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
