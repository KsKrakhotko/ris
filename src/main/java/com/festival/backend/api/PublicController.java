package com.festival.backend.api;

import com.festival.backend.api.dto.FeedbackRequest;
import com.festival.backend.api.dto.ReviewCreateRequest;
import com.festival.backend.api.dto.ReviewListResponse;
import com.festival.backend.api.dto.ReviewResponse;
import com.festival.backend.api.dto.SiteInfoResponse;
import com.festival.backend.api.support.SecurityUtils;
import com.festival.backend.application.service.PublicFeedbackService;
import com.festival.backend.application.service.ServiceReviewService;
import com.festival.backend.config.PublicSiteProperties;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
public class PublicController {

    private final PublicSiteProperties siteProperties;
    private final ServiceReviewService reviewService;
    private final PublicFeedbackService publicFeedbackService;

    public PublicController(
            PublicSiteProperties siteProperties,
            ServiceReviewService reviewService,
            PublicFeedbackService publicFeedbackService) {
        this.siteProperties = siteProperties;
        this.reviewService = reviewService;
        this.publicFeedbackService = publicFeedbackService;
    }

    @GetMapping("/site-info")
    public SiteInfoResponse siteInfo() {
        return new SiteInfoResponse(
                siteProperties.supportEmail(),
                siteProperties.supportPhone(),
                siteProperties.officeHours(),
                siteProperties.officeAddress(),
                siteProperties.mapEmbedUrl(),
                siteProperties.instagramUrl(),
                siteProperties.telegramUrl());
    }

    @GetMapping("/reviews")
    public ReviewListResponse reviews() {
        return reviewService.list();
    }

    @PostMapping("/reviews")
    public ReviewResponse createReview(@Valid @RequestBody ReviewCreateRequest request) {
        return reviewService.create(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/feedback")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void feedback(@Valid @RequestBody FeedbackRequest request) {
        publicFeedbackService.submit(SecurityUtils.optionalUserId(), request);
    }
}
