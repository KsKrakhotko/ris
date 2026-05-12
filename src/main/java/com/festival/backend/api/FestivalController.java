package com.festival.backend.api;

import com.festival.backend.api.dto.FestivalCreateRequest;
import com.festival.backend.api.dto.FestivalResponse;
import com.festival.backend.api.dto.FestivalStatsResponse;
import com.festival.backend.api.dto.FestivalUpdateRequest;
import com.festival.backend.api.dto.WeatherResponse;
import com.festival.backend.api.reflection.DocumentedOperation;
import com.festival.backend.api.support.SecurityUtils;
import com.festival.backend.application.service.FestivalService;
import com.festival.backend.application.service.ExportService;
import com.festival.backend.application.service.ProgramService;
import com.festival.backend.application.service.UserService;
import com.festival.backend.application.service.WeatherApplicationService;
import com.festival.backend.domain.model.FestivalStatus;
import com.festival.backend.infrastructure.mail.ProgramExportMailSender;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/festivals")
public class FestivalController {

    private final FestivalService festivalService;
    private final WeatherApplicationService weatherApplicationService;
    private final ProgramService programService;
    private final ExportService exportService;
    private final ProgramExportMailSender programExportMailSender;
    private final UserService userService;

    public FestivalController(
            FestivalService festivalService,
            WeatherApplicationService weatherApplicationService,
            ProgramService programService,
            ExportService exportService,
            ProgramExportMailSender programExportMailSender,
            UserService userService) {
        this.festivalService = festivalService;
        this.weatherApplicationService = weatherApplicationService;
        this.programService = programService;
        this.exportService = exportService;
        this.programExportMailSender = programExportMailSender;
        this.userService = userService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public FestivalResponse create(@Valid @RequestBody FestivalCreateRequest request) {
        return festivalService.create(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public FestivalResponse update(@PathVariable long id, @Valid @RequestBody FestivalUpdateRequest request) {
        return festivalService.update(SecurityUtils.currentUserId(), id, request);
    }

    @GetMapping
    @DocumentedOperation("Публичный список фестивалей с пагинацией, фильтром по статусу и дате начала")
    public Page<FestivalResponse> list(
            @RequestParam Optional<FestivalStatus> status,
            @RequestParam Optional<LocalDate> fromDate,
            @PageableDefault(size = 10) Pageable pageable) {
        return festivalService.list(status, fromDate, pageable);
    }

    @GetMapping("/{id}")
    public FestivalResponse get(@PathVariable long id) {
        return festivalService.get(id);
    }

    @GetMapping("/{id}/stats")
    @PreAuthorize("isAuthenticated()")
    public FestivalStatsResponse stats(@PathVariable long id) {
        return festivalService.stats(SecurityUtils.currentUserId(), id);
    }

    @GetMapping("/{id}/weather")
    public WeatherResponse weather(@PathVariable long id) {
        return weatherApplicationService.forFestival(id);
    }

    @GetMapping("/{id}/program/export/pdf")
    public ResponseEntity<byte[]> exportProgramPdf(@PathVariable long id) {
        FestivalResponse festival = festivalService.get(id);
        var program = programService.schedule(id, Optional.empty());
        byte[] bytes = exportService.festivalProgramPdf(festival, program);
        String fileName = "festival-program-" + id + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }

    @PostMapping("/{id}/program/export/pdf/email")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> sendProgramPdfToEmail(@PathVariable long id) {
        FestivalResponse festival = festivalService.get(id);
        var program = programService.schedule(id, Optional.empty());
        byte[] bytes = exportService.festivalProgramPdf(festival, program);
        String accountEmail = userService.me(SecurityUtils.currentUserId()).email();
        programExportMailSender.sendProgramPdf(accountEmail, festival.name(), bytes);
        return ResponseEntity.noContent().build();
    }
}
