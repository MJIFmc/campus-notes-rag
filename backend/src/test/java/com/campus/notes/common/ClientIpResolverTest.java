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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

    @Test
    void ignoresHeadersWhenRemoteIsNotTrusted() {
        // 未配置受信代理时，客户端伪造的 X-Real-IP / X-Forwarded-For 必须被完全忽略
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "203.0.113.10");
        request.addHeader("X-Forwarded-For", "198.51.100.7, 203.0.113.10");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("10.0.0.1");
        assertThat(ClientIpResolver.resolve(request, List.of())).isEqualTo("10.0.0.1");
    }

    @Test
    void prefersRealIpHeaderWhenRemoteIsTrusted() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "203.0.113.10");
        request.addHeader("X-Forwarded-For", "198.51.100.7, 203.0.113.10");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request, List.of("10.0.0.0/8")))
                .isEqualTo("203.0.113.10");
    }

    @Test
    void takesRightmostUntrustedForwardedForHop() {
        // 追加模式的转发链：伪造的首跳在最左侧，真实客户端是最右侧的不可信条目
        MockHttpServletRequest request = new MockHttpServletRequest();
        // 客户端伪造 XFF 首跳，经可信代理追加真实地址
        request.addHeader("X-Forwarded-For", "1.2.3.4, 10.0.0.9, 203.0.113.10");
        request.setRemoteAddr("10.0.0.1");

        // 10.0.0.9 与直连代理 10.0.0.1 同属受信网段，被跳过
        assertThat(ClientIpResolver.resolve(request, List.of("10.0.0.0/8")))
                .isEqualTo("203.0.113.10");
    }

    @Test
    void fallsBackToRemoteAddrWhenAllHopsTrusted() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "10.0.0.2, 10.0.0.1");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request, List.of("10.0.0.0/8")))
                .isEqualTo("10.0.0.1");
    }

    @Test
    void ignoresInvalidHeaderValues() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "not-an-ip");
        request.addHeader("X-Forwarded-For", "evil.example.com, 10.0.0.5");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request, List.of("10.0.0.1")))
                .isEqualTo("10.0.0.5");
    }

    @Test
    void fallsBackToRemoteAddrWithoutProxyHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request, List.of("10.0.0.0/8")))
                .isEqualTo("10.0.0.1");
    }

    @Test
    void exactTrustedProxyEntryMatches() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.10");
        request.setRemoteAddr("192.168.1.5");

        assertThat(ClientIpResolver.resolve(request, List.of("192.168.1.5")))
                .isEqualTo("203.0.113.10");
    }

    @Test
    void untrustedRemoteWithSameHeaderIsIgnored() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.10");
        request.setRemoteAddr("203.0.113.99");

        assertThat(ClientIpResolver.resolve(request, List.of("10.0.0.1")))
                .isEqualTo("203.0.113.99");
    }

    @Test
    void nullTrustedProxiesBehavesLikeUntrusted() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "203.0.113.10");
        request.setRemoteAddr("10.0.0.1");

        assertThat(ClientIpResolver.resolve(request, null)).isEqualTo("10.0.0.1");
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
