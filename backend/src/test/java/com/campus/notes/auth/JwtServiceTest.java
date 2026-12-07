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
