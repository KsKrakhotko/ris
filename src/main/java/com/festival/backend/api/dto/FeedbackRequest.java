package com.festival.backend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FeedbackRequest(
        @NotBlank @Size(max = 4000) String message,
        @Size(max = 255) String replyEmail,
        @Size(max = 120) String senderName) {
}
