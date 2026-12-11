package com.novahire.job;

import com.novahire.events.JobCreatedEvent;
import com.novahire.events.KafkaTopics;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "jobs")
class JobEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String companyName;

    @Column(nullable = false)
    private String recruiterEmail;

    @Column(nullable = false)
    private String location;

    private String workMode = "Hybrid";
    private String jobType = "Full-time";
    private String salaryDisplay;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_skills", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "skill")
    private List<String> skills = new ArrayList<>();

    @Column(length = 500)
    private String summary;

    @Column(length = 4000)
    private String description;

    private String status = "ACTIVE";
    private Instant postedAt = Instant.now();

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getRecruiterEmail() { return recruiterEmail; }
    public void setRecruiterEmail(String recruiterEmail) { this.recruiterEmail = recruiterEmail; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getWorkMode() { return workMode; }
    public void setWorkMode(String workMode) { this.workMode = workMode; }
    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }
    public String getSalaryDisplay() { return salaryDisplay; }
    public void setSalaryDisplay(String salaryDisplay) { this.salaryDisplay = salaryDisplay; }
    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getPostedAt() { return postedAt; }
}

interface JobRepo extends JpaRepository<JobEntity, Long> {
    List<JobEntity> findByStatusOrderByPostedAtDesc(String status);

    @Query("""
        SELECT DISTINCT j FROM JobEntity j LEFT JOIN j.skills s
        WHERE j.status = 'ACTIVE'
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(s) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:location IS NULL OR :location = '' OR
               LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
        ORDER BY j.postedAt DESC
        """)
    List<JobEntity> search(@Param("keyword") String keyword, @Param("location") String location);
}

@RestController
@RequestMapping("/api/jobs")
class JobRestController {

    private final JobRepo jobRepo;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final SecretKey signingKey;

    JobRestController(
            JobRepo jobRepo,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.jwt.secret}") String base64Secret
    ) {
        this.jobRepo = jobRepo;
        this.kafkaTemplate = kafkaTemplate;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
    }

    record CreateJobReq(
            @NotBlank String title,
            @NotBlank String companyName,
            @NotBlank String location,
            String workMode,
            String jobType,
            String salaryDisplay,
            @NotEmpty List<String> skills,
            @NotBlank String summary,
            @NotBlank String description
    ) {}

    @PostMapping
    public ResponseEntity<?> createJob(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody CreateJobReq req
    ) {
        Claims claims = parseClaims(authHeader);
        if (claims == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String role = String.valueOf(claims.get("role"));
        if (!"RECRUITER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Recruiter role required"));
        }

        JobEntity job = new JobEntity();
        job.setTitle(req.title().trim());
        job.setCompanyName(req.companyName().trim());
        job.setRecruiterEmail(claims.getSubject());
        job.setLocation(req.location().trim());
        if (req.workMode() != null) job.setWorkMode(req.workMode());
        if (req.jobType() != null) job.setJobType(req.jobType());
        job.setSalaryDisplay(req.salaryDisplay());
        job.setSkills(new ArrayList<>(req.skills()));
        job.setSummary(req.summary());
        job.setDescription(req.description());
        job = jobRepo.save(job);

        JobCreatedEvent event = new JobCreatedEvent(
                job.getId(),
                job.getTitle(),
                job.getCompanyName(),
                job.getRecruiterEmail(),
                job.getLocation(),
                job.getSkills(),
                Instant.now()
        );
        kafkaTemplate.send(KafkaTopics.JOB_CREATED, String.valueOf(job.getId()), event);

        return ResponseEntity.status(HttpStatus.CREATED).body(job);
    }

    @GetMapping
    public List<JobEntity> getAllActiveJobs() {
        return jobRepo.findByStatusOrderByPostedAtDesc("ACTIVE");
    }

    @GetMapping("/search")
    public List<JobEntity> searchJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location
    ) {
        return jobRepo.search(keyword, location);
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobEntity> getById(@PathVariable Long id) {
        return jobRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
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
