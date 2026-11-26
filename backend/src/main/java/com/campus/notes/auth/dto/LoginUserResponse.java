package com.campus.notes.auth.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record LoginUserResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String role) {
}
