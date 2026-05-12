package com.festival.backend.api;

import com.festival.backend.api.dto.ProgramItemRequest;
import com.festival.backend.api.dto.ProgramItemResponse;
import com.festival.backend.api.support.SecurityUtils;
import com.festival.backend.application.service.ProgramService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1")
public class ProgramController {

    private final ProgramService programService;

    public ProgramController(ProgramService programService) {
        this.programService = programService;
    }

    @PostMapping("/festivals/{festivalId}/programs")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public ProgramItemResponse createProgram(
            @PathVariable long festivalId,
            @Valid @RequestBody ProgramItemRequest request) {
        return programService.create(SecurityUtils.currentUserId(), festivalId, request);
    }

    @GetMapping("/festivals/{festivalId}/programs")
    public List<ProgramItemResponse> schedule(@PathVariable long festivalId) {
        Optional<Long> viewer = SecurityUtils.optionalUserId();
        return programService.schedule(festivalId, viewer);
    }

    @PutMapping("/program-items/{programItemId}")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public ProgramItemResponse updateProgram(
            @PathVariable long programItemId,
            @Valid @RequestBody ProgramItemRequest request) {
        return programService.update(SecurityUtils.currentUserId(), programItemId, request);
    }

    @DeleteMapping("/program-items/{programItemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public void deleteProgram(@PathVariable long programItemId) {
        programService.delete(SecurityUtils.currentUserId(), programItemId);
    }

    @PostMapping("/program-items/{programItemId}/registrations")
    @PreAuthorize("hasRole('PARTICIPANT')")
    public ProgramItemResponse register(@PathVariable long programItemId) {
        return programService.register(SecurityUtils.currentUserId(), programItemId);
    }

    @DeleteMapping("/program-items/{programItemId}/registrations/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PARTICIPANT')")
    public void cancel(@PathVariable long programItemId) {
        programService.cancelRegistration(SecurityUtils.currentUserId(), programItemId);
    }

    @PostMapping("/program-items/{programItemId}/favorites")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PARTICIPANT')")
    public void addFavorite(@PathVariable long programItemId) {
        programService.addFavorite(SecurityUtils.currentUserId(), programItemId);
    }

    @DeleteMapping("/program-items/{programItemId}/favorites/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PARTICIPANT')")
    public void removeFavorite(@PathVariable long programItemId) {
        programService.removeFavorite(SecurityUtils.currentUserId(), programItemId);
    }

    @PostMapping("/program-items/{programItemId}/spot-wait")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PARTICIPANT')")
    public void requestSpotWait(@PathVariable long programItemId) {
        programService.requestSpotNotification(SecurityUtils.currentUserId(), programItemId);
    }

    @DeleteMapping("/program-items/{programItemId}/spot-wait/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PARTICIPANT')")
    public void cancelSpotWait(@PathVariable long programItemId) {
        programService.cancelSpotNotification(SecurityUtils.currentUserId(), programItemId);
    }
}
