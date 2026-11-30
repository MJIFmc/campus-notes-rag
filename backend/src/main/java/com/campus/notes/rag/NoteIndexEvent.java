package com.campus.notes.rag;

public record NoteIndexEvent(Long userId, Long noteId, Integer contentVersion) {
}
