package com.festival.backend.application.service;

import com.festival.backend.domain.exception.ConflictException;
import com.festival.backend.domain.exception.DomainException;
import com.festival.backend.infrastructure.mail.RegistrationMailSender;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RegistrationVerificationService {

    private static final int CODE_LENGTH = 6;
    private static final long TTL_SECONDS = 600;

    private final UserRepository userRepository;
    private final RegistrationMailSender registrationMailSender;
    private final Environment environment;
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, PendingCode> pending = new ConcurrentHashMap<>();

    public RegistrationVerificationService(
            UserRepository userRepository,
            RegistrationMailSender registrationMailSender,
            Environment environment) {
        this.userRepository = userRepository;
        this.registrationMailSender = registrationMailSender;
        this.environment = environment;
    }

    public void sendCode(String emailRaw) {
        String email = normalizeEmail(emailRaw);
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email уже зарегистрирован");
        }
        String code = randomDigits(CODE_LENGTH);
        registrationMailSender.sendRegistrationCode(email, code);
        pending.put(email, new PendingCode(code, Instant.now().plusSeconds(TTL_SECONDS)));
    }

    public void verifyAndConsume(String emailRaw, String codeRaw) {
        String email = normalizeEmail(emailRaw);
        String code = codeRaw == null ? "" : codeRaw.trim();
        PendingCode pendingCode = pending.get(email);
        if (pendingCode == null) {
            throw new DomainException("Сначала запросите код подтверждения на почту");
        }
        if (pendingCode.expiresAt().isBefore(Instant.now())) {
            pending.remove(email);
            throw new DomainException("Код истёк, запросите новый");
        }
        if (!constantTimeEquals(pendingCode.code(), code)) {
            throw new DomainException("Неверный код подтверждения");
        }
        pending.remove(email);
    }

    public String peekStoredCodeForTests(String emailRaw) {
        if (!Arrays.asList(environment.getActiveProfiles()).contains("test")) {
            throw new IllegalStateException("peekStoredCodeForTests только в профиле test");
        }
        String email = normalizeEmail(emailRaw);
        PendingCode p = pending.get(email);
        return p == null ? null : p.code();
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String randomDigits(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int r = 0;
        for (int i = 0; i < a.length(); i++) {
            r |= a.charAt(i) ^ b.charAt(i);
        }
        return r == 0;
    }

    private record PendingCode(String code, Instant expiresAt) {
    }
}
