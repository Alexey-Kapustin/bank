package dev.riverbank.auth.dto;

public record LoginResponse(
        String accessToken,
        long expiresIn,
        String refreshToken,
        long refreshExpiresIn,
        String tokenType,
        String idToken) {}
