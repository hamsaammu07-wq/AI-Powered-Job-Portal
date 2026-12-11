package com.novahire.jobportal.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "resumes")
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "candidate_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_resumes_candidate")
    )
    private User candidate;

    @Column(nullable = false, length = 260)
    private String fileName;

    @Column(length = 120)
    private String contentType;

    private Long fileSizeBytes;

    @Column(length = 8000)
    private String extractedText;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "resume_parsed_skills",
        joinColumns = @JoinColumn(
            name = "resume_id",
            foreignKey = @ForeignKey(name = "fk_resume_skills_resume")
        )
    )
    @Column(name = "skill", length = 80)
    private List<String> parsedSkills = new ArrayList<>();

    private Integer aiScore;

    @Column(nullable = false, updatable = false)
    private Instant uploadedAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getCandidate() { return candidate; }
    public void setCandidate(User candidate) { this.candidate = candidate; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }

    public List<String> getParsedSkills() { return parsedSkills; }
    public void setParsedSkills(List<String> parsedSkills) { this.parsedSkills = parsedSkills; }

    public Integer getAiScore() { return aiScore; }
    public void setAiScore(Integer aiScore) { this.aiScore = aiScore; }

    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
}
