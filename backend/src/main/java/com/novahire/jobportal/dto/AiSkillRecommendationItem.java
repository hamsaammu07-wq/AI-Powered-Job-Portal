package com.novahire.jobportal.dto;

import java.util.List;

public record AiSkillRecommendationItem(
    String skill,
    String priority,
    String reason,
    String suggestedProjectOrResource
) {}
