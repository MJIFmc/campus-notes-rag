/**
 * 文件作用：登录成功后返回给前端的响应体，聚合访问令牌、有效期与精简的用户信息。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以不可变 record 组合 accessToken、expiresIn 与 LoginUserResponse 类型的 user 三部分。
 * 2. 由 AuthService.login 在令牌签发完成后构造，经 AuthController 用 ApiResponse.ok 包装返回。
 * 3. 内嵌 user 仅含 userId 与 role，不回传密码哈希等敏感字段。
 */
package com.campus.notes.auth.dto;

public record AuthResponse(String accessToken, long expiresIn, LoginUserResponse user) {
}
