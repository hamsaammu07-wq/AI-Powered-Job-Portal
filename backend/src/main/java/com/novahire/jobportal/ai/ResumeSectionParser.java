package com.novahire.jobportal.ai;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Deterministic section parser & anti-hallucination grounding validator.
 * Extracts only information genuinely present in the resume text and validates
 * AI provider outputs against that same source text.
 */
@Component
public class ResumeSectionParser {

    private static final Map<String, List<String>> SKILL_CATALOG = Map.ofEntries(
            Map.entry("Java", List.of("java 21", "java 17", "java 11", "java 8", "java")),
            Map.entry("Python", List.of("python")),
            Map.entry("SQL", List.of("sql", "mysql", "postgresql", "postgres", "oracle sql", "pl/sql")),
            Map.entry("PostgreSQL", List.of("postgresql", "postgres")),
            Map.entry("HTML", List.of("html5", "html")),
            Map.entry("CSS", List.of("css3", "css", "tailwind", "bootstrap")),
            Map.entry("JavaScript", List.of("javascript", "es6", "js")),
            Map.entry("TypeScript", List.of("typescript")),
            Map.entry("React", List.of("react.js", "reactjs", "react")),
            Map.entry("Angular", List.of("angular")),
            Map.entry("Node.js", List.of("node.js", "nodejs")),
            Map.entry("Spring Boot", List.of("spring boot", "springboot")),
            Map.entry("Spring Security", List.of("spring security", "jwt", "oauth2")),
            Map.entry("Spring Data JPA", List.of("spring data jpa", "jpa", "hibernate")),
            Map.entry("Spring Cloud", List.of("spring cloud", "eureka", "api gateway")),
            Map.entry("REST APIs", List.of("rest api", "rest apis", "restful")),
            Map.entry("Kafka", List.of("apache kafka", "kafka")),
            Map.entry("Docker", List.of("docker", "dockerfile")),
            Map.entry("Kubernetes", List.of("kubernetes", "k8s")),
            Map.entry("AWS", List.of("aws", "amazon web services", "ec2", "s3")),
            Map.entry("Azure", List.of("azure", "microsoft azure")),
            Map.entry("Git", List.of("git", "github", "gitlab")),
            Map.entry("CI/CD", List.of("ci/cd", "jenkins", "github actions")),
            Map.entry("Linux", List.of("linux", "ubuntu", "bash")),
            Map.entry("Manual Testing", List.of("manual testing", "test cases", "bug tracking")),
            Map.entry("Selenium", List.of("selenium")),
            Map.entry("Postman", List.of("postman")),
            Map.entry("JIRA", List.of("jira")),
            Map.entry("Figma", List.of("figma")),
            Map.entry("Excel", List.of("excel", "microsoft excel")),
            Map.entry("Power BI", List.of("power bi", "powerbi")),
            Map.entry("Tableau", List.of("tableau")),
            Map.entry("Machine Learning", List.of("machine learning", "scikit-learn", "tensorflow", "pytorch")),
            Map.entry("Pandas", List.of("pandas", "numpy")),
            Map.entry("Kotlin", List.of("kotlin")),
            Map.entry("Android", List.of("android", "jetpack compose")),
            Map.entry("SEO", List.of("seo", "google analytics", "sem")),
            Map.entry("Cybersecurity", List.of("cybersecurity", "owasp", "siem", "network security")),
            Map.entry("Recruitment", List.of("recruitment", "talent acquisition", "hris"))
    );

    public record ParsedResumeSections(
            List<String> skills,
            List<String> education,
            List<String> experience,
            List<String> projects,
            List<String> certifications
    ) {}

    public ParsedResumeSections parse(String resumeText) {
        if (resumeText == null || resumeText.isBlank()) {
            return new ParsedResumeSections(List.of(), List.of(), List.of(), List.of(), List.of());
        }

        List<String> skills = extractSkills(resumeText);
        Map<String, List<String>> sectionMap = splitIntoSections(resumeText);

        List<String> education = cleanLines(sectionMap.getOrDefault("EDUCATION", List.of()));
        if (education.isEmpty()) {
            education = matchLines(resumeText, "(?i).*\\b(b\\.tech|b\\.e\\.|b\\.sc|bca|m\\.tech|mca|mba|bachelor|master|university|college|diploma)\\b.*");
        }

        List<String> experience = cleanLines(sectionMap.getOrDefault("EXPERIENCE", List.of()));
        if (experience.isEmpty()) {
            experience = matchLines(resumeText, "(?i).*\\b(experience|intern|software developer|software engineer|analyst|present|\\d{4}\\s*[-–]\\s*(present|\\d{4}))\\b.*");
        }

        List<String> projects = cleanLines(sectionMap.getOrDefault("PROJECTS", List.of()));
        if (projects.isEmpty()) {
            projects = matchLines(resumeText, "(?i).*\\b(project|built a|developed a|portal|e-commerce|dashboard)\\b.*");
        }

        List<String> certifications = cleanLines(sectionMap.getOrDefault("CERTIFICATIONS", List.of()));
        if (certifications.isEmpty()) {
            certifications = matchLines(resumeText, "(?i).*\\b(certified|certification|certificate|coursera|udemy|aws certified|oracle certified|nptel)\\b.*");
        }

        return new ParsedResumeSections(skills, education, experience, projects, certifications);
    }

    public List<String> extractSkills(String resumeText) {
        String lower = resumeText.toLowerCase();
        return SKILL_CATALOG.entrySet().stream()
                .filter(entry -> entry.getValue().stream().anyMatch(alias -> containsTerm(lower, alias)))
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
    }

    /**
     * Ensures AI-returned items actually appear in or are grounded by the extracted resume text.
     */
    public List<String> filterGroundedItems(List<String> aiItems, String resumeText, List<String> fallback) {
        if (aiItems == null || aiItems.isEmpty() || resumeText == null || resumeText.isBlank()) {
            return fallback;
        }
        String lowerText = resumeText.toLowerCase();
        List<String> verified = new ArrayList<>();
        for (String item : aiItems) {
            if (item == null || item.isBlank()) continue;
            if (isGroundedInText(item, lowerText)) {
                verified.add(item.trim());
            }
        }
        return verified.isEmpty() ? fallback : verified.stream().distinct().toList();
    }

    private boolean isGroundedInText(String item, String lowerResumeText) {
        String clean = item.toLowerCase().trim();
        if (lowerResumeText.contains(clean)) return true;

        // Check if meaningful words (>= 3 chars) from the item appear in the resume text
        String[] tokens = clean.split("[^a-z0-9+#.]+");
        int significant = 0;
        int matched = 0;
        for (String token : tokens) {
            if (token.length() < 2) continue;
            significant++;
            if (lowerResumeText.contains(token)) matched++;
        }
        return significant > 0 && (matched * 1.0 / significant) >= 0.5;
    }

    private Map<String, List<String>> splitIntoSections(String text) {
        Map<String, List<String>> sections = new LinkedHashMap<>();
        String current = "GENERAL";

        for (String rawLine : text.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty()) continue;

            String detectedHeader = detectSectionHeader(line);
            if (detectedHeader != null) {
                current = detectedHeader;
                sections.putIfAbsent(current, new ArrayList<>());
                continue;
            }
            sections.computeIfAbsent(current, k -> new ArrayList<>()).add(line);
        }
        return sections;
    }

    private String detectSectionHeader(String line) {
        String normalized = line.replaceAll("[:\\-–_|]+$", "").trim().toUpperCase();
        if (normalized.length() > 40) return null;

        if (normalized.matches("^(TECHNICAL )?SKILLS|CORE COMPETENCIES|TECH STACK$")) return "SKILLS";
        if (normalized.matches("^EDUCATION|ACADEMIC( QUALIFICATIONS| BACKGROUND)?$")) return "EDUCATION";
        if (normalized.matches("^(WORK |PROFESSIONAL )?EXPERIENCE|EMPLOYMENT( HISTORY)?|INTERNSHIPS?$")) return "EXPERIENCE";
        if (normalized.matches("^(KEY |ACADEMIC |PERSONAL )?PROJECTS$")) return "PROJECTS";
        if (normalized.matches("^CERTIFICATIONS?( & COURSES)?|LICENSES?( & CERTIFICATIONS)?$")) return "CERTIFICATIONS";
        if (normalized.matches("^(PROFESSIONAL )?SUMMARY|OBJECTIVE|PROFILE$")) return "SUMMARY";
        return null;
    }

    private List<String> cleanLines(List<String> lines) {
        return lines.stream()
                .map(l -> l.replaceFirst("^[-•*]\\s*", "").trim())
                .filter(l -> l.length() >= 4)
                .limit(6)
                .toList();
    }

    private List<String> matchLines(String text, String regex) {
        Pattern p = Pattern.compile(regex);
        List<String> out = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.replaceFirst("^[-•*]\\s*", "").trim();
            if (line.length() >= 8 && line.length() <= 180 && p.matcher(line).matches()) {
                out.add(line);
                if (out.size() >= 5) break;
            }
        }
        return out;
    }

    private boolean containsTerm(String lowerText, String alias) {
        Pattern p = Pattern.compile("(^|[^a-z0-9+#])" + Pattern.quote(alias) + "([^a-z0-9+#]|$)");
        return p.matcher(lowerText).find();
    }
}
