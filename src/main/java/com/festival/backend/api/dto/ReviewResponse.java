package com.festival.backend.api.dto;

import java.time.Instant;

public record ReviewResponse(long id, String authorDisplay, int stars, String comment, Instant createdAt) {
}
