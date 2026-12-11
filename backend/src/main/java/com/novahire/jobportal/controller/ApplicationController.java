package com.novahire.jobportal.controller;

import com.novahire.jobportal.dto.ApplicationResponse;
import com.novahire.jobportal.dto.ApplyJobRequest;
import com.novahire.jobportal.dto.UpdateApplicationStatusRequest;
import com.novahire.jobportal.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    // 8. Apply for jobs (Job Seeker only)
    @PostMapping("/apply")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<ApplicationResponse> applyForJob(
            Authentication auth,
            @Valid @RequestBody ApplyJobRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.applyForJob(auth.getName(), request));
    }

    // 9. View applications (Job Seeker sees own; Recruiter sees applicants to their jobs; Admin sees all)
    @GetMapping
    @PreAuthorize("hasAnyRole('JOB_SEEKER', 'RECRUITER', 'ADMIN')")
    public ResponseEntity<List<ApplicationResponse>> viewApplications(Authentication auth) {
        return ResponseEntity.ok(applicationService.getApplicationsForCurrentUser(auth.getName()));
    }

    // 10. Update application status (Recruiter owning the job or Admin)
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApplicationResponse> updateApplicationStatus(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody UpdateApplicationStatusRequest request
    ) {
        return ResponseEntity.ok(
                applicationService.updateApplicationStatus(id, auth.getName(), request)
        );
    }
}
