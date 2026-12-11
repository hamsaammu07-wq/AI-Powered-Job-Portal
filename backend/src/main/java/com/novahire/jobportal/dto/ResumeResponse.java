package com.novahire.jobportal.dto;

import java.time.Instant;
import java.util.List;

public record ResumeResponse(
    Long id,
    Long candidateId,
    String candidateName,
    String fileName,
    String contentType,
    Long fileSizeBytes,
    String extractedText,
    List<String> parsedSkills,
    Integer aiScore,
    Instant uploadedAt
) {}
