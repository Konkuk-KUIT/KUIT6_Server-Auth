package com.example.kuit.model;

import java.time.Instant;

public record RefreshToken(
        String username,
        String token,
        Instant expiresAt
) {
    public static RefreshToken of(String username, String token) {
        return new RefreshToken(username, token, Instant.now().plusSeconds(60L * 60L * 24L * 7L)); // 7일짜리 예시
    }
    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }
}
