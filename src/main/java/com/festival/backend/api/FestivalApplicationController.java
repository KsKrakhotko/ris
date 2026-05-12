package com.festival.backend.api;

import com.festival.backend.api.dto.ApplicationDecisionRequest;
import com.festival.backend.api.dto.FestivalApplicationRequest;
import com.festival.backend.api.dto.FestivalApplicationResponse;
import com.festival.backend.api.support.SecurityUtils;
import com.festival.backend.application.service.FestivalApplicationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class FestivalApplicationController {

    private final FestivalApplicationService applicationService;

    public FestivalApplicationController(FestivalApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/festivals/{festivalId}/applications")
    @PreAuthorize("hasRole('PARTICIPANT')")
    public FestivalApplicationResponse submit(
            @PathVariable long festivalId,
            @Valid @RequestBody FestivalApplicationRequest request) {
        return applicationService.submit(SecurityUtils.currentUserId(), festivalId, request);
    }

    @GetMapping("/me/festival-applications")
    @PreAuthorize("hasRole('PARTICIPANT')")
    public Page<FestivalApplicationResponse> myApplications(@PageableDefault(size = 10) Pageable pageable) {
        return applicationService.myApplications(SecurityUtils.currentUserId(), pageable);
    }

    @GetMapping("/festivals/{festivalId}/my-application")
    @PreAuthorize("hasRole('PARTICIPANT')")
    public ResponseEntity<FestivalApplicationResponse> myApplicationForFestival(@PathVariable long festivalId) {
        return applicationService.findOwnApplication(SecurityUtils.currentUserId(), festivalId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/festival-applications/{applicationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PARTICIPANT')")
    public void withdrawApplication(@PathVariable long applicationId) {
        applicationService.withdrawOwn(SecurityUtils.currentUserId(), applicationId);
    }

    @GetMapping("/festivals/{festivalId}/applications")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public Page<FestivalApplicationResponse> festivalApplications(
            @PathVariable long festivalId,
            @PageableDefault(size = 10) Pageable pageable) {
        return applicationService.festivalApplications(SecurityUtils.currentUserId(), festivalId, pageable);
    }

    @PatchMapping("/festival-applications/{applicationId}")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public FestivalApplicationResponse decide(
            @PathVariable long applicationId,
            @Valid @RequestBody ApplicationDecisionRequest request) {
        return applicationService.decide(SecurityUtils.currentUserId(), applicationId, request);
    }
}
