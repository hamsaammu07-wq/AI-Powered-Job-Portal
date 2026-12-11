package com.novahire.jobportal.dto;

import java.util.List;

public record AiSkillGapRequest(
    Long jobId,
    String targetRole,
    List<String> requiredSkills,
    List<String> candidateSkills
) {}
