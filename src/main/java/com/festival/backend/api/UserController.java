package com.festival.backend.api;

import com.festival.backend.api.dto.UpdateUserRolesRequest;
import com.festival.backend.api.dto.UserProfileResponse;
import com.festival.backend.api.dto.AdminStatsResponse;
import com.festival.backend.api.dto.ChangePasswordRequest;
import com.festival.backend.api.dto.ConfirmEmailChangeRequest;
import com.festival.backend.api.dto.SendEmailChangeCodeRequest;
import com.festival.backend.api.dto.UpdateProfileRequest;
import com.festival.backend.api.support.SecurityUtils;
import com.festival.backend.application.service.ExportService;
import com.festival.backend.application.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final ExportService exportService;

    public UserController(UserService userService, ExportService exportService) {
        this.userService = userService;
        this.exportService = exportService;
    }

    @GetMapping("/me")
    public UserProfileResponse me() {
        return userService.me(SecurityUtils.currentUserId());
    }

    @PatchMapping("/me/profile")
    public UserProfileResponse updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/me/email/send-code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendEmailChangeCode(@Valid @RequestBody SendEmailChangeCodeRequest request) {
        userService.sendEmailChangeCode(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/me/email")
    public UserProfileResponse confirmEmailChange(@Valid @RequestBody ConfirmEmailChangeRequest request) {
        return userService.confirmEmailChange(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtils.currentUserId(), request);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<UserProfileResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return userService.listAll(pageable);
    }

    @GetMapping("/admin/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminStatsResponse adminStats() {
        return userService.adminStats();
    }

    @GetMapping("/admin/stats/export/pdf")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportAdminStatsPdf() {
        byte[] bytes = exportService.adminStatsPdf(userService.adminStats());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"admin-stats.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }

    @GetMapping("/admin/stats/export/excel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportAdminStatsExcel() {
        byte[] bytes = exportService.adminStatsExcel(userService.adminStats());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"admin-stats.xls\"")
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel"))
                .body(bytes);
    }

    @PatchMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public UserProfileResponse updateRoles(@PathVariable long id, @Valid @RequestBody UpdateUserRolesRequest request) {
        return userService.updateRoles(id, request);
    }
}
