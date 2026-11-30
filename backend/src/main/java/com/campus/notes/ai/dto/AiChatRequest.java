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
