/**
 * 文件作用：承载认证通过后的用户身份快照，供 Spring Security 主体与业务层读取当前登录人。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以不可变 record 定义 userId、username、role 三个字段，避免认证过程中身份信息被篡改。
 * 2. JwtService.parse 从令牌声明构造该对象，JwtAuthenticationFilter 将其作为 Authentication 的 principal 写入 SecurityContext。
 * 3. Controller 通过 @AuthenticationPrincipal 注入，AuthService.me 依据其中的 userId 回查用户记录。
 */
package com.campus.notes.auth;

public record AuthUser(Long userId, String username, String role) {
}
