package com.novahire.jobportal.controller;

import com.novahire.jobportal.dto.ResumeRequest;
import com.novahire.jobportal.dto.ResumeResponse;
import com.novahire.jobportal.service.ResumeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<ResumeResponse> uploadResume(
            Authentication auth,
            @Valid @RequestBody ResumeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resumeService.saveResume(auth.getName(), request));
    }

    @GetMapping
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<List<ResumeResponse>> getMyResumes(Authentication auth) {
        return ResponseEntity.ok(resumeService.getMyResumes(auth.getName()));
    }
}
