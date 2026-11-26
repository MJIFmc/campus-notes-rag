package com.campus.notes.note.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteSaveResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        Integer version,
        String indexStatus,
        List<String> linkWarnings) {
}
