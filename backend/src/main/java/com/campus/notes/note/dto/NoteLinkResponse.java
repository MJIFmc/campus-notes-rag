package com.campus.notes.note.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteLinkResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title) {
}
