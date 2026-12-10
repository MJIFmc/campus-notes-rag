/**
 * 文件作用：封装 JWT 签发结果，向调用方返回访问令牌原文与其有效期秒数。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以不可变 record 定义 accessToken 与 expiresIn 两个字段，作为 JwtService.generate 的返回值。
 * 2. AuthService.login 取出这两个字段组装 AuthResponse，前端据此保存令牌并计算续期时机。
 */
package com.campus.notes.auth;

public record JwtToken(String accessToken, long expiresIn) {
}
