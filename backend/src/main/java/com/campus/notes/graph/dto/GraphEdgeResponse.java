package com.campus.notes.graph.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record GraphEdgeResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long sourceNoteId,
        @JsonSerialize(using = ToStringSerializer.class) Long targetNoteId) {
}
