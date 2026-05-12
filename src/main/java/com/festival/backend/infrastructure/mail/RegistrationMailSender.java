package com.festival.backend.infrastructure.mail;

import com.festival.backend.domain.exception.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class RegistrationMailSender {

    private static final Logger log = LoggerFactory.getLogger(RegistrationMailSender.class);

    private final JavaMailSender mailSender;
    private final String configuredFrom;
    private final String smtpUsername;

    public RegistrationMailSender(
            org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.registration.mail-from:}") String configuredFrom,
            @Value("${spring.mail.username:}") String smtpUsername) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.configuredFrom = configuredFrom == null ? "" : configuredFrom.trim();
        this.smtpUsername = smtpUsername == null ? "" : smtpUsername.trim();
    }

    public void sendRegistrationCode(String toEmail, String code) {
        String subject = "Код подтверждения регистрации — FestivalHub";
        String text = "Здравствуйте!\n\nВаш код подтверждения регистрации: " + code
                + "\n\nКод действителен 10 минут. Если вы не запрашивали регистрацию, проигнорируйте это письмо.\n";
        sendPlainText(toEmail, subject, text, "кодом регистрации");
    }

    public void sendEmailChangeCode(String toEmail, String code) {
        String subject = "Код подтверждения смены email — FestivalHub";
        String text = "Здравствуйте!\n\nВаш код подтверждения смены email: " + code
                + "\n\nКод действителен 10 минут. Если вы не запрашивали смену email, проигнорируйте это письмо.\n";
        sendPlainText(toEmail, subject, text, "кодом смены email");
    }

    private void sendPlainText(String toEmail, String subject, String text, String kind) {
        if (mailSender == null) {
            log.warn(
                    "Почта не настроена (нет spring.mail.host / JavaMailSender). Письмо с {} для {} — задайте SMTP или смотрите application-local.example.yml",
                    kind,
                    toEmail,
                    text);
            return;
        }

        String from = resolveFromAddress();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(text);
        try {
            mailSender.send(message);
            log.info("Письмо с {} отправлено на {}", kind, toEmail);
        } catch (MailException ex) {
            log.error("Ошибка SMTP при отправке письма ({}) на {}: {}", kind, toEmail, ex.getMessage(), ex);
            throw new DomainException(
                    "Не удалось отправить письмо. Для Gmail поле «От» должно совпадать с адресом входа (spring.mail.username), "
                            + "пароль приложения — без пробелов. Проверьте лог сервера. Причина: "
                            + ex.getMessage());
        }
    }

    /**
     * Gmail и др. часто требуют, чтобы From совпадал с логином SMTP.
     */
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
