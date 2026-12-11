package com.novahire.jobportal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.List;

public record JobSeekerProfileRequest(
    @Size(max = 160, message = "Headline must be at most 160 characters")
    String headline,

    @Size(max = 120, message = "Location must be at most 120 characters")
    String location,

    @Min(value = 0, message = "Experience years cannot be negative")
    @Max(value = 50, message = "Experience years seems too high")
    Integer experienceYears,

    List<String> skills,

    @Size(max = 1500, message = "Resume summary must be at most 1500 characters")
    String resumeSummary,

    @Size(max = 300, message = "Portfolio URL must be at most 300 characters")
    String portfolioUrl
) {}
