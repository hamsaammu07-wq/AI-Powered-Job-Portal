package com.novahire.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novahire.events.KafkaTopics;
import com.novahire.events.ResumeUploadedEvent;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "resumes")
class ResumeEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String candidateEmail;

    @Column(nullable = false)
    private String fileName;

    @Column(length = 8000)
    private String extractedText;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "resume_skills", joinColumns = @JoinColumn(name = "resume_id"))
    @Column(name = "skill")
    private List<String> parsedSkills = new ArrayList<>();

    private Integer aiScore;
    private Instant uploadedAt = Instant.now();

    public Long getId() { return id; }
    public String getCandidateEmail() { return candidateEmail; }
    public void setCandidateEmail(String candidateEmail) { this.candidateEmail = candidateEmail; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public List<String> getParsedSkills() { return parsedSkills; }
    public void setParsedSkills(List<String> parsedSkills) { this.parsedSkills = parsedSkills; }
    public Integer getAiScore() { return aiScore; }
    public void setAiScore(Integer aiScore) { this.aiScore = aiScore; }
}

interface ResumeRepo extends JpaRepository<ResumeEntity, Long> {
    List<ResumeEntity> findByCandidateEmailIgnoreCaseOrderByUploadedAtDesc(String email);
}

@Service
class JobsDirectoryClient {
    private final RestClient restClient;

    JobsDirectoryClient(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    public List<Map<String, Object>> fetchActiveJobs() {
        return restClient.get()
                .uri("http://JOB-SERVICE/api/jobs")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }
}

@RestController
@RequestMapping("/api/ai")
class AiRestController {

    private final ResumeRepo resumeRepo;
    private final JobsDirectoryClient jobsClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final SecretKey signingKey;
    private final String apiKey;
    private final String provider;
    private final String model;
    private final boolean defaultDemoMode;

    AiRestController(
            ResumeRepo resumeRepo,
            JobsDirectoryClient jobsClient,
            KafkaTemplate<String, Object> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${app.jwt.secret}") String base64Secret,
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.provider:gemini}") String provider,
            @Value("${app.ai.model:gemini-2.0-flash}") String model,
            @Value("${app.ai.demo-mode:false}") boolean defaultDemoMode
    ) {
        this.resumeRepo = resumeRepo;
        this.jobsClient = jobsClient;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
        this.apiKey = apiKey;
        this.provider = provider;
        this.model = model;
        this.defaultDemoMode = defaultDemoMode;
    }

    @PostMapping(value = "/resume/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> analyzePdf(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean demo
    ) throws Exception {
        Claims claims = parseClaims(authHeader);
        if (claims == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        String text;
        try (PDDocument doc = Loader.loadPDF(file.getBytes())) {
            text = new PDFTextStripper().getText(doc).trim();
        }
        if (text.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "No readable text in PDF"));
        }

        boolean useDemo = defaultDemoMode || demo;
        if (!useDemo && (apiKey == null || apiKey.isBlank())) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("message", "AI_API_KEY is not configured. Enable demo=true for labeled demo mode."));
        }

        List<String> skills;
        int score;
        if (useDemo) {
            skills = detectSkillsDeterministic(text);
            score = Math.min(98, 40 + skills.size() * 10);
        } else {
            JsonNode liveJson = callGeminiJson("Extract JSON {overallScore:int, skills:string[]} from: " + text);
            score = liveJson.path("overallScore").asInt(75);
            skills = new ArrayList<>();
            liveJson.path("skills").forEach(n -> skills.add(n.asText()));
        }

        ResumeEntity entity = new ResumeEntity();
        entity.setCandidateEmail(claims.getSubject());
        entity.setFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume.pdf");
        entity.setExtractedText(text.length() > 7500 ? text.substring(0, 7500) : text);
        entity.setParsedSkills(skills);
        entity.setAiScore(score);
        entity = resumeRepo.save(entity);

        // Publish ResumeUploadedEvent to Apache Kafka
        ResumeUploadedEvent event = new ResumeUploadedEvent(
                entity.getId(),
                entity.getCandidateEmail(),
                entity.getFileName(),
                entity.getParsedSkills(),
                entity.getAiScore(),
                Instant.now()
        );
        kafkaTemplate.send(KafkaTopics.RESUME_UPLOADED, String.valueOf(entity.getId()), event);

        return ResponseEntity.ok(Map.of(
                "demoMode", useDemo,
                "provider", useDemo ? "DEMO_DETERMINISTIC" : provider,
                "savedResumeId", entity.getId(),
                "identifiedSkills", skills,
                "overallScore", score
        ));
    }

    @GetMapping("/recommendations")
    public ResponseEntity<?> recommendJobs(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam List<String> skills,
            @RequestParam(defaultValue = "false") boolean demo
    ) {
        if (parseClaims(authHeader) == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        boolean useDemo = defaultDemoMode || demo;
        if (!useDemo && (apiKey == null || apiKey.isBlank())) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("message", "AI_API_KEY is not configured."));
        }

        List<Map<String, Object>> jobs = jobsClient.fetchActiveJobs();
        Set<String> candidateSet = new HashSet<>();
        skills.forEach(s -> candidateSet.add(s.toLowerCase().trim()));

        List<Map<String, Object>> recs = new ArrayList<>();
        for (Map<String, Object> job : jobs) {
            Object rawSkills = job.get("skills");
            List<String> reqSkills = rawSkills instanceof List<?> l
                    ? l.stream().map(Object::toString).toList()
                    : List.of();
            long matched = reqSkills.stream().filter(r -> candidateSet.contains(r.toLowerCase().trim())).count();
            int score = reqSkills.isEmpty() ? 60 : (int) Math.round((matched * 100.0) / reqSkills.size());
            recs.add(Map.of(
                    "jobId", job.get("id"),
                    "title", job.get("title"),
                    "matchScore", score,
                    "matchExplanation", "Matched " + matched + " of " + reqSkills.size() + " required skills."
            ));
        }
        return ResponseEntity.ok(Map.of("demoMode", useDemo, "recommendations", recs));
    }

    private JsonNode callGeminiJson(String prompt) throws Exception {
        RestClient rc = RestClient.create();
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey;
        String res = rc.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                        "generationConfig", Map.of("responseMimeType", "application/json")
                ))
                .retrieve().body(String.class);
        JsonNode root = objectMapper.readTree(res);
        String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
        return objectMapper.readTree(text);
    }

    private List<String> detectSkillsDeterministic(String text) {
        String lower = text.toLowerCase();
        List<String> known = List.of("Java 21", "Spring Boot", "Spring Cloud", "Apache Kafka", "React.js", "PostgreSQL", "Docker");
        return known.stream().filter(k -> lower.contains(k.toLowerCase())).toList();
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
