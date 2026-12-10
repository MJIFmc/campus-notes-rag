/**
 * 文件作用：验证 RestAuthenticationEntryPoint 在未认证访问时输出统一 JSON 401 响应体。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用真实 ObjectMapper 构造 RestAuthenticationEntryPoint，调用 commence 并传入 MockHttpServletResponse。
 * 2. 模拟未携带令牌触发的 InsufficientAuthenticationException 认证异常。
 * 3. 断言响应状态码为 401、Content-Type 含 application/json，响应体包含 UNAUTHORIZED 与 requestId。
 */
package com.campus.notes.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import com.fasterxml.jackson.databind.ObjectMapper;

class RestAuthenticationEntryPointTest {

    @Test
    void writesJson401() throws Exception {
        RestAuthenticationEntryPoint entryPoint =
                new RestAuthenticationEntryPoint(new ObjectMapper());
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(new MockHttpServletRequest(), response,
                new InsufficientAuthenticationException("no token"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).contains("application/json");
        assertThat(response.getContentAsString())
                .contains("UNAUTHORIZED")
                .contains("requestId");
    }
}
