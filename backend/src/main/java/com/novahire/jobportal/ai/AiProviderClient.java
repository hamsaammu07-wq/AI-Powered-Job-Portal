package com.novahire.jobportal.ai;

import com.novahire.jobportal.dto.AiJobRecommendationItem;
import com.novahire.jobportal.dto.AiSkillRecommendationItem;
import com.novahire.jobportal.entity.Job;

import java.util.List;

public interface AiProviderClient {

    ResumeInsightResult analyzeResume(String resumeText, String targetRole);

    List<AiJobRecommendationItem> recommendJobs(List<String> candidateSkills, List<Job> activeJobs);

    SkillGapResult analyzeSkillGap(String targetRole, List<String> requiredSkills, List<String> candidateSkills);

    record ResumeInsightResult(
        int overallScore,
        List<String> identifiedSkills,
        List<String> education,
        List<String> experience,
        List<String> projects,
        List<String> certifications,
        List<String> strengths,
        List<String> missingSkills,
        List<String> improvementSuggestions
    ) {}

    record SkillGapResult(
        int readinessScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<AiSkillRecommendationItem> skillsToLearn
    ) {}
}
