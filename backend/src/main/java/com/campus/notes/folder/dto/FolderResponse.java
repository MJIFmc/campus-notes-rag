package com.campus.notes.folder.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record FolderResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        @JsonSerialize(using = ToStringSerializer.class) Long parentId,
        String name) {
}
