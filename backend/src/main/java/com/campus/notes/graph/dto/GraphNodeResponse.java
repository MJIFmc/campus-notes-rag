package com.campus.notes.graph.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record GraphNodeResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId) {
}
