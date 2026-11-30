package com.campus.notes.ai.dto;

import java.util.List;

public record AiChatResponse(String answer, List<AiSourceResponse> sources) {
}
