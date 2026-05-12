package com.festival.backend.api.dto;

import java.util.List;

public record ReviewListResponse(List<ReviewResponse> reviews, double averageStars, long totalReviews) {
}
