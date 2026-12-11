package com.novahire.jobportal.dto;

import com.novahire.jobportal.entity.JobStatus;

import java.time.Instant;
import java.util.List;

public record JobResponse(
    Long id,
    Long recruiterId,
    String recruiterName,
    String title,
    String companyName,
    String companyShortCode,
    String category,
    String location,
    String workMode,
    String jobType,
    String experienceLevel,
    Integer salaryMin,
    Integer salaryMax,
    String salaryDisplay,
    List<String> skills,
    String summary,
    String description,
    JobStatus status,
    String approvalStatus,
    boolean demoData,
    Instant postedAt
) {}
