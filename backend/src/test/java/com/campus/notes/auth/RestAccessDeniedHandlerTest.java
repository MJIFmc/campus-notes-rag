/**
 * 文件作用：验证 RestAccessDeniedHandler 在鉴权失败时输出统一 JSON 403 响应体。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用真实 ObjectMapper 构造 RestAccessDeniedHandler，直接调用 handle 并传入 MockHttpServletResponse。
 * 2. 断言响应状态码为 403、Content-Type 含 application/json。
 * 3. 断言响应体包含错误码 FORBIDDEN 以及 requestId 字段，保证与全局统一响应格式一致。
 */
package com.campus.notes.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

import com.fasterxml.jackson.databind.ObjectMapper;

class RestAccessDeniedHandlerTest {

    @Test
    void writesJson403() throws Exception {
        RestAccessDeniedHandler handler = new RestAccessDeniedHandler(new ObjectMapper());
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(new MockHttpServletRequest(), response,
                new AccessDeniedException("denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).contains("application/json");
        assertThat(response.getContentAsString())
                .contains("FORBIDDEN")
                .contains("requestId");
    }
}
