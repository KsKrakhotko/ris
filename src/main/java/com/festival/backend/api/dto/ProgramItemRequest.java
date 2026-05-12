package com.festival.backend.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ProgramItemRequest(
        @NotBlank @Size(max = 255) String title,
        String description,
        @NotNull Instant startsAt,
        @NotNull Instant endsAt,
        @NotBlank @Size(max = 512) String venue,
        @NotNull @Min(1) Integer capacity) {
}
