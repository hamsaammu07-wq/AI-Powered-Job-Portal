package com.novahire.jobportal.dto;

import java.util.List;

public record AiSkillGapResponse(
    boolean demoMode,
    String provider,
    String notice,
    String targetRole,
    int readinessScore,
    List<String> matchedSkills,
    List<String> missingSkills,
    List<AiSkillRecommendationItem> skillsToLearn
) {}
