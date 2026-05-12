package com.festival.backend.infrastructure.mail;

import com.festival.backend.api.dto.FeedbackRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class FeedbackMailSender {

    private static final Logger log = LoggerFactory.getLogger(FeedbackMailSender.class);

    private final JavaMailSender mailSender;
    private final String configuredFrom;
    private final String smtpUsername;

    public FeedbackMailSender(
            org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.registration.mail-from:}") String configuredFrom,
            @Value("${spring.mail.username:}") String smtpUsername) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.configuredFrom = configuredFrom == null ? "" : configuredFrom.trim();
        this.smtpUsername = smtpUsername == null ? "" : smtpUsername.trim();
    }

    public void sendToInbox(String inboxTo, String replyToEmail, FeedbackRequest request, String senderDisplayName) {
        String subject = "[FestivalHub] Обратная связь";
        String name = senderDisplayName == null || senderDisplayName.isBlank() ? "Не указано" : senderDisplayName.trim();
        StringBuilder body = new StringBuilder();
        body.append(request.message().trim()).append("\n\n---\n");
        body.append("От: ").append(name).append("\n");
        body.append("Контакт для ответа: ").append(replyToEmail).append("\n");

        if (mailSender == null) {
            log.warn("Почта не настроена. Обратная связь не отправлена. Тема: {} | текст (кратко): {}", subject, preview(request.message()));
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(resolveFromAddress());
        message.setTo(inboxTo);
        message.setReplyTo(replyToEmail);
        message.setSubject(subject);
        message.setText(body.toString());
        try {
            mailSender.send(message);
            log.info("Обратная связь отправлена в {}", inboxTo);
        } catch (MailException ex) {
            log.error("Ошибка SMTP при отправке обратной связи: {}", ex.getMessage(), ex);
            throw new com.festival.backend.domain.exception.DomainException(
                    "Не удалось отправить сообщение. Проверьте настройки почты на сервере: " + ex.getMessage());
        }
    }

    private static String preview(String m) {
        String t = m == null ? "" : m.trim();
        return t.length() > 120 ? t.substring(0, 120) + "…" : t;
    }

    private String resolveFromAddress() {
        if (!configuredFrom.isEmpty()) {
            return configuredFrom;
        }
        if (!smtpUsername.isEmpty()) {
            return smtpUsername;
        }
        return "noreply@localhost";
    }
}
