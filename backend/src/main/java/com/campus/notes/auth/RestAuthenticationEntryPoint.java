/**
 * 文件作用：处理未认证访问受保护资源的情况，统一返回 JSON 格式的 401 响应。
 * 所属层次：安全组件（过滤器/认证入口/鉴权处理器）
 * 代码逻辑：
 * 1. 实现 Spring Security 的 AuthenticationEntryPoint，在认证入口被触发时调用 commence。
 * 2. commence 将响应状态码设为 401，并把 Content-Type 设为 application/json;charset=UTF-8。
 * 3. 通过注入的 ObjectMapper 输出 ApiResponse.fail(ErrorCode.UNAUTHORIZED)，与全局响应格式保持一致。
 */
package com.campus.notes.auth;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.fail(ErrorCode.UNAUTHORIZED));
    }
}
