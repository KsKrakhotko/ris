package com.festival.backend.api.dto;

import jakarta.validation.constraints.Size;

public record FestivalApplicationRequest(@Size(max = 1024) String message) {
}
