package com.canteengo.security.dto;

import java.time.Instant;

public record TokenPair(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        Instant issuedAt
) {
    public static TokenPair of(String accessToken, String refreshToken, long expiresInSeconds) {
        return new TokenPair(
                accessToken,
                refreshToken,
                "Bearer",
                expiresInSeconds,
                Instant.now()
        );
    }
}
