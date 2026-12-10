/**
 * 文件作用：基于 jjwt 生成与解析 HS256 签名的 JWT，为登录签发令牌并为过滤器提供身份解析能力。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. 构造器读取 jwt.secret 与 jwt.expires-in，校验密钥非空白、非示例占位值且不少于 32 字节，否则启动期抛 IllegalStateException 快速失败。
 * 2. 用校验通过的密钥构建 HMAC SecretKey，防止密钥过短导致签名算法被弱化。
 * 3. generate 以 userId 为 subject，附带 username、role 声明与签发/过期时间，签名后封装为含有效期秒数的 JwtToken。
 * 4. parse 校验签名与有效期后从 Claims 还原 AuthUser，令牌非法或过期时由 jjwt 抛 JwtException 交由调用方处理。
 */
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
