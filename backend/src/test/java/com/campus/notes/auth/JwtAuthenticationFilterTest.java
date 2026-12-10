/**
 * 文件作用：验证 JwtAuthenticationFilter 在合法/非法 Bearer 令牌以及豁免路径下的认证行为是否正确。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用 MockitoExtension 模拟 JwtService，配合 MockHttpServletRequest/Response 手工构造过滤器链调用 doFilter。
 * 2. 合法令牌用例在 FilterChain 断言 SecurityContextHolder 中已写入 AuthUser 主体与 ROLE_STUDENT 权限。
 * 3. 非法令牌用例让 jwtService.parse 抛出 JwtException，断言上下文保持为空（异常不向链上抛出）。
 * 4. 通过 shouldNotFilter 断言 /api/auth/login 被跳过、/api/notes 需要过滤。
 * 5. 每个用例后在 @AfterEach 中清空 SecurityContextHolder，避免 ThreadLocal 状态串场。
 */
package com.campus.notes.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    JwtService jwtService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void setsAuthenticationForValidBearerToken() throws Exception {
        when(jwtService.parse("token"))
                .thenReturn(new AuthUser(7L, "alice", "STUDENT"));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/notes");
        request.addHeader("Authorization", "Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) -> {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            assertThat(auth).isNotNull();
            assertThat(auth.getPrincipal()).isEqualTo(new AuthUser(7L, "alice", "STUDENT"));
            assertThat(auth.getAuthorities())
                    .extracting("authority")
                    .containsExactly("ROLE_STUDENT");
        };

        filter.doFilter(request, response, chain);
    }

    @Test
    void invalidTokenLeavesContextEmpty() throws Exception {
        when(jwtService.parse("bad")).thenThrow(new JwtException("bad") {});
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/notes");
        request.addHeader("Authorization", "Bearer bad");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) ->
                assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();

        filter.doFilter(request, response, chain);
    }

    @Test
    void skipsAuthEndpoints() {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("POST", "/api/auth/login")))
                .isTrue();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/api/notes")))
                .isFalse();
    }
}
