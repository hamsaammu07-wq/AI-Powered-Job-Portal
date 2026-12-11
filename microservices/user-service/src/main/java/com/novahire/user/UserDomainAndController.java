package com.novahire.user;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "candidate_profiles")
class CandidateProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    private String fullName;
    private String headline;
    private String location;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "candidate_skills", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "skill")
    private List<String> skills = new ArrayList<>();

    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

@Entity
@Table(name = "recruiter_profiles")
class RecruiterProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    private String fullName;
    private String companyName;
    private String location;
    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

interface CandidateProfileRepo extends JpaRepository<CandidateProfile, Long> {
    Optional<CandidateProfile> findByEmailIgnoreCase(String email);
}

interface RecruiterProfileRepo extends JpaRepository<RecruiterProfile, Long> {
    Optional<RecruiterProfile> findByEmailIgnoreCase(String email);
}

@RestController
@RequestMapping("/api/profiles")
class ProfileRestController {

    private final CandidateProfileRepo candidateRepo;
    private final RecruiterProfileRepo recruiterRepo;
    private final SecretKey signingKey;

    ProfileRestController(
            CandidateProfileRepo candidateRepo,
            RecruiterProfileRepo recruiterRepo,
            @Value("${app.jwt.secret}") String base64Secret
    ) {
        this.candidateRepo = candidateRepo;
        this.recruiterRepo = recruiterRepo;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
    }

    record InitProfileReq(
            Long userId,
            String fullName,
            String email,
            String role,
            String companyName,
            String headline,
            String location,
            List<String> skills
    ) {}

    @PostMapping("/internal/init")
    public ResponseEntity<?> initProfile(@RequestBody InitProfileReq req) {
        if ("RECRUITER".equalsIgnoreCase(req.role())) {
            RecruiterProfile rp = recruiterRepo.findByEmailIgnoreCase(req.email())
                    .orElseGet(RecruiterProfile::new);
            rp.setEmail(req.email().toLowerCase());
            rp.setFullName(req.fullName());
            rp.setCompanyName(req.companyName() != null ? req.companyName() : "Tech Corp");
            rp.setLocation(req.location() != null ? req.location() : "Remote");
            rp.setUpdatedAt(Instant.now());
            return ResponseEntity.status(HttpStatus.CREATED).body(recruiterRepo.save(rp));
        }

        CandidateProfile cp = candidateRepo.findByEmailIgnoreCase(req.email())
                .orElseGet(CandidateProfile::new);
        cp.setEmail(req.email().toLowerCase());
        cp.setFullName(req.fullName());
        cp.setHeadline(req.headline() != null ? req.headline() : "Java Full Stack Developer");
        cp.setLocation(req.location() != null ? req.location() : "Remote");
        cp.setSkills(req.skills() != null ? new ArrayList<>(req.skills()) : new ArrayList<>());
        cp.setUpdatedAt(Instant.now());
        return ResponseEntity.status(HttpStatus.CREATED).body(candidateRepo.save(cp));
    }

    @GetMapping("/job-seeker")
    public ResponseEntity<?> getJobSeekerProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String email = extractEmail(authHeader);
        if (email == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return candidateRepo.findByEmailIgnoreCase(email)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/job-seeker")
    public ResponseEntity<?> updateJobSeekerProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, Object> body
    ) {
        String email = extractEmail(authHeader);
        if (email == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        CandidateProfile cp = candidateRepo.findByEmailIgnoreCase(email).orElseGet(CandidateProfile::new);
        cp.setEmail(email);
        if (body.get("headline") instanceof String h) cp.setHeadline(h);
        if (body.get("location") instanceof String l) cp.setLocation(l);
        if (body.get("skills") instanceof List<?> list) {
            cp.setSkills(list.stream().map(Object::toString).toList());
        }
        cp.setUpdatedAt(Instant.now());
        return ResponseEntity.ok(candidateRepo.save(cp));
    }

    @GetMapping("/recruiter")
    public ResponseEntity<?> getRecruiterProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String email = extractEmail(authHeader);
        if (email == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return recruiterRepo.findByEmailIgnoreCase(email)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private String extractEmail(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(authHeader.substring(7))
                    .getPayload();
            return claims.getSubject();
        } catch (Exception ex) {
            return null;
        }
    }
}
