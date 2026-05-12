package com.festival.backend.application.service;

import com.festival.backend.api.dto.FeedbackRequest;
import com.festival.backend.config.PublicSiteProperties;
import com.festival.backend.domain.exception.DomainException;
import com.festival.backend.infrastructure.mail.FeedbackMailSender;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class PublicFeedbackService {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final PublicSiteProperties siteProperties;
    private final FeedbackMailSender feedbackMailSender;
    private final UserRepository userRepository;

    public PublicFeedbackService(
            PublicSiteProperties siteProperties,
            FeedbackMailSender feedbackMailSender,
            UserRepository userRepository) {
        this.siteProperties = siteProperties;
        this.feedbackMailSender = feedbackMailSender;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public void submit(Optional<Long> currentUserId, FeedbackRequest request) {
        String replyTo = currentUserId.flatMap(userRepository::findById).map(UserEntity::getEmail).orElse(null);
        if (replyTo == null || replyTo.isBlank()) {
            String provided = request.replyEmail() == null ? "" : request.replyEmail().trim();
            if (provided.isBlank()) {
                throw new DomainException("Укажите email для ответа или войдите в аккаунт");
            }
            if (!EMAIL.matcher(provided).matches()) {
                throw new DomainException("Некорректный email");
            }
            replyTo = provided;
        }

        String fromRequest = request.senderName() == null ? "" : request.senderName().trim();
        if (currentUserId.isEmpty()) {
            if (fromRequest.length() < 2) {
                throw new DomainException("Укажите имя (не менее 2 символов)");
            }
        }

        String displayName =
                !fromRequest.isBlank()
                        ? fromRequest
                        : currentUserId
                                .flatMap(userRepository::findById)
                                .map(u -> (u.getFirstName() + " " + u.getLastName()).trim())
                                .filter(s -> !s.isBlank())
                                .orElse("Не указано");

        String inbox = siteProperties.feedbackInboxEmail();
        feedbackMailSender.sendToInbox(inbox, replyTo, request, displayName);
    }
}
