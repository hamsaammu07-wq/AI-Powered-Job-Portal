package com.novahire.jobportal.dto;

import java.util.List;

public record AiJobRecommendationItem(
    Long jobId,
    String title,
    String companyName,
    String category,
    String location,
    String workMode,
    String jobType,
    String salaryDisplay,
    boolean demoData,
    int matchScore,
    List<String> matchedSkills,
    List<String> missingSkills,
    String matchExplanation
) {}
