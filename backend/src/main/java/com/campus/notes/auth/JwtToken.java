package com.campus.notes.auth;

public record JwtToken(String accessToken, long expiresIn) {
}
