package com.placement.portal.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

// Sends one HTML email in the background.
// While developing, the mail server is Mailpit (docker compose up mailpit): every email
// lands in its web inbox at http://localhost:8025 instead of reaching a real person.
// If no mail server is configured (no spring.mail.host) or portal.mail.enabled=false,
// the email is only written to the log, and the portal keeps working.
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean enabled;
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> mailSender,
            @Value("${portal.mail.enabled:true}") boolean enabled,
            @Value("${portal.mail.from:Placement Cell <placement-cell@portal.local>}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    // A file sent with an email (e.g. an interview's calendar invite)
    public record Attachment(String fileName, String contentType, byte[] bytes) {
    }

    @Async
    public void send(String to, String subject, String html) {
        sendWithAttachment(to, subject, html, null);
    }

    @Async
    public void send(String to, String subject, String html, Attachment attachment) {
        sendWithAttachment(to, subject, html, attachment);
    }

    private void sendWithAttachment(String to, String subject, String html, Attachment attachment) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!enabled || sender == null) {
            log.info("Email not sent (mail is {}): \"{}\" to {}",
                    enabled ? "not configured" : "disabled", subject, to);
            return;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, attachment != null, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            if (attachment != null) {
                helper.addAttachment(attachment.fileName(),
                        new org.springframework.core.io.ByteArrayResource(attachment.bytes()), attachment.contentType());
            }
            sender.send(message);
            log.debug("Email sent: \"{}\" to {}", subject, to);
        } catch (MailException | MessagingException e) {
            // A failed email must never break the action that triggered it
            log.warn("Could not send \"{}\" to {}: {}", subject, to, e.getMessage());
        }
    }
}
