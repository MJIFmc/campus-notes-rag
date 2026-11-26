package com.campus.notes.note.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateNoteRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 100000) String contentMd,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        @Size(max = 20) List<Long> tagIds,
        @NotNull @Min(1) Integer version) {
}
