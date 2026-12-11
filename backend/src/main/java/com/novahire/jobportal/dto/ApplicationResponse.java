package com.novahire.jobportal.dto;

import com.novahire.jobportal.entity.ApplicationStatus;

import java.time.Instant;

public record ApplicationResponse(
    Long id,
    Long jobId,
    String jobTitle,
    String companyName,
    Long applicantId,
    String applicantName,
    String applicantEmail,
    Long resumeId,
    String resumeFileName,
    String coverLetter,
    String expectedSalary,
    Integer matchScore,
    ApplicationStatus status,
    Instant appliedAt,
    Instant updatedAt
) {}
