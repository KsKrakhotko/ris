package com.festival.backend.api;

import com.festival.backend.api.dto.LoginRequest;
import com.festival.backend.api.dto.RefreshRequest;
import com.festival.backend.api.dto.RegisterRequest;
import com.festival.backend.api.dto.SendRegistrationCodeRequest;
import com.festival.backend.api.dto.TokenResponse;
import com.festival.backend.application.service.AuthService;
import com.festival.backend.application.service.RegistrationVerificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationVerificationService registrationVerificationService;

    public AuthController(AuthService authService, RegistrationVerificationService registrationVerificationService) {
        this.authService = authService;
        this.registrationVerificationService = registrationVerificationService;
    }

    @PostMapping("/register/send-code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendRegistrationCode(@Valid @RequestBody SendRegistrationCodeRequest request) {
        registrationVerificationService.sendCode(request.email());
    }

    @PostMapping("/register")
    public TokenResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }
}
