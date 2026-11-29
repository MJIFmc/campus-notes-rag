package com.campus.notes.note.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteDetailResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        String contentMd,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        Integer version,
        String indexStatus,
        List<NoteTagResponse> tags,
        List<NoteLinkResponse> outgoingLinks,
        List<NoteLinkResponse> backlinks) {
}
