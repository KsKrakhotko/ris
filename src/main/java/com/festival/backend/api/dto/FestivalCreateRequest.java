package com.festival.backend.api.dto;

import com.festival.backend.domain.model.FestivalStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record FestivalCreateRequest(
        @NotBlank @Size(max = 255) String name,
        String description,
        @NotBlank @Size(max = 512) String location,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull FestivalStatus status) {
}
