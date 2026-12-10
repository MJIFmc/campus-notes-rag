/**
 * 文件作用：统一处理已认证但权限不足的请求，返回 JSON 格式的 403 而非默认 HTML 错误页。
 * 所属层次：安全组件（过滤器/认证入口/鉴权处理器）
 * 代码逻辑：
 * 1. 实现 Spring Security 的 AccessDeniedHandler，由安全配置在授权失败时回调 handle。
 * 2. handle 先把响应状态置为 403，并把 Content-Type 设为 application/json;charset=UTF-8。
 * 3. 借助注入的 ObjectMapper 将 ApiResponse.fail(ErrorCode.FORBIDDEN) 写入响应流，保证错误结构与业务接口一致。
 */
package com.campus.notes.auth;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.fail(ErrorCode.FORBIDDEN));
    }
}
