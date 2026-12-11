package com.novahire.jobportal.dto;

import java.util.List;

public record AiJobRecommendationsResponse(
    boolean demoMode,
    String provider,
    String notice,
    String matchDisclaimer,
    List<String> candidateSkills,
    List<AiJobRecommendationItem> recommendations
) {}
