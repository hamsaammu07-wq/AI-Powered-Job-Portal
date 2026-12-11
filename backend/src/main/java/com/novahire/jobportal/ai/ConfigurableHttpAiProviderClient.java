package com.novahire.jobportal.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novahire.jobportal.dto.AiJobRecommendationItem;
import com.novahire.jobportal.dto.AiSkillRecommendationItem;
import com.novahire.jobportal.entity.Job;
import com.novahire.jobportal.exception.AiServiceUnavailableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Configurable real HTTP client for external AI providers (Gemini or OpenAI-compatible APIs).
 * Reads API key solely from AiProperties (populated via environment variable AI_API_KEY).
 * Validates extracted fields against the source resume text so ungrounded items are not invented.
 */
@Component
public class ConfigurableHttpAiProviderClient implements AiProviderClient {

    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final ResumeSectionParser sectionParser;

    @Autowired
    public ConfigurableHttpAiProviderClient(
            AiProperties aiProperties,
            ObjectMapper objectMapper,
            RestClient.Builder restClientBuilder,
            ResumeSectionParser sectionParser
    ) {
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
        this.restClient = restClientBuilder.build();
        this.sectionParser = sectionParser;
    }

    @Override
    public ResumeInsightResult analyzeResume(String resumeText, String targetRole) {
        String prompt = """
            Analyze ONLY what is explicitly written in the following resume text for the target role "%s".
            Do NOT invent skills, degrees, companies, projects, or certifications that are not present in the resume text.
            Return ONLY valid JSON matching this exact structure:
            {
              "overallScore": <integer 0-100>,
              "identifiedSkills": ["exact skills found in text"],
              "education": ["exact education lines found in text"],
              "experience": ["exact work/internship lines found in text"],
              "projects": ["exact project lines found in text"],
              "certifications": ["exact certification lines found in text"],
              "strengths": ["key strengths based on the resume"],
              "missingSkills": ["important skills for the target role missing from this resume"],
              "improvementSuggestions": ["specific actionable suggestion"]
            }

            Resume Text:
            %s
            """.formatted(
                targetRole != null && !targetRole.isBlank() ? targetRole : "Software Developer",
                resumeText
            );

        JsonNode json = invokeStructuredJsonPrompt(prompt);
        ResumeSectionParser.ParsedResumeSections parsed = sectionParser.parse(resumeText);

        List<String> groundedSkills = sectionParser.filterGroundedItems(
                readStringList(json.path("identifiedSkills")), resumeText, parsed.skills());
        List<String> groundedEdu = sectionParser.filterGroundedItems(
                readStringList(json.path("education")), resumeText, parsed.education());
        List<String> groundedExp = sectionParser.filterGroundedItems(
                readStringList(json.path("experience")), resumeText, parsed.experience());
        List<String> groundedProj = sectionParser.filterGroundedItems(
                readStringList(json.path("projects")), resumeText, parsed.projects());
        List<String> groundedCerts = sectionParser.filterGroundedItems(
                readStringList(json.path("certifications")), resumeText, parsed.certifications());

        return new ResumeInsightResult(
                json.path("overallScore").asInt(0),
                groundedSkills,
                groundedEdu,
                groundedExp,
                groundedProj,
                groundedCerts,
                readStringList(json.path("strengths")),
                readStringList(json.path("missingSkills")),
                readStringList(json.path("improvementSuggestions"))
        );
    }

    @Override
    public List<AiJobRecommendationItem> recommendJobs(List<String> candidateSkills, List<Job> activeJobs) {
        List<Map<String, Object>> jobSummaries = activeJobs.stream()
                .map(j -> Map.<String, Object>of(
                        "jobId", j.getId(),
                        "title", j.getTitle(),
                        "companyName", j.getCompanyName(),
                        "category", j.getCategory(),
                        "location", j.getLocation(),
                        "workMode", j.getWorkMode(),
                        "jobType", j.getJobType(),
                        "salaryDisplay", j.getSalaryDisplay() != null ? j.getSalaryDisplay() : "",
                        "demoData", j.isDemoData(),
                        "requiredSkills", j.getSkills()
                ))
                .toList();

        try {
            String jobsJson = objectMapper.writeValueAsString(jobSummaries);
            String prompt = """
                Compare candidate skills %s against these active jobs: %s.
                Return ONLY valid JSON matching this exact structure:
                {
                  "recommendations": [
                    {
                      "jobId": 1,
                      "title": "...",
                      "companyName": "...",
                      "category": "...",
                      "location": "...",
                      "workMode": "...",
                      "jobType": "...",
                      "salaryDisplay": "...",
                      "demoData": true,
                      "matchScore": 88,
                      "matchedSkills": ["..."],
                      "missingSkills": ["..."],
                      "matchExplanation": "Clear explanation of why this job matches based on skill overlap."
                    }
                  ]
                }
                """.formatted(candidateSkills, jobsJson);

            JsonNode json = invokeStructuredJsonPrompt(prompt);
            JsonNode recsNode = json.path("recommendations");
            if (!recsNode.isArray()) {
                throw new AiServiceUnavailableException("AI provider returned unexpected recommendations format.");
            }
            return objectMapper.convertValue(recsNode, new TypeReference<>() {});
        } catch (AiServiceUnavailableException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiServiceUnavailableException("Failed to process AI job recommendations: " + ex.getMessage());
        }
    }

    @Override
    public SkillGapResult analyzeSkillGap(
            String targetRole,
            List<String> requiredSkills,
            List<String> candidateSkills
    ) {
        String prompt = """
            Perform a skill gap analysis for target role "%s".
            Required skills: %s
            Candidate skills: %s
            Return ONLY valid JSON matching this exact structure:
            {
              "readinessScore": 70,
              "matchedSkills": ["..."],
              "missingSkills": ["..."],
              "skillsToLearn": [
                {
                  "skill": "...",
                  "priority": "High",
                  "reason": "...",
                  "suggestedProjectOrResource": "..."
                }
              ]
            }
            """.formatted(targetRole, requiredSkills, candidateSkills);

        JsonNode json = invokeStructuredJsonPrompt(prompt);
        List<AiSkillRecommendationItem> learnList = new ArrayList<>();
        JsonNode learnNode = json.path("skillsToLearn");
        if (learnNode.isArray()) {
            for (JsonNode item : learnNode) {
                learnList.add(new AiSkillRecommendationItem(
                        item.path("skill").asText(),
                        item.path("priority").asText("Medium"),
                        item.path("reason").asText(),
                        item.path("suggestedProjectOrResource").asText()
                ));
            }
        }

        return new SkillGapResult(
                json.path("readinessScore").asInt(0),
                readStringList(json.path("matchedSkills")),
                readStringList(json.path("missingSkills")),
                learnList
        );
    }

    private JsonNode invokeStructuredJsonPrompt(String prompt) {
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiServiceUnavailableException(
                    "AI provider is not configured (AI_API_KEY is missing). Set AI_API_KEY or explicitly enable Basic/Demo Mode."
            );
        }

        String provider = aiProperties.getProvider() != null
                ? aiProperties.getProvider().trim().toLowerCase()
                : "gemini";

        try {
            String rawModelText;
            if ("openai".equals(provider)) {
                rawModelText = callOpenAi(prompt, apiKey);
            } else if ("gemini".equals(provider)) {
                rawModelText = callGemini(prompt, apiKey);
            } else {
                throw new AiServiceUnavailableException("Unsupported AI provider: " + provider);
            }

            String cleanJson = stripMarkdownCodeFence(rawModelText);
            return objectMapper.readTree(cleanJson);
        } catch (AiServiceUnavailableException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new AiServiceUnavailableException("AI API request failed: " + ex.getMessage());
        } catch (Exception ex) {
            throw new AiServiceUnavailableException("AI API returned invalid JSON response: " + ex.getMessage());
        }
    }

    private String callGemini(String prompt, String apiKey) throws Exception {
        String baseUrl = (aiProperties.getBaseUrl() != null && !aiProperties.getBaseUrl().isBlank())
                ? aiProperties.getBaseUrl().replaceAll("/+$", "")
                : "https://generativelanguage.googleapis.com";
        String model = (aiProperties.getModel() != null && !aiProperties.getModel().isBlank())
                ? aiProperties.getModel()
                : "gemini-2.0-flash";

        String url = baseUrl + "/v1beta/models/" + model + ":generateContent?key=" + apiKey;

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("responseMimeType", "application/json")
        );

        String responseStr = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        JsonNode root = objectMapper.readTree(responseStr);
        String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
        if (text == null || text.isBlank()) {
            throw new AiServiceUnavailableException("Gemini API returned an empty completion.");
        }
        return text;
    }

    private String callOpenAi(String prompt, String apiKey) throws Exception {
        String baseUrl = (aiProperties.getBaseUrl() != null && !aiProperties.getBaseUrl().isBlank())
                ? aiProperties.getBaseUrl().replaceAll("/+$", "")
                : "https://api.openai.com";
        String model = (aiProperties.getModel() != null && !aiProperties.getModel().isBlank())
                ? aiProperties.getModel()
                : "gpt-4o-mini";

        String url = baseUrl + "/v1/chat/completions";

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are a factual resume analyzer. Never invent details not present in the resume text. Reply strictly with valid JSON."),
                        Map.of("role", "user", "content", prompt)
                ),
                "response_format", Map.of("type", "json_object")
        );

        String responseStr = restClient.post()
                .uri(url)
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        JsonNode root = objectMapper.readTree(responseStr);
        String text = root.path("choices").path(0).path("message").path("content").asText();
        if (text == null || text.isBlank()) {
            throw new AiServiceUnavailableException("OpenAI API returned an empty completion.");
        }
        return text;
    }

    private String stripMarkdownCodeFence(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```[a-zA-Z]*\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed.trim();
    }

    private List<String> readStringList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            node.forEach(item -> list.add(item.asText()));
        }
        return list;
    }
}
