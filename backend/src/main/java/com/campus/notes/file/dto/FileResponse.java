package com.campus.notes.file.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDateTime;

public record FileResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long fileId,
        String name,
        String contentType,
        long size,
        LocalDateTime createdAt) {
}
