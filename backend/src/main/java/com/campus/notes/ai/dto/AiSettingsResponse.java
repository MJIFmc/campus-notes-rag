package com.campus.notes.ai.dto;

public record AiSettingsResponse(
        String provider,
        String baseUrl,
        String model,
        boolean configured) {
}
