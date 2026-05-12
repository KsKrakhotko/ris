package com.festival.backend.api.dto;

public record AdminStatsResponse(
        long totalUsers,
        long totalFestivals,
        long draftFestivals,
        long publishedFestivals,
        long activeFestivals,
        long completedFestivals,
        long cancelledFestivals,
        long totalApplications,
        long pendingApplications,
        long approvedApplications,
        long rejectedApplications,
        long totalProgramItems,
        long totalProgramRegistrations,
        long totalReviews) {
}
