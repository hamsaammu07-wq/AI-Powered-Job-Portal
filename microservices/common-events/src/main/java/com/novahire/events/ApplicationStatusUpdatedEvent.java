package com.novahire.events;

import java.time.Instant;

public record ApplicationStatusUpdatedEvent(
    Long applicationId,
    Long jobId,
    String jobTitle,
    String applicantEmail,
    String previousStatus,
    String newStatus,
    Instant updatedAt
) {}
