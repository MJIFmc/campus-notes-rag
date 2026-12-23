/**
 * 文件作用：在线更新 AI 配置的请求体（PATCH /api/ai/settings）。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. provider/baseUrl/model 必填并做长度上限校验，具体取值与 URL 规则由 AiSettingsValidator 校验。
 * 2. apiKey 为空表示“保持已保存的 Key 不变”；填写则替换并加密保存；clearApiKey=true 表示清除在线 Key。
 * 3. clearApiKey 与 apiKey 同时出现会被服务层拒绝，避免歧义。
 */
package com.campus.notes.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiSettingsUpdateRequest(
        @NotBlank(message = "provider 不能为空")
        @Size(max = 32, message = "provider 不能超过 32 个字符") String provider,
        @NotBlank(message = "baseUrl 不能为空")
        @Size(max = 500, message = "baseUrl 不能超过 500 个字符") String baseUrl,
        @NotBlank(message = "model 不能为空")
        @Size(max = 100, message = "model 不能超过 100 个字符") String model,
        @Size(max = 512, message = "API Key 不能超过 512 个字符") String apiKey,
        Boolean clearApiKey) {
}
