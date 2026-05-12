package com.festival.backend.api.dto;

import java.time.Instant;

public record ProgramItemResponse(
        long id,
        long festivalId,
        String title,
        String description,
        Instant startsAt,
        Instant endsAt,
        String venue,
        int capacity,
        long registeredCount,
        boolean favorite,
        boolean spotWaitRequested,
        boolean registeredByMe) {
}
