package com.festival.backend.api.dto;

public record SiteInfoResponse(
        String supportEmail,
        String supportPhone,
        String officeHours,
        String officeAddress,
        String mapEmbedUrl,
        String instagramUrl,
        String telegramUrl) {
}
