package com.novahire.events;

import java.time.Instant;

public record ApplicationSubmittedEvent(
    Long applicationId,
    Long jobId,
    String jobTitle,
    String companyName,
    String applicantEmail,
    String recruiterEmail,
    Integer matchScore,
    Instant submittedAt
) {}
