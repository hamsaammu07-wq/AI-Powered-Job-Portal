package com.novahire.application;

import com.novahire.events.ApplicationStatusUpdatedEvent;
import com.novahire.events.ApplicationSubmittedEvent;
import com.novahire.events.KafkaTopics;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "applications")
class ApplicationEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long jobId;

    private String jobTitle;
    private String companyName;
    private String recruiterEmail;

    @Column(nullable = false)
    private String applicantEmail;

    @Column(nullable = false)
    private String resumeFileName;

    @Column(length = 2500)
    private String coverLetter;

    private Integer matchScore = 80;
    private String status = "APPLIED";
    private Instant appliedAt = Instant.now();

    public Long getId() { return id; }
    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getRecruiterEmail() { return recruiterEmail; }
    public void setRecruiterEmail(String recruiterEmail) { this.recruiterEmail = recruiterEmail; }
    public String getApplicantEmail() { return applicantEmail; }
    public void setApplicantEmail(String applicantEmail) { this.applicantEmail = applicantEmail; }
    public String getResumeFileName() { return resumeFileName; }
    public void setResumeFileName(String resumeFileName) { this.resumeFileName = resumeFileName; }
    public String getCoverLetter() { return coverLetter; }
    public void setCoverLetter(String coverLetter) { this.coverLetter = coverLetter; }
    public Integer getMatchScore() { return matchScore; }
    public void setMatchScore(Integer matchScore) { this.matchScore = matchScore; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getAppliedAt() { return appliedAt; }
}

interface ApplicationRepo extends JpaRepository<ApplicationEntity, Long> {
    List<ApplicationEntity> findByApplicantEmailIgnoreCaseOrderByAppliedAtDesc(String email);
    List<ApplicationEntity> findByRecruiterEmailIgnoreCaseOrderByAppliedAtDesc(String email);
    boolean existsByJobIdAndApplicantEmailIgnoreCase(Long jobId, String email);
}

@Service
class JobLookupClient {
    private final RestClient restClient;

    JobLookupClient(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    record RemoteJobDto(Long id, String title, String companyName, String recruiterEmail, String status) {}

    public RemoteJobDto fetchJob(Long jobId) {
        return restClient.get()
                .uri("http://JOB-SERVICE/api/jobs/{id}", jobId)
                .retrieve()
                .body(RemoteJobDto.class);
    }
}

@RestController
@RequestMapping("/api/applications")
class ApplicationRestController {

    private final ApplicationRepo repo;
    private final JobLookupClient jobLookupClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final SecretKey signingKey;

    ApplicationRestController(
            ApplicationRepo repo,
            JobLookupClient jobLookupClient,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.jwt.secret}") String base64Secret
    ) {
        this.repo = repo;
        this.jobLookupClient = jobLookupClient;
        this.kafkaTemplate = kafkaTemplate;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
    }

    record ApplyReq(@NotNull Long jobId, @NotBlank String resumeFileName, @NotBlank String coverLetter) {}
    record StatusReq(@NotBlank String status) {}

    @PostMapping("/apply")
    public ResponseEntity<?> apply(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody ApplyReq req
    ) {
        Claims claims = parseClaims(authHeader);
        if (claims == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String applicantEmail = claims.getSubject();

        if (repo.existsByJobIdAndApplicantEmailIgnoreCase(req.jobId(), applicantEmail)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Already applied to this job"));
        }

        JobLookupClient.RemoteJobDto remoteJob = jobLookupClient.fetchJob(req.jobId());
        if (remoteJob == null || !"ACTIVE".equalsIgnoreCase(remoteJob.status())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Job is unavailable or inactive"));
        }

        ApplicationEntity entity = new ApplicationEntity();
        entity.setJobId(remoteJob.id());
        entity.setJobTitle(remoteJob.title());
        entity.setCompanyName(remoteJob.companyName());
        entity.setRecruiterEmail(remoteJob.recruiterEmail());
        entity.setApplicantEmail(applicantEmail);
        entity.setResumeFileName(req.resumeFileName());
        entity.setCoverLetter(req.coverLetter());
        entity = repo.save(entity);

        ApplicationSubmittedEvent event = new ApplicationSubmittedEvent(
                entity.getId(),
                entity.getJobId(),
                entity.getJobTitle(),
                entity.getCompanyName(),
                entity.getApplicantEmail(),
                entity.getRecruiterEmail(),
                entity.getMatchScore(),
                Instant.now()
        );
        kafkaTemplate.send(KafkaTopics.APPLICATION_SUBMITTED, String.valueOf(entity.getId()), event);

        return ResponseEntity.status(HttpStatus.CREATED).body(entity);
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Claims claims = parseClaims(authHeader);
        if (claims == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String role = String.valueOf(claims.get("role"));
        if ("RECRUITER".equalsIgnoreCase(role)) {
            return ResponseEntity.ok(repo.findByRecruiterEmailIgnoreCaseOrderByAppliedAtDesc(claims.getSubject()));
        }
        return ResponseEntity.ok(repo.findByApplicantEmailIgnoreCaseOrderByAppliedAtDesc(claims.getSubject()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody StatusReq req
    ) {
        Claims claims = parseClaims(authHeader);
        if (claims == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String role = String.valueOf(claims.get("role"));
        if (!"RECRUITER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        ApplicationEntity app = repo.findById(id).orElse(null);
        if (app == null) return ResponseEntity.notFound().build();

        String prevStatus = app.getStatus();
        app.setStatus(req.status().trim().toUpperCase());
        app = repo.save(app);

        ApplicationStatusUpdatedEvent event = new ApplicationStatusUpdatedEvent(
                app.getId(),
                app.getJobId(),
                app.getJobTitle(),
                app.getApplicantEmail(),
                prevStatus,
                app.getStatus(),
                Instant.now()
        );
        kafkaTemplate.send(KafkaTopics.APPLICATION_STATUS_UPDATED, String.valueOf(app.getId()), event);

        return ResponseEntity.ok(app);
    }

    private Claims parseClaims(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            return Jwts.parser().verifyWith(signingKey).build()
                    .parseSignedClaims(authHeader.substring(7)).getPayload();
        } catch (Exception ex) {
            return null;
        }
    }
}
