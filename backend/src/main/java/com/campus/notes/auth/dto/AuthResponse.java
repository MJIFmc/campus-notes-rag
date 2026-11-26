package com.campus.notes.auth.dto;

public record AuthResponse(String accessToken, long expiresIn, LoginUserResponse user) {
}
