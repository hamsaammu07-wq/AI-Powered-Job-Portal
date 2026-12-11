package com.novahire.jobportal.service;

import com.novahire.jobportal.dto.ResumeRequest;
import com.novahire.jobportal.dto.ResumeResponse;
import com.novahire.jobportal.entity.Resume;
import com.novahire.jobportal.entity.User;
import com.novahire.jobportal.exception.ResourceNotFoundException;
import com.novahire.jobportal.repository.ResumeRepository;
import com.novahire.jobportal.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;

    public ResumeService(ResumeRepository resumeRepository, UserRepository userRepository) {
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ResumeResponse saveResume(String candidateEmail, ResumeRequest request) {
        User candidate = userRepository.findByEmailIgnoreCase(candidateEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found"));

        Resume resume = new Resume();
        resume.setCandidate(candidate);
        resume.setFileName(request.fileName().trim());
        resume.setContentType(
                request.contentType() != null ? request.contentType().trim() : "application/pdf"
        );
        resume.setFileSizeBytes(request.fileSizeBytes() != null ? request.fileSizeBytes() : 0L);
        resume.setExtractedText(request.extractedText().trim());
        resume.setParsedSkills(
                request.parsedSkills() != null ? new ArrayList<>(request.parsedSkills()) : new ArrayList<>()
        );
        resume.setAiScore(request.aiScore() != null ? request.aiScore() : 75);

        return toResponse(resumeRepository.save(resume));
    }

    public List<ResumeResponse> getMyResumes(String candidateEmail) {
        User candidate = userRepository.findByEmailIgnoreCase(candidateEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found"));

        return resumeRepository.findByCandidateIdOrderByUploadedAtDesc(candidate.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ResumeResponse toResponse(Resume r) {
        return new ResumeResponse(
                r.getId(),
                r.getCandidate().getId(),
                r.getCandidate().getFullName(),
                r.getFileName(),
                r.getContentType(),
                r.getFileSizeBytes(),
                r.getExtractedText(),
                r.getParsedSkills(),
                r.getAiScore(),
                r.getUploadedAt()
        );
    }
}
