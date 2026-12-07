package com.campus.notes.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.campus.notes.user.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    static final String PLACEHOLDER_SECRET = "dev-only-secret-change-me-32-bytes-min";
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final long expiresInSeconds;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expires-in}") long expiresInSeconds) {
        String value = secret == null ? "" : secret.trim();
        if (value.isBlank()) {
            throw new IllegalStateException("jwt.secret 未配置，请设置 JWT_SECRET 环境变量");
        }
        if (PLACEHOLDER_SECRET.equals(value)) {
            throw new IllegalStateException("jwt.secret 不能使用示例占位值，请生成随机密钥");
        }
        if (value.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("jwt.secret 至少需要 32 字节");
        }
        this.key = Keys.hmacShaKeyFor(value.getBytes(StandardCharsets.UTF_8));
        this.expiresInSeconds = expiresInSeconds;
    }

    public JwtToken generate(User user) {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .subject(String.valueOf(user.getUserId()))
                .claim("username", user.getUsername())
                .claim("role", user.getRole())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expiresInSeconds)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
        return new JwtToken(token, expiresInSeconds);
    }

    public AuthUser parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return new AuthUser(Long.valueOf(claims.getSubject()),
                claims.get("username", String.class),
                claims.get("role", String.class));
    }
}
