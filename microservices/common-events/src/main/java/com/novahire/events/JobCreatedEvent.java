package com.novahire.events;

import java.time.Instant;
import java.util.List;

public record JobCreatedEvent(
    Long jobId,
    String title,
    String companyName,
    String recruiterEmail,
    String location,
    List<String> skills,
    Instant createdAt
) {}
