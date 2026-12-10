/**
 * 文件作用：AI 问答接口的请求体，承载用户提问内容与期望引用的笔记片段数量
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. question 使用 @NotBlank 与 @Size(max=1000) 做非空与长度校验，由控制器参数上的 @Valid 触发。
 * 2. topK 使用 @Min(1)/@Max(10) 限制取值范围，可为 null，由业务层补默认值 5。
 * 3. record 本身不含业务逻辑，仅作为 JSON 反序列化载体。
 */
package com.campus.notes.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 1000, message = "问题长度不能超过 1000 字") String question,
        @Min(value = 1, message = "topK 需为 1–10")
        @Max(value = 10, message = "topK 需为 1–10") Integer topK) {
}
