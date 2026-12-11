package com.novahire.jobportal.dto;

import java.time.Instant;
import java.util.List;

public record JobSeekerProfileResponse(
    Long profileId,
    Long userId,
    String fullName,
    String email,
    String headline,
    String location,
    Integer experienceYears,
    List<String> skills,
    String resumeSummary,
    String portfolioUrl,
    Instant updatedAt
) {}
