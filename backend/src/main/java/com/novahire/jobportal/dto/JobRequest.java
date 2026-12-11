package com.novahire.jobportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record JobRequest(
    @NotBlank(message = "Job title is required")
    @Size(max = 180, message = "Title must be at most 180 characters")
    String title,

    @NotBlank(message = "Company name is required")
    @Size(max = 140, message = "Company name must be at most 140 characters")
    String companyName,

    String category,

    @NotBlank(message = "Location is required")
    String location,

    @NotBlank(message = "Work mode is required (Remote, Hybrid, On-site)")
    String workMode,

    @NotBlank(message = "Job type is required (Full-time, Part-time, Internship, Contract)")
    String jobType,

    String experienceLevel,
    Integer salaryMin,
    Integer salaryMax,
    String salaryDisplay,

    @NotEmpty(message = "At least one required skill must be provided")
    List<String> skills,

    @NotBlank(message = "Summary is required")
    @Size(max = 500, message = "Summary must be at most 500 characters")
    String summary,

    @NotBlank(message = "Description is required")
    @Size(max = 4000, message = "Description must be at most 4000 characters")
    String description
) {}
