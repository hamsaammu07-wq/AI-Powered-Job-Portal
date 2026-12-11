package com.novahire.jobportal.ai;

import com.novahire.jobportal.dto.AiJobRecommendationItem;
import com.novahire.jobportal.dto.AiSkillRecommendationItem;
import com.novahire.jobportal.entity.Job;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Clearly labeled basic extraction & deterministic demo engine used ONLY when
 * AI_DEMO_MODE=true or ?demo=true is explicitly requested.
 * Extracts only verified sections from resume text and computes skill-overlap matching.
 */
@Component
public class DeterministicDemoAiEngine {

    public static final String DEMO_NOTICE =
            "BASIC EXTRACTION & DEMO MODE: Skills, education, experience, projects, and certifications are extracted directly from your resume text; job match scores reflect keyword overlap (live external AI API was not called).";

    private static final Map<String, List<String>> ROLE_EXPECTED_SKILLS = Map.ofEntries(
            Map.entry("Java Developer", List.of("Java", "Spring Boot", "SQL", "REST APIs", "Git")),
            Map.entry("Python Developer", List.of("Python", "SQL", "REST APIs", "Docker", "Git")),
            Map.entry("Full Stack Developer", List.of("Java", "HTML", "CSS", "JavaScript", "React", "SQL", "Spring Boot")),
            Map.entry("Frontend Developer", List.of("HTML", "CSS", "JavaScript", "React", "TypeScript", "Git")),
            Map.entry("Backend Developer", List.of("Java", "Spring Boot", "SQL", "PostgreSQL", "REST APIs", "Docker")),
            Map.entry("Software Engineer", List.of("Java", "Python", "SQL", "Git", "REST APIs")),
            Map.entry("Data Analyst", List.of("SQL", "Excel", "Power BI", "Python", "Tableau")),
            Map.entry("Data Scientist", List.of("Python", "Machine Learning", "Pandas", "SQL")),
            Map.entry("QA Engineer", List.of("Java", "Selenium", "Postman", "SQL", "CI/CD")),
            Map.entry("Software Tester", List.of("Manual Testing", "Postman", "SQL", "JIRA")),
            Map.entry("UI/UX Designer", List.of("Figma", "HTML", "CSS")),
            Map.entry("Cloud Engineer", List.of("AWS", "Docker", "Kubernetes", "Linux")),
            Map.entry("DevOps Engineer", List.of("Docker", "Kubernetes", "CI/CD", "Linux", "Git"))
    );

    private static final Map<String, List<String>> EQUIVALENT_TERMS = Map.ofEntries(
            Map.entry("sql", List.of("sql", "postgresql", "mysql", "oracle sql", "pl/sql")),
            Map.entry("postgresql", List.of("postgresql", "postgres", "sql")),
            Map.entry("java", List.of("java", "java 21", "java 17", "java 11")),
            Map.entry("react", List.of("react", "react.js", "reactjs")),
            Map.entry("html", List.of("html", "html5")),
            Map.entry("css", List.of("css", "css3")),
            Map.entry("javascript", List.of("javascript", "js", "es6")),
            Map.entry("kafka", List.of("kafka", "apache kafka")),
            Map.entry("ci/cd", List.of("ci/cd", "jenkins", "github actions"))
    );

    private final ResumeSectionParser sectionParser;

    public DeterministicDemoAiEngine(ResumeSectionParser sectionParser) {
        this.sectionParser = sectionParser;
    }

    public AiProviderClient.ResumeInsightResult analyzeResume(String resumeText, String targetRole) {
        ResumeSectionParser.ParsedResumeSections parsed = sectionParser.parse(resumeText);
        List<String> skills = parsed.skills();
        List<String> education = parsed.education();
        List<String> experience = parsed.experience();
        List<String> projects = parsed.projects();
        List<String> certifications = parsed.certifications();

        String resolvedRole = (targetRole != null && !targetRole.isBlank()) ? targetRole.trim() : "Java Developer";
        List<String> expectedForRole = ROLE_EXPECTED_SKILLS.entrySet().stream()
                .filter(e -> resolvedRole.toLowerCase().contains(e.getKey().toLowerCase())
                        || e.getKey().toLowerCase().contains(resolvedRole.toLowerCase()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(List.of("Java", "SQL", "HTML", "CSS", "JavaScript", "Git"));

        Set<String> normSkills = normalizeSet(skills);
        List<String> missingSkills = expectedForRole.stream()
                .filter(req -> !skillMatches(normSkills, req))
                .toList();

        List<String> strengths = new ArrayList<>();
        if (!skills.isEmpty()) {
            strengths.add("Verified technical skills in resume: " + String.join(", ", skills.stream().limit(6).toList()));
        }
        if (!projects.isEmpty()) {
            strengths.add("Includes hands-on project evidence (" + projects.size() + " item(s) found).");
        }
        if (!experience.isEmpty()) {
            strengths.add("Work/internship experience section is present.");
        }
        if (!certifications.isEmpty()) {
            strengths.add("Includes verified certification(s): " + certifications.get(0));
        }
        if (Pattern.compile("\\d+%|\\d+\\+").matcher(resumeText).find()) {
            strengths.add("Uses quantified outcomes/metrics in bullet points.");
        }
        if (strengths.isEmpty()) {
            strengths.add("Resume text parsed successfully; expand technical skills and project details to highlight strengths.");
        }

        List<String> suggestions = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            suggestions.add("For " + resolvedRole + ", consider gaining and documenting: " + String.join(", ", missingSkills) + ".");
        }
        if (projects.isEmpty()) {
            suggestions.add("Add a Projects section describing 2+ real applications with tech stack and outcomes.");
        }
        if (education.isEmpty()) {
            suggestions.add("Include an explicit Education section with your degree, institution, and graduation year.");
        }
        if (certifications.isEmpty()) {
            suggestions.add("Consider adding relevant verified certifications if you hold any.");
        }
        if (!Pattern.compile("\\d+%|\\d+\\+").matcher(resumeText).find()) {
            suggestions.add("Quantify impact in bullet points (e.g., 'reduced query time by 25%').");
        }
        if (!resumeText.toLowerCase().contains("github") && !resumeText.toLowerCase().contains("linkedin")) {
            suggestions.add("Include links to your GitHub portfolio or LinkedIn profile.");
        }

        int score = 15
                + Math.min(40, skills.size() * 6)
                + (!education.isEmpty() ? 15 : 0)
                + (!experience.isEmpty() ? 15 : 0)
                + (!projects.isEmpty() ? 10 : 0)
                + (!certifications.isEmpty() ? 5 : 0);
        score = Math.min(98, Math.max(20, score));

        return new AiProviderClient.ResumeInsightResult(
                score,
                skills,
                education,
                experience,
                projects,
                certifications,
                strengths,
                missingSkills,
                suggestions
        );
    }

    public List<AiJobRecommendationItem> recommendJobs(List<String> candidateSkills, List<Job> activeJobs) {
        Set<String> normCandidate = normalizeSet(candidateSkills);

        return activeJobs.stream()
                .map(job -> {
                    List<String> required = job.getSkills() != null ? job.getSkills() : List.of();
                    List<String> matched = new ArrayList<>();
                    List<String> missing = new ArrayList<>();

                    for (String req : required) {
                        if (skillMatches(normCandidate, req)) {
                            matched.add(req);
                        } else {
                            missing.add(req);
                        }
                    }

                    int score = required.isEmpty()
                            ? 50
                            : Math.round((matched.size() * 100f) / required.size());

                    String explanation = matched.isEmpty()
                            ? "0 of " + required.size() + " listed skills matched; learning " + String.join(", ", missing) + " would improve alignment."
                            : "Matches " + matched.size() + " of " + required.size() + " required skills (" +
                              String.join(", ", matched) + ")." +
                              (missing.isEmpty() ? " Covers all listed requirements." : " Missing: " + String.join(", ", missing) + ".");

                    return new AiJobRecommendationItem(
                            job.getId(),
                            job.getTitle(),
                            job.getCompanyName(),
                            job.getCategory(),
                            job.getLocation(),
                            job.getWorkMode(),
                            job.getJobType(),
                            job.getSalaryDisplay(),
                            job.isDemoData(),
                            score,
                            matched,
                            missing,
                            explanation
                    );
                })
                .sorted(Comparator.comparingInt(AiJobRecommendationItem::matchScore).reversed())
                .toList();
    }

    public AiProviderClient.SkillGapResult analyzeSkillGap(
            String targetRole,
            List<String> requiredSkills,
            List<String> candidateSkills
    ) {
        Set<String> normCandidate = normalizeSet(candidateSkills);
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        for (String req : requiredSkills) {
            if (skillMatches(normCandidate, req)) {
                matched.add(req);
            } else {
                missing.add(req);
            }
        }

        int readiness = requiredSkills.isEmpty()
                ? 100
                : Math.round((matched.size() * 100f) / requiredSkills.size());

        List<AiSkillRecommendationItem> toLearn = missing.stream()
                .map(skill -> new AiSkillRecommendationItem(
                        skill,
                        isCorePriority(skill) ? "High" : "Medium",
                        "Required for " + targetRole + " but not yet present in your skills.",
                        "Build a practical feature or mini-project using " + skill + "."
                ))
                .toList();

        return new AiProviderClient.SkillGapResult(readiness, matched, missing, toLearn);
    }

    private boolean isCorePriority(String skill) {
        String s = skill.toLowerCase();
        return s.contains("java") || s.contains("python") || s.contains("sql")
                || s.contains("spring") || s.contains("react");
    }

    private Set<String> normalizeSet(List<String> skills) {
        Set<String> set = new HashSet<>();
        if (skills != null) {
            for (String s : skills) {
                if (s != null && !s.isBlank()) set.add(s.toLowerCase().trim());
            }
        }
        return set;
    }

    private boolean skillMatches(Set<String> candidateSkills, String requiredSkill) {
        String req = requiredSkill.toLowerCase().trim();
        List<String> aliases = EQUIVALENT_TERMS.getOrDefault(req, List.of(req));
        return candidateSkills.stream().anyMatch(c ->
                c.equals(req) || aliases.stream().anyMatch(a -> c.equals(a) || c.contains(a) || a.contains(c))
        );
    }
}
