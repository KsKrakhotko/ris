package com.festival.backend.infrastructure.mail;

import com.festival.backend.domain.exception.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class ProgramExportMailSender {

    private static final Logger log = LoggerFactory.getLogger(ProgramExportMailSender.class);

    private final JavaMailSender mailSender;
    private final String configuredFrom;
    private final String smtpUsername;

    public ProgramExportMailSender(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.registration.mail-from:}") String configuredFrom,
            @Value("${spring.mail.username:}") String smtpUsername) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.configuredFrom = configuredFrom == null ? "" : configuredFrom.trim();
        this.smtpUsername = smtpUsername == null ? "" : smtpUsername.trim();
    }

    public void sendProgramPdf(String toEmail, String festivalName, byte[] pdfBytes) {
        if (mailSender == null) {
            log.warn("Почта не настроена. PDF программы не отправлен на {}", toEmail);
            return;
        }
        try {
            var message = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(resolveFromAddress());
            helper.setTo(toEmail);
            helper.setSubject("Программа фестиваля — " + festivalName);
            helper.setText("Во вложении PDF с программой фестиваля \"" + festivalName + "\".");
            helper.addAttachment("program-" + sanitize(festivalName) + ".pdf", new org.springframework.core.io.ByteArrayResource(pdfBytes));
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException ex) {
            throw new DomainException("Не удалось отправить письмо с PDF: " + ex.getMessage());
        }
    }

    private String resolveFromAddress() {
        if (!configuredFrom.isEmpty()) return configuredFrom;
        if (!smtpUsername.isEmpty()) return smtpUsername;
        return "noreply@localhost";
    }

    private String sanitize(String value) {
        return value.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
