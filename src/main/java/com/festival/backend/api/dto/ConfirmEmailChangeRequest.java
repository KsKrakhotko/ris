package com.festival.backend.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ConfirmEmailChangeRequest(
        @Email @NotBlank String newEmail,
        @NotBlank @Pattern(regexp = "\\d{6}", message = "Код должен состоять из 6 цифр") String verificationCode) {
}
