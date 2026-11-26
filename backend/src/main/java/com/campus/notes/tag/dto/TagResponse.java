package com.campus.notes.tag.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record TagResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long tagId,
        String name) {
}
