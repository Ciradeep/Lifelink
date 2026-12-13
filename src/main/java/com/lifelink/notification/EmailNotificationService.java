package com.lifelink.notification;

import com.lifelink.alert.dto.AlertSummaryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Best-effort email alerts: a donor still sees the alert in the app (and gets
 * the live WebSocket push) even if this fails or is disabled entirely, since
 * the alert row is already persisted before this is ever called. Never lets
 * a mail-server problem affect the request/alert flow itself.
 */
@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String fromAddress;
    private final String baseUrl;

    public EmailNotificationService(
            JavaMailSender mailSender,
            @Value("${app.mail.enabled}") boolean enabled,
            @Value("${app.mail.from}") String fromAddress,
            @Value("${app.base-url}") String baseUrl
    ) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.fromAddress = fromAddress;
        this.baseUrl = baseUrl;
    }

    @Async
    public void sendAlertEmail(String donorEmail, AlertSummaryResponse alert) {
        if (!enabled) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(donorEmail);
            message.setSubject("Blood needed: %s at %s".formatted(alert.bloodGroup().getCode(), alert.hospitalName()));
            message.setText("""
                    %s needs %d unit(s) of %s blood, about %.1f km from you.

                    Log in to LifeLink to accept or decline: %s
                    """.formatted(alert.hospitalName(), alert.unitsNeeded(), alert.bloodGroup().getCode(),
                    alert.distanceKm(), baseUrl));
            mailSender.send(message);
        } catch (MailException e) {
            log.warn("Could not send alert email to {}: {}", donorEmail, e.getMessage());
        }
    }
}
