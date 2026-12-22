/**
 * 文件作用：验证 CORS 配置允许前端在线修改 AI 设置所需的 PATCH 方法，并保留原有白名单限制。
 * 所属层次：测试层（JUnit 测试）
 */
package com.campus.notes.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

class SecurityConfigCorsTest {

    @Test
    void allowsPatchForConfiguredOrigins() {
        CorsConfiguration cors = new SecurityConfig()
                .corsConfigurationSource("http://localhost:5173")
                .getCorsConfiguration(new MockHttpServletRequest("OPTIONS", "/api/ai/settings"));

        assertThat(cors).isNotNull();
        assertThat(cors.getAllowedMethods()).contains("PATCH", "GET", "PUT", "DELETE");
        assertThat(cors.getAllowedOrigins()).containsExactly("http://localhost:5173");
        assertThat(cors.getAllowCredentials()).isFalse();
    }
}
