package com.novahire.notification;

import com.novahire.events.*;
import jakarta.persistence.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "notifications")
class NotificationEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private String recipientEmail;

    @Column(nullable = false, length = 600)
    private String message;

    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getRecipientEmail() { return recipientEmail; }
    public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Instant getCreatedAt() { return createdAt; }
}

interface NotificationRepo extends JpaRepository<NotificationEntity, Long> {
    List<NotificationEntity> findAllByOrderByCreatedAtDesc();
    List<NotificationEntity> findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(String email);
}

@Component
class JobPortalEventConsumers {

    private static final Logger log = LoggerFactory.getLogger(JobPortalEventConsumers.class);
    private final NotificationRepo repo;

    JobPortalEventConsumers(NotificationRepo repo) {
        this.repo = repo;
    }

    @KafkaListener(topics = KafkaTopics.JOB_CREATED, groupId = "notification-service-group")
    public void onJobCreated(JobCreatedEvent event) {
        log.info("Consumed JobCreatedEvent: jobId={}, title={}", event.jobId(), event.title());
        save("JOB_CREATED", event.recruiterEmail(),
                "New job published: " + event.title() + " at " + event.companyName() + " (" + event.location() + ")");
    }

    @KafkaListener(topics = KafkaTopics.APPLICATION_SUBMITTED, groupId = "notification-service-group")
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {
        log.info("Consumed ApplicationSubmittedEvent: appId={}", event.applicationId());
        save("APPLICATION_SUBMITTED", event.applicantEmail(),
                "Application received for " + event.jobTitle() + " at " + event.companyName());
    }

    @KafkaListener(topics = KafkaTopics.APPLICATION_STATUS_UPDATED, groupId = "notification-service-group")
    public void onApplicationStatusUpdated(ApplicationStatusUpdatedEvent event) {
        log.info("Consumed ApplicationStatusUpdatedEvent: appId={}, status={}", event.applicationId(), event.newStatus());
        save("APPLICATION_STATUS_UPDATED", event.applicantEmail(),
                "Your application for " + event.jobTitle() + " moved from " + event.previousStatus() + " to " + event.newStatus());
    }

    @KafkaListener(topics = KafkaTopics.RESUME_UPLOADED, groupId = "notification-service-group")
    public void onResumeUploaded(ResumeUploadedEvent event) {
        log.info("Consumed ResumeUploadedEvent: resumeId={}", event.resumeId());
        save("RESUME_UPLOADED", event.candidateEmail(),
                "Resume '" + event.fileName() + "' analyzed (AI Score: " + event.aiScore() + "%)");
    }

    private void save(String type, String email, String message) {
        NotificationEntity n = new NotificationEntity();
        n.setEventType(type);
        n.setRecipientEmail(email != null ? email : "system@novahire.local");
        n.setMessage(message);
        repo.save(n);
    }
}

@RestController
@RequestMapping("/api/notifications")
class NotificationRestController {
    private final NotificationRepo repo;

    NotificationRestController(NotificationRepo repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<NotificationEntity> all(@RequestParam(required = false) String email) {
        if (email != null && !email.isBlank()) {
            return repo.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(email);
        }
        return repo.findAllByOrderByCreatedAtDesc();
    }
}
