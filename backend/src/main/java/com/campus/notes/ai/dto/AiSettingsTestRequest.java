/**
 * 文件作用：AI 连接测试的请求体（POST /api/ai/settings/test），允许用设置页尚未保存的草稿值做测试。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 四个字段都可空；为空时回退到当前生效的配置/已保存的 Key。
 * 2. apiKey 只在请求内短暂使用，不下发、不落库、不写日志。
 */
package com.campus.notes.ai.dto;

import jakarta.validation.constraints.Size;

public record AiSettingsTestRequest(
        @Size(max = 32, message = "provider 不能超过 32 个字符") String provider,
        @Size(max = 500, message = "baseUrl 不能超过 500 个字符") String baseUrl,
        @Size(max = 100, message = "model 不能超过 100 个字符") String model,
        @Size(max = 512, message = "API Key 不能超过 512 个字符") String apiKey) {
}
