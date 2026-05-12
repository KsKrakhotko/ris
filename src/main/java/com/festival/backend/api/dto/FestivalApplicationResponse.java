package com.festival.backend.api.dto;

import com.festival.backend.domain.model.ApplicationStatus;

import java.time.Instant;

public record FestivalApplicationResponse(
        long id,
        long festivalId,
        String festivalName,
        long userId,
        String userEmail,
        ApplicationStatus status,
        String message,
        Instant createdAt) {
}
