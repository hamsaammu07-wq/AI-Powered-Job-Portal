package com.novahire.jobportal.ai;

import com.novahire.jobportal.dto.*;
import com.novahire.jobportal.entity.Job;
import com.novahire.jobportal.entity.JobSeekerProfile;
import com.novahire.jobportal.entity.JobStatus;
import com.novahire.jobportal.entity.Resume;
import com.novahire.jobportal.entity.User;
import com.novahire.jobportal.exception.BadRequestException;
import com.novahire.jobportal.exception.ResourceNotFoundException;
import com.novahire.jobportal.repository.JobRepository;
import com.novahire.jobportal.repository.JobSeekerProfileRepository;
import com.novahire.jobportal.repository.ResumeRepository;
import com.novahire.jobportal.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
public class AiCareerService {

    public static final String MATCH_DISCLAIMER =
            "Match percentage reflects skill overlap with listed job requirements and is not a guaranteed hiring probability.";

    private final AiProperties aiProperties;
    private final AiProviderClient aiProviderClient;
    private final DeterministicDemoAiEngine demoEngine;
    private final PdfTextExtractorService pdfTextExtractorService;
    private final UserRepository userRepository;
    private final JobSeekerProfileRepository candidateProfileRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;

    public AiCareerService(
            AiProperties aiProperties,
            AiProviderClient aiProviderClient,
            DeterministicDemoAiEngine demoEngine,
            PdfTextExtractorService pdfTextExtractorService,
            UserRepository userRepository,
            JobSeekerProfileRepository candidateProfileRepository,
            JobRepository jobRepository,
            ResumeRepository resumeRepository
    ) {
        this.aiProperties = aiProperties;
        this.aiProviderClient = aiProviderClient;
        this.demoEngine = demoEngine;
        this.pdfTextExtractorService = pdfTextExtractorService;
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.jobRepository = jobRepository;
        this.resumeRepository = resumeRepository;
    }

    @Transactional
    public AiResumeAnalysisResponse analyzePdfResume(
            String candidateEmail,
            MultipartFile file,
            String targetRole,
            boolean demoRequested
    ) {
        PdfTextExtractorService.PdfExtractionResult extraction = pdfTextExtractorService.extractFromPdf(file);
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume.pdf";

        if (extraction.ocrRequired()) {
            return new AiResumeAnalysisResponse(
                    useDemoMode(demoRequested),
                    "OCR_REQUIRED",
                    "PDFBOX_INSPECTOR",
                    extraction.ocrMessage(),
                    true,
                    extraction.ocrMessage(),
                    null,
                    fileName,
                    extraction.extractedText(),
                    0,
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of("Run OCR (e.g. Tesseract OCR) on this scanned PDF or upload a text-selectable PDF resume."),
                    List.of(),
                    MATCH_DISCLAIMER
            );
        }

        return runAndPersistResumeAnalysis(
                candidateEmail,
                fileName,
                file.getContentType(),
                file.getSize(),
                extraction.extractedText(),
                targetRole,
                demoRequested
        );
    }

    @Transactional
    public AiResumeAnalysisResponse analyzeResumeText(
            String candidateEmail,
            String fileName,
            String resumeText,
            String targetRole,
            boolean demoRequested
    ) {
        if (resumeText == null || resumeText.isBlank()) {
            throw new BadRequestException("Resume text cannot be empty.");
        }
        return runAndPersistResumeAnalysis(
                candidateEmail,
                fileName != null && !fileName.isBlank() ? fileName : "pasted-resume.txt",
                "text/plain",
                (long) resumeText.length(),
                resumeText.trim(),
                targetRole,
                demoRequested
        );
    }

    public AiJobRecommendationsResponse recommendJobs(
            String candidateEmail,
            List<String> overrideSkills,
            boolean demoRequested
    ) {
        List<String> candidateSkills = resolveCandidateSkills(candidateEmail, overrideSkills);
        if (candidateSkills.isEmpty()) {
            throw new BadRequestException(
                    "No candidate skills found. Update your profile skills or pass skills in the request."
            );
        }

        List<Job> activeJobs = jobRepository.findByStatusAndApprovalStatusNotOrderByPostedAtDesc(
                JobStatus.ACTIVE, "FLAGGED");
        boolean demo = useDemoMode(demoRequested);
        if (activeJobs.isEmpty()) {
            return new AiJobRecommendationsResponse(
                    demo,
                    demo ? "DEMO_DETERMINISTIC" : aiProperties.getProvider(),
                    demo ? DeterministicDemoAiEngine.DEMO_NOTICE : null,
                    MATCH_DISCLAIMER,
                    candidateSkills,
                    List.of()
            );
        }

        List<AiJobRecommendationItem> items = demo
                ? demoEngine.recommendJobs(candidateSkills, activeJobs)
                : aiProviderClient.recommendJobs(candidateSkills, activeJobs);

        return new AiJobRecommendationsResponse(
                demo,
                demo ? "DEMO_DETERMINISTIC" : aiProperties.getProvider(),
                demo ? DeterministicDemoAiEngine.DEMO_NOTICE : null,
                MATCH_DISCLAIMER,
                candidateSkills,
                items
        );
    }

    public AiSkillGapResponse analyzeSkillGap(
            String candidateEmail,
            AiSkillGapRequest request,
            boolean demoRequested
    ) {
        String targetRole = request.targetRole();
        List<String> requiredSkills = request.requiredSkills();

        if (request.jobId() != null) {
            Job job = jobRepository.findById(request.jobId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + request.jobId()));
            if (targetRole == null || targetRole.isBlank()) {
                targetRole = job.getTitle();
            }
            if (requiredSkills == null || requiredSkills.isEmpty()) {
                requiredSkills = job.getSkills();
            }
        }

        if (targetRole == null || targetRole.isBlank()) {
            targetRole = "Java Developer";
        }
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            throw new BadRequestException("Provide either a valid jobId or requiredSkills for skill gap analysis.");
        }

        List<String> candidateSkills = resolveCandidateSkills(candidateEmail, request.candidateSkills());
        boolean demo = useDemoMode(demoRequested);

        AiProviderClient.SkillGapResult result = demo
                ? demoEngine.analyzeSkillGap(targetRole, requiredSkills, candidateSkills)
                : aiProviderClient.analyzeSkillGap(targetRole, requiredSkills, candidateSkills);

        return new AiSkillGapResponse(
                demo,
                demo ? "DEMO_DETERMINISTIC" : aiProperties.getProvider(),
                demo ? DeterministicDemoAiEngine.DEMO_NOTICE : null,
                targetRole,
                result.readinessScore(),
                result.matchedSkills(),
                result.missingSkills(),
                result.skillsToLearn()
        );
    }

    private AiResumeAnalysisResponse runAndPersistResumeAnalysis(
            String candidateEmail,
            String fileName,
            String contentType,
            long fileSizeBytes,
            String extractedText,
            String targetRole,
            boolean demoRequested
    ) {
        boolean demo = useDemoMode(demoRequested);
        AiProviderClient.ResumeInsightResult result = demo
                ? demoEngine.analyzeResume(extractedText, targetRole)
                : aiProviderClient.analyzeResume(extractedText, targetRole);

        User candidate = userRepository.findByEmailIgnoreCase(candidateEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Resume saved = new Resume();
        saved.setCandidate(candidate);
        saved.setFileName(fileName);
        saved.setContentType(contentType != null ? contentType : "application/pdf");
        saved.setFileSizeBytes(fileSizeBytes);
        saved.setExtractedText(
                extractedText.length() > 7800 ? extractedText.substring(0, 7800) : extractedText
        );
        saved.setParsedSkills(new ArrayList<>(result.identifiedSkills()));
        saved.setAiScore(result.overallScore());
        saved = resumeRepository.save(saved);

        List<Job> activeJobs = jobRepository.findByStatusAndApprovalStatusNotOrderByPostedAtDesc(
                JobStatus.ACTIVE, "FLAGGED");
        List<AiJobRecommendationItem> matchedJobs = result.identifiedSkills().isEmpty() || activeJobs.isEmpty()
                ? List.of()
                : demoEngine.recommendJobs(result.identifiedSkills(), activeJobs).stream().limit(5).toList();

        String preview = extractedText.length() > 600
                ? extractedText.substring(0, 600) + "..."
                : extractedText;

        return new AiResumeAnalysisResponse(
                demo,
                demo ? "BASIC_EXTRACTION_DEMO" : "LIVE_AI",
                demo ? "DEMO_DETERMINISTIC" : aiProperties.getProvider(),
                demo ? DeterministicDemoAiEngine.DEMO_NOTICE : null,
                false,
                null,
                saved.getId(),
                saved.getFileName(),
                preview,
                result.overallScore(),
                result.identifiedSkills(),
                result.education(),
                result.experience(),
                result.projects(),
                result.certifications(),
                result.strengths(),
                result.missingSkills(),
                result.improvementSuggestions(),
                matchedJobs,
                MATCH_DISCLAIMER
        );
    }

    private List<String> resolveCandidateSkills(String candidateEmail, List<String> overrideSkills) {
        if (overrideSkills != null && !overrideSkills.isEmpty()) {
            return overrideSkills;
        }
        User user = userRepository.findByEmailIgnoreCase(candidateEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<String> profileSkills = candidateProfileRepository.findByUserId(user.getId())
                .map(JobSeekerProfile::getSkills)
                .orElse(List.of());

        if (!profileSkills.isEmpty()) {
            return profileSkills;
        }

        return resumeRepository.findByCandidateIdOrderByUploadedAtDesc(user.getId())
                .stream()
                .findFirst()
                .map(Resume::getParsedSkills)
                .orElse(List.of());
    }

    private boolean useDemoMode(boolean demoRequested) {
        return aiProperties.isDemoMode() || demoRequested;
    }
}
