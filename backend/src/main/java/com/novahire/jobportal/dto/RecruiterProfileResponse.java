package com.novahire.jobportal.dto;

import java.time.Instant;

public record RecruiterProfileResponse(
    Long profileId,
    Long userId,
    String fullName,
    String email,
    String companyName,
    String companyWebsite,
    String designation,
    String location,
    String aboutCompany,
    boolean verified,
    Instant updatedAt
) {}
