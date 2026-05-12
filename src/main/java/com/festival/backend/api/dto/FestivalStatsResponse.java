package com.festival.backend.api.dto;

public record FestivalStatsResponse(
        long pendingApplications,
        long approvedApplications,
        long rejectedApplications,
        long totalProgramRegistrations,
        long programItemCount) {
}
