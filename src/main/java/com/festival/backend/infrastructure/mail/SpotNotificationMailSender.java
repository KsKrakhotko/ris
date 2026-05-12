package com.festival.backend.infrastructure.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SpotNotificationMailSender {

    private static final Logger log = LoggerFactory.getLogger(SpotNotificationMailSender.class);

    private final JavaMailSender mailSender;
    private final String configuredFrom;
    private final String smtpUsername;
    private final String frontendUrl;

    public SpotNotificationMailSender(
            org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.registration.mail-from:}") String configuredFrom,
            @Value("${spring.mail.username:}") String smtpUsername,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.configuredFrom = configuredFrom == null ? "" : configuredFrom.trim();
        this.smtpUsername = smtpUsername == null ? "" : smtpUsername.trim();
        this.frontendUrl = frontendUrl == null ? "http://localhost:5173" : frontendUrl.replaceAll("/$", "");
    }

    public void sendSpotAvailable(String toEmail, String programTitle, String festivalName, long festivalId, long programItemId) {
        String link = frontendUrl + "/festivals/" + festivalId;
        String subject = "Свободное место в программе — " + festivalName;
        String text = "Здравствуйте!\n\nОсвободилось место на мероприятии: «" + programTitle + "» (фестиваль «" + festivalName + "»).\n\n"
                + "Запишитесь в интерфейсе, пока места снова не заняли: " + link + "\n\n"
                + "Если вы уже не хотите участвовать, просто проигнорируйте это письмо.\n";

        if (mailSender == null) {
            log.warn("Почта не настроена. Уведомление о месте для {} (программа id={}): {}", toEmail, programItemId, subject);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(resolveFromAddress());
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(text);
        try {
            mailSender.send(message);
            log.info("Отправлено уведомление о свободном месте на {}", toEmail);
        } catch (MailException ex) {
            log.error("Не удалось отправить уведомление о месте на {}: {}", toEmail, ex.getMessage(), ex);
        }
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
