package com.novahire.jobportal.dto;

import java.util.List;

public record AiResumeAnalysisResponse(
    boolean demoMode,
    String analysisMode,
    String provider,
    String notice,
    boolean ocrRequired,
    String ocrMessage,
    Long savedResumeId,
    String fileName,
    String extractedTextPreview,
    int overallScore,
    List<String> identifiedSkills,
    List<String> education,
    List<String> experience,
    List<String> projects,
    List<String> certifications,
    List<String> strengths,
    List<String> missingSkills,
    List<String> improvementSuggestions,
    List<AiJobRecommendationItem> recommendedJobs,
    String matchDisclaimer
) {}
