package com.festival.backend.application.service;

import com.festival.backend.domain.exception.ConflictException;
import com.festival.backend.domain.exception.DomainException;
import com.festival.backend.domain.exception.NotFoundException;
import com.festival.backend.infrastructure.mail.RegistrationMailSender;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EmailChangeVerificationService {

    private static final int CODE_LENGTH = 6;
    private static final long TTL_SECONDS = 600;

    private final UserRepository userRepository;
    private final RegistrationMailSender registrationMailSender;
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<Long, PendingEmailChange> pending = new ConcurrentHashMap<>();

    public EmailChangeVerificationService(UserRepository userRepository, RegistrationMailSender registrationMailSender) {
        this.userRepository = userRepository;
        this.registrationMailSender = registrationMailSender;
    }

    public void sendCode(long userId, String newEmailRaw) {
        UserEntity user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        String newEmail = normalizeEmail(newEmailRaw);
        String oldEmail = normalizeEmail(user.getEmail());
        if (newEmail.equals(oldEmail)) {
            throw new DomainException("Новая почта совпадает с текущей");
        }
        if (userRepository.existsByEmail(newEmail)) {
            throw new ConflictException("Email уже зарегистрирован");
        }

        String code = randomDigits(CODE_LENGTH);
        registrationMailSender.sendEmailChangeCode(newEmail, code);
        pending.put(userId, new PendingEmailChange(newEmail, code, Instant.now().plusSeconds(TTL_SECONDS)));
    }

    public String verifyAndConsume(long userId, String newEmailRaw, String codeRaw) {
        String newEmail = normalizeEmail(newEmailRaw);
        String code = codeRaw == null ? "" : codeRaw.trim();
        PendingEmailChange pendingChange = pending.get(userId);
        if (pendingChange == null) {
            throw new DomainException("Сначала запросите код подтверждения");
        }
        if (pendingChange.expiresAt().isBefore(Instant.now())) {
            pending.remove(userId);
            throw new DomainException("Код истёк, запросите новый");
        }
        if (!pendingChange.newEmail().equals(newEmail)) {
            throw new DomainException("Код выдан для другого email");
        }
        if (!constantTimeEquals(pendingChange.code(), code)) {
            throw new DomainException("Неверный код подтверждения");
        }
        pending.remove(userId);
        return newEmail;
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

    private record PendingEmailChange(String newEmail, String code, Instant expiresAt) {
    }
}
