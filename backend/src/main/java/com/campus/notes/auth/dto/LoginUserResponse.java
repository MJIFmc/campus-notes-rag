/**
 * 文件作用：登录响应中嵌套的用户概要信息，仅暴露用户标识与角色。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以 record 定义 userId 与 role 两个字段，由 AuthService.login 填充后放入 AuthResponse。
 * 2. userId 使用 @JsonSerialize(ToStringSerializer) 序列化为字符串，避免前端因 Long 精度丢失导致 ID 不一致。
 * 3. 不包含用户名与密码哈希，减少登录响应中的敏感信息。
 */
package com.campus.notes.auth.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record LoginUserResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String role) {
}
