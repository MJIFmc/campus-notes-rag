/**
 * 文件作用：验证 JwtService 的令牌签发与解析、过期校验以及密钥配置的安全边界。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 直接 new JwtService 注入 32 位密钥与有效期，避免依赖 Spring 容器，保持纯单元测试。
 * 2. 签发用例断言 expiresIn 与用户 ID、用户名、角色在解析后能原样还原。
 * 3. 过期用例把有效期设为 -1，断言解析时抛出 JwtException。
 * 4. 密钥校验用例断言过短、空白、null 以及公开占位符密钥在构造阶段即抛 IllegalStateException，防止弱密钥上线。
 */
package com.campus.notes.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.campus.notes.user.User;

import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    @Test
    void generatesAndParsesToken() {
        JwtService jwt = new JwtService("0123456789abcdef0123456789abcdef", 86400);
        User user = new User();
        user.setUserId(7L);
        user.setUsername("alice");
        user.setRole("STUDENT");

        JwtToken token = jwt.generate(user);
        AuthUser parsed = jwt.parse(token.accessToken());

        assertThat(token.expiresIn()).isEqualTo(86400);
        assertThat(parsed.userId()).isEqualTo(7L);
        assertThat(parsed.username()).isEqualTo("alice");
        assertThat(parsed.role()).isEqualTo("STUDENT");
    }

    @Test
    void rejectsExpiredToken() {
        JwtService jwt = new JwtService("0123456789abcdef0123456789abcdef", -1);
        User user = new User();
        user.setUserId(7L);
        user.setUsername("alice");
        user.setRole("STUDENT");
        JwtToken token = jwt.generate(user);

        assertThatThrownBy(() -> jwt.parse(token.accessToken())).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsShortSecret() {
        assertThatThrownBy(() -> new JwtService("short", 86400))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsBlankSecret() {
        assertThatThrownBy(() -> new JwtService("", 86400))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("   ", 86400))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService(null, 86400))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsPublishedPlaceholderSecret() {
        assertThatThrownBy(() -> new JwtService(JwtService.PLACEHOLDER_SECRET, 86400))
                .isInstanceOf(IllegalStateException.class);
    }
}
