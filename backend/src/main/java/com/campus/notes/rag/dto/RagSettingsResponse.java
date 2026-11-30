package com.campus.notes.rag.dto;

public record RagSettingsResponse(
        String provider,
        String baseUrl,
        String model,
        int dimension,
        long totalNotes,
        long indexedNotes,
        long pendingNotes,
        long processingNotes,
        long failedNotes) {
}
