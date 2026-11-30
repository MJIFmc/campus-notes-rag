package com.campus.notes.rag.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record RagSearchResultResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        String heading,
        String content,
        double score) {
}
