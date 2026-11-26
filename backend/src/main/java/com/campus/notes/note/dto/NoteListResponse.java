package com.campus.notes.note.dto;

import java.util.List;

public record NoteListResponse(List<NoteSummaryResponse> items, long total, int page) {
}
