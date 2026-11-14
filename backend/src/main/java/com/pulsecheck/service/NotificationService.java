package com.pulsecheck.service;

import com.pulsecheck.entity.Incident;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.NotificationSettings;
import com.pulsecheck.entity.User;
import com.pulsecheck.repository.IncidentRepository;
import com.pulsecheck.repository.NotificationSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sends incident DOWN and RECOVERY email alerts when SMTP is configured.
 * If mail credentials are absent or sending fails, monitoring continues normally
 * and notification flags are only set when delivery actually succeeds.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mailSender;
    private final NotificationSettingsRepository settingsRepository;
    private final IncidentRepository incidentRepository;
    private final String mailHost;
    private final String fromAddress;

    public NotificationService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            NotificationSettingsRepository settingsRepository,
            IncidentRepository incidentRepository,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${pulsecheck.mail.from:noreply@pulsecheck.local}") String fromAddress
    ) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.settingsRepository = settingsRepository;
        this.incidentRepository = incidentRepository;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
    }

    public boolean isMailConfigured() {
        return mailSender != null && mailHost != null && !mailHost.isBlank();
    }

    @Transactional
    public void sendDownAlert(Incident incident) {
        if (incident.isDownNotified() || !isMailConfigured()) {
            return;
        }

        Monitor monitor = incident.getMonitor();
        User owner = monitor.getUser();
        NotificationSettings settings = settingsRepository.findByUserId(owner.getId()).orElse(null);
        if (settings == null || !settings.isEmailEnabled() || !settings.isAlertOnDown()) {
            return;
        }

        String recipient = resolveRecipient(settings, owner);
        String subject = "[PulseCheck] DOWN: " + monitor.getName();
        String body = String.format(
                "Monitor '%s' (%s) is DOWN.%n%nStarted at: %s%nDetails: %s%n",
                monitor.getName(),
                monitor.getUrl(),
                incident.getStartedAt(),
                incident.getErrorDetails() != null ? incident.getErrorDetails() : "No details"
        );

        if (sendEmail(recipient, subject, body)) {
            incident.setDownNotified(true);
            incidentRepository.save(incident);
        }
    }

    @Transactional
    public void sendRecoveryAlert(Incident incident) {
        if (incident.isRecoveryNotified() || !isMailConfigured()) {
            return;
        }

        Monitor monitor = incident.getMonitor();
        User owner = monitor.getUser();
        NotificationSettings settings = settingsRepository.findByUserId(owner.getId()).orElse(null);
        if (settings == null || !settings.isEmailEnabled() || !settings.isAlertOnRecovery()) {
            return;
        }

        String recipient = resolveRecipient(settings, owner);
        String subject = "[PulseCheck] RECOVERED: " + monitor.getName();
        String body = String.format(
                "Monitor '%s' (%s) has RECOVERED.%n%nResolved at: %s%nDowntime duration: %d seconds%n",
                monitor.getName(),
                monitor.getUrl(),
                incident.getResolvedAt(),
                incident.getDurationSeconds() != null ? incident.getDurationSeconds() : 0L
        );

        if (sendEmail(recipient, subject, body)) {
            incident.setRecoveryNotified(true);
            incidentRepository.save(incident);
        }
    }

    private String resolveRecipient(NotificationSettings settings, User owner) {
        String custom = settings.getAlertEmail();
        return (custom != null && !custom.isBlank()) ? custom.trim() : owner.getEmail();
    }

    private boolean sendEmail(String to, String subject, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            return true;
        } catch (MailException ex) {
            log.warn("Failed to send alert email to {}: {}", to, ex.getMessage());
            return false;
        }
    }
}
