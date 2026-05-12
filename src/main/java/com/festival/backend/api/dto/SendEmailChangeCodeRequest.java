package com.festival.backend.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SendEmailChangeCodeRequest(@Email @NotBlank String newEmail) {
}
