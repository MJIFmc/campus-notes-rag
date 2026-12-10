/**
 * 文件作用：AI 配置查询接口的响应体，向前端展示当前模型配置以及服务端是否已配置密钥
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 携带 provider、baseUrl、model 三项非敏感配置，用于前端展示正在使用的模型与地址。
 * 2. configured 为布尔值，由 effectiveApiKey 是否非空计算得出，避免把 API Key 本身返回给前端。
 */
package com.campus.notes.ai.dto;

public record AiSettingsResponse(
        String provider,
        String baseUrl,
        String model,
        boolean configured) {
}
