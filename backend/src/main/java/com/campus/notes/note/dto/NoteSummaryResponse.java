package com.campus.notes.note.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteSummaryResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        LocalDateTime updatedAt,
        Integer version) {
}
