package com.novahire.jobportal.service;

import com.novahire.jobportal.dto.ApplicationResponse;
import com.novahire.jobportal.dto.ApplyJobRequest;
import com.novahire.jobportal.dto.UpdateApplicationStatusRequest;
import com.novahire.jobportal.entity.*;
import com.novahire.jobportal.exception.BadRequestException;
import com.novahire.jobportal.exception.ForbiddenException;
import com.novahire.jobportal.exception.ResourceNotFoundException;
import com.novahire.jobportal.repository.JobApplicationRepository;
import com.novahire.jobportal.repository.JobRepository;
import com.novahire.jobportal.repository.JobSeekerProfileRepository;
import com.novahire.jobportal.repository.ResumeRepository;
import com.novahire.jobportal.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final JobSeekerProfileRepository jobSeekerProfileRepository;
    private final ResumeRepository resumeRepository;

    public ApplicationService(
            JobApplicationRepository applicationRepository,
            JobRepository jobRepository,
            UserRepository userRepository,
            JobSeekerProfileRepository jobSeekerProfileRepository,
            ResumeRepository resumeRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.jobSeekerProfileRepository = jobSeekerProfileRepository;
        this.resumeRepository = resumeRepository;
    }

    @Transactional
    public ApplicationResponse applyForJob(String applicantEmail, ApplyJobRequest request) {
        User applicant = userRepository.findByEmailIgnoreCase(applicantEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Applicant account not found"));

        Job job = jobRepository.findById(request.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + request.jobId()));

        if (job.getStatus() != JobStatus.ACTIVE) {
            throw new BadRequestException("This job is no longer accepting applications.");
        }

        if (applicationRepository.existsByJobIdAndApplicantId(job.getId(), applicant.getId())) {
            throw new BadRequestException("You have already applied for this job.");
        }

        int matchScore = computeSkillMatch(applicant.getId(), job.getSkills());

        Resume linkedResume = null;
        if (request.resumeId() != null) {
            linkedResume = resumeRepository.findById(request.resumeId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Resume not found with id: " + request.resumeId()));
            if (!linkedResume.getCandidate().getId().equals(applicant.getId())) {
                throw new ForbiddenException("Cannot attach another candidate's resume.");
            }
        }

        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setApplicant(applicant);
        application.setResume(linkedResume);
        application.setResumeFileName(request.resumeFileName().trim());
        application.setCoverLetter(request.coverLetter().trim());
        application.setExpectedSalary(request.expectedSalary());
        application.setMatchScore(matchScore);
        application.setStatus(ApplicationStatus.APPLIED);

        return toResponse(applicationRepository.save(application));
    }

    public List<ApplicationResponse> getApplicationsForCurrentUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<JobApplication> list;
        if (user.getRole() == Role.JOB_SEEKER) {
            list = applicationRepository.findByApplicantIdOrderByAppliedAtDesc(user.getId());
        } else if (user.getRole() == Role.RECRUITER) {
            list = applicationRepository.findByJobRecruiterIdOrderByAppliedAtDesc(user.getId());
        } else {
            list = applicationRepository.findAll();
        }

        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public ApplicationResponse updateApplicationStatus(
            Long applicationId,
            String actorEmail,
            UpdateApplicationStatusRequest request
    ) {
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        JobApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found with id: " + applicationId));

        boolean isAdmin = actor.getRole() == Role.ADMIN;
        boolean isOwningRecruiter = application.getJob().getRecruiter().getId().equals(actor.getId());

        if (!isAdmin && !isOwningRecruiter) {
            throw new ForbiddenException("Only the job's recruiter or an admin can update status.");
        }

        application.setStatus(request.status());
        application.setUpdatedAt(Instant.now());

        return toResponse(applicationRepository.save(application));
    }

    private int computeSkillMatch(Long applicantId, List<String> requiredSkills) {
        if (requiredSkills == null || requiredSkills.isEmpty()) return 75;
        List<String> candidateSkills = jobSeekerProfileRepository.findByUserId(applicantId)
                .map(JobSeekerProfile::getSkills)
                .orElse(List.of());

        Set<String> normalizedCandidate = candidateSkills.stream()
                .map(s -> s.toLowerCase().trim())
                .collect(Collectors.toSet());

        long matches = requiredSkills.stream()
                .map(s -> s.toLowerCase().trim())
                .filter(req -> normalizedCandidate.stream()
                        .anyMatch(c -> c.equals(req) || c.contains(req) || req.contains(c)))
                .count();

        int pct = (int) Math.round((matches * 100.0) / requiredSkills.size());
        return Math.min(98, Math.max(25, pct));
    }

    private ApplicationResponse toResponse(JobApplication app) {
        return new ApplicationResponse(
                app.getId(),
                app.getJob().getId(),
                app.getJob().getTitle(),
                app.getJob().getCompanyName(),
                app.getApplicant().getId(),
                app.getApplicant().getFullName(),
                app.getApplicant().getEmail(),
                app.getResume() != null ? app.getResume().getId() : null,
                app.getResumeFileName(),
                app.getCoverLetter(),
                app.getExpectedSalary(),
                app.getMatchScore(),
                app.getStatus(),
                app.getAppliedAt(),
                app.getUpdatedAt()
        );
    }
}
