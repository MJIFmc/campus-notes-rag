package com.campus.notes.note.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteTagResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long tagId,
        String name) {
}
