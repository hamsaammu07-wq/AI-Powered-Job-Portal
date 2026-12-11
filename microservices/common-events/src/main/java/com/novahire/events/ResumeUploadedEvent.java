package com.novahire.events;

import java.time.Instant;
import java.util.List;

public record ResumeUploadedEvent(
    Long resumeId,
    String candidateEmail,
    String fileName,
    List<String> parsedSkills,
    Integer aiScore,
    Instant uploadedAt
) {}
