/**
 * 文件作用：验证 ClientIpResolver 的来源 IP 解析优先级与回退行为（X-Real-IP → X-Forwarded-For 首跳 → 直连地址）。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. X-Real-IP 存在时优先采用（生产 Nginx 覆盖该头，最可信）。
 * 2. 仅 X-Forwarded-For 存在时取首跳，并正确处理多级代理逗号列表。
 * 3. 两者都缺失时回退直连地址 getRemoteAddr()。
 * 4. 空白头视为缺失；request 为 null 时返回 "unknown"，保证调用方键不为 null。
 */
package com.campus.notes.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

    @Test
    void prefersRealIpHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "203.0.113.10");
        request.addHeader("X-Forwarded-For", "198.51.100.7, 203.0.113.10");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("203.0.113.10");
    }

    @Test
    void fallsBackToFirstForwardedForHop() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "198.51.100.7, 203.0.113.10");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("198.51.100.7");
    }

    @Test
    void fallsBackToRemoteAddrWithoutProxyHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("10.0.0.1");
    }

    @Test
    void ignoresBlankHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "   ");
        request.addHeader("X-Forwarded-For", " ");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("10.0.0.1");
    }

    @Test
    void toleratesNullRequest() {
        assertThat(ClientIpResolver.resolve(null)).isEqualTo("unknown");
    }
}
