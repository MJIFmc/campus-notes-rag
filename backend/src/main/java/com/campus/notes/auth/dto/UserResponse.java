/**
 * 文件作用：对外返回的用户信息视图，用于注册结果回显与当前登录人查询。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以 record 定义 userId、username、role 三个字段，由 AuthService 的 register 与 me 构造返回。
 * 2. userId 通过 @JsonSerialize(ToStringSerializer) 以字符串输出，规避 JavaScript 对大整数的精度丢失。
 * 3. 仅暴露必要字段，不包含 passwordHash 等敏感数据。
 */
package com.campus.notes.auth.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record UserResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String username,
        String role) {
}
