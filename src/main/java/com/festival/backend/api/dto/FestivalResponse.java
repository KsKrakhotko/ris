package com.festival.backend.api.dto;

import com.festival.backend.domain.model.FestivalStatus;

import java.time.Instant;
import java.time.LocalDate;

public record FestivalResponse(
        long id,
        String name,
        String description,
        String location,
        LocalDate startDate,
        LocalDate endDate,
        FestivalStatus status,
        long organizerId,
        long viewCount,
        Instant createdAt) {
}
