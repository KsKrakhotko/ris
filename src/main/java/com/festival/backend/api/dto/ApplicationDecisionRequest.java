package com.festival.backend.api.dto;

import com.festival.backend.domain.model.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ApplicationDecisionRequest(@NotNull ApplicationStatus decision) {
}
