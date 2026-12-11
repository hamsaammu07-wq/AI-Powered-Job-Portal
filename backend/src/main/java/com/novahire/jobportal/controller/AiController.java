package com.novahire.jobportal.controller;

import com.novahire.jobportal.ai.AiCareerService;
import com.novahire.jobportal.dto.AiJobRecommendationsResponse;
import com.novahire.jobportal.dto.AiResumeAnalysisResponse;
import com.novahire.jobportal.dto.AiSkillGapRequest;
import com.novahire.jobportal.dto.AiSkillGapResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiCareerService aiCareerService;

    public AiController(AiCareerService aiCareerService) {
        this.aiCareerService = aiCareerService;
    }

    // 1a. Upload PDF resume -> extract text with PDFBox -> analyze skills, education, experience & suggestions
    @PostMapping(value = "/resume/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('JOB_SEEKER', 'ADMIN')")
    public ResponseEntity<AiResumeAnalysisResponse> analyzePdfResume(
            Authentication auth,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false, defaultValue = "Java Full Stack Developer") String targetRole,
            @RequestParam(required = false, defaultValue = "false") boolean demo
    ) {
        return ResponseEntity.ok(
                aiCareerService.analyzePdfResume(auth.getName(), file, targetRole, demo)
        );
    }

    // 1b. Analyze pasted resume text
    @PostMapping("/resume/analyze-text")
    @PreAuthorize("hasAnyRole('JOB_SEEKER', 'ADMIN')")
    public ResponseEntity<AiResumeAnalysisResponse> analyzeResumeText(
            Authentication auth,
            @RequestBody Map<String, String> payload,
            @RequestParam(required = false, defaultValue = "false") boolean demo
    ) {
        return ResponseEntity.ok(
                aiCareerService.analyzeResumeText(
                        auth.getName(),
                        payload.get("fileName"),
                        payload.get("resumeText"),
                        payload.get("targetRole"),
                        demo
                )
        );
    }

    // 2. AI Job Recommendations comparing candidate skills with active jobs
    @GetMapping("/recommendations")
    @PreAuthorize("hasAnyRole('JOB_SEEKER', 'ADMIN')")
    public ResponseEntity<AiJobRecommendationsResponse> getJobRecommendations(
            Authentication auth,
            @RequestParam(required = false) List<String> skills,
            @RequestParam(required = false, defaultValue = "false") boolean demo
    ) {
        return ResponseEntity.ok(
                aiCareerService.recommendJobs(auth.getName(), skills, demo)
        );
    }

    // 3. Skill Gap Analyzer identifying missing skills & learning recommendations
    @PostMapping("/skill-gap")
    @PreAuthorize("hasAnyRole('JOB_SEEKER', 'ADMIN')")
    public ResponseEntity<AiSkillGapResponse> analyzeSkillGap(
            Authentication auth,
            @RequestBody AiSkillGapRequest request,
            @RequestParam(required = false, defaultValue = "false") boolean demo
    ) {
        return ResponseEntity.ok(
                aiCareerService.analyzeSkillGap(auth.getName(), request, demo)
        );
    }
}
