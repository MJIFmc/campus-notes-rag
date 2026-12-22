/**
 * 文件作用：承载获取验证码接口的响应体结构，返回验证码标识与可直接展示的 base64 图片。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. captchaId 是服务端生成的 UUID，登录/注册时必须原样带回用于校验。
 * 2. image 是 "data:image/png;base64,..." 格式的 data URI，前端可直接作为 <img> 的 src。
 * 3. 验证码答案不随响应返回，只存在服务端内存里。
 */
package com.campus.notes.auth.dto;

public record CaptchaResponse(String captchaId, String image) {
}
