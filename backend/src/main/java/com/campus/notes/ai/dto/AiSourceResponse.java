package com.campus.notes.ai.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record AiSourceResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        String heading,
        double score) {
}
