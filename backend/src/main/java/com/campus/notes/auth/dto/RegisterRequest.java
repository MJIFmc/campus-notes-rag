/**
 * 文件作用：承载注册接口的请求参数，用注解约束用户名格式与密码长度。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以 record 定义 username 与 password，username 需满足 @NotBlank、长度 3-50 及字母数字下划线正则。
 * 2. password 由 @NotBlank 与 @Size(8-64) 约束，非法时由 Controller 上的 @Valid 拦截并返回参数错误。
 * 3. 校验通过后交由 AuthService.register 做归一化、查重与加密落库。
 */
package com.campus.notes.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "^[A-Za-z0-9_]{3,50}$", message = "用户名只能包含字母、数字、下划线，长度 3-50")
        String username,
        @NotBlank @Size(min = 8, max = 64) String password) {
}
