package com.campus.notes.auth.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record UserResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String username,
        String role) {
}
