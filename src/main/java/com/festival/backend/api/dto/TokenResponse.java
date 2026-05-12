package com.festival.backend.api.dto;

public record TokenResponse(String accessToken, String refreshToken, long refreshExpiresInSeconds) {
}
