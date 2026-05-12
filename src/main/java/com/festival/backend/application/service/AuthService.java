package com.festival.backend.application.service;

import com.festival.backend.api.dto.LoginRequest;
import com.festival.backend.api.dto.RegisterRequest;
import com.festival.backend.api.dto.TokenResponse;
import com.festival.backend.domain.exception.ConflictException;
import com.festival.backend.domain.exception.DomainException;
import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.persistence.entity.RefreshTokenEntity;
import com.festival.backend.infrastructure.persistence.entity.RoleEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.RefreshTokenRepository;
import com.festival.backend.infrastructure.persistence.repository.RoleRepository;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import com.festival.backend.infrastructure.security.TokenHasher;
import com.festival.backend.infrastructure.security.jwt.JwtTokenFactory;
import com.festival.backend.infrastructure.security.jwt.JwtTokenParser;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenFactory jwtTokenFactory;
    private final JwtTokenParser jwtTokenParser;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RegistrationVerificationService registrationVerificationService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenFactory jwtTokenFactory,
            JwtTokenParser jwtTokenParser,
            RefreshTokenRepository refreshTokenRepository,
            RegistrationVerificationService registrationVerificationService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenFactory = jwtTokenFactory;
        this.jwtTokenParser = jwtTokenParser;
        this.refreshTokenRepository = refreshTokenRepository;
        this.registrationVerificationService = registrationVerificationService;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        registrationVerificationService.verifyAndConsume(email, request.verificationCode());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email уже зарегистрирован");
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setEnabled(true);
        RoleEntity role = roleRepository.findByName(RoleName.PARTICIPANT)
                .orElseThrow(() -> new DomainException("Роль PARTICIPANT не найдена"));
        user.getRoles().add(role);
        userRepository.save(user);
        return buildTokens(user);
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new DomainException("Неверный email или пароль"));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new DomainException("Неверный email или пароль");
        }
        if (!user.isEnabled()) {
            throw new DomainException("Учётная запись отключена");
        }
        return buildTokens(user);
    }

    @Transactional
    public TokenResponse refresh(String refreshTokenRaw) {
        if (!jwtTokenParser.isRefreshToken(refreshTokenRaw)) {
            throw new DomainException("Некорректный refresh-токен");
        }
        Long userId = jwtTokenParser.userId(refreshTokenRaw)
                .orElseThrow(() -> new DomainException("Некорректный refresh-токен"));
        String hash = TokenHasher.sha256Hex(refreshTokenRaw);
        RefreshTokenEntity stored = refreshTokenRepository.findByTokenHashAndRevokedIsFalse(hash)
                .orElseThrow(() -> new DomainException("Refresh-токен отозван или не найден"));
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw new DomainException("Refresh-токен истёк");
        }
        if (!stored.getUser().getId().equals(userId)) {
            throw new DomainException("Некорректный refresh-токен");
        }
        stored.setRevoked(true);
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException("Пользователь не найден"));
        return buildTokens(user);
    }

    @Transactional
    public TokenPair issueTokensAfterOAuth(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof OidcUser oidcUser)) {
            throw new DomainException("Неподдерживаемый тип входа");
        }
        UserEntity user = userRepository.findByGoogleSub(oidcUser.getSubject())
                .orElseThrow(() -> new DomainException("Пользователь не найден после OAuth"));
        TokenResponse tokens = buildTokens(user);
        return new TokenPair(tokens.accessToken(), tokens.refreshToken());
    }

    private TokenResponse buildTokens(UserEntity user) {
        Set<RoleName> roles = user.getRoles().stream().map(RoleEntity::getName).collect(Collectors.toSet());
        String access = jwtTokenFactory.createAccessToken(user.getId(), user.getEmail(), roles);
        String refresh = jwtTokenFactory.createRefreshToken(user.getId());
        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setUser(user);
        entity.setTokenHash(TokenHasher.sha256Hex(refresh));
        entity.setExpiresAt(Instant.now().plusSeconds(jwtTokenFactory.refreshTtlSeconds()));
        entity.setRevoked(false);
        refreshTokenRepository.save(entity);
        return new TokenResponse(access, refresh, jwtTokenFactory.refreshTtlSeconds());
    }

    public record TokenPair(String accessToken, String refreshToken) {
    }
}
