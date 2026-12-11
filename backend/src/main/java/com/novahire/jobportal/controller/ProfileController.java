package com.novahire.jobportal.controller;

import com.novahire.jobportal.dto.JobSeekerProfileRequest;
import com.novahire.jobportal.dto.JobSeekerProfileResponse;
import com.novahire.jobportal.dto.RecruiterProfileRequest;
import com.novahire.jobportal.dto.RecruiterProfileResponse;
import com.novahire.jobportal.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    // 3. Job seeker profile (GET & PUT)
    @GetMapping("/job-seeker")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<JobSeekerProfileResponse> getJobSeekerProfile(Authentication auth) {
        return ResponseEntity.ok(profileService.getJobSeekerProfile(auth.getName()));
    }

    @PutMapping("/job-seeker")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    public ResponseEntity<JobSeekerProfileResponse> updateJobSeekerProfile(
            Authentication auth,
            @Valid @RequestBody JobSeekerProfileRequest request
    ) {
        return ResponseEntity.ok(profileService.updateJobSeekerProfile(auth.getName(), request));
    }

    // 4. Recruiter profile (GET & PUT)
    @GetMapping("/recruiter")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<RecruiterProfileResponse> getRecruiterProfile(Authentication auth) {
        return ResponseEntity.ok(profileService.getRecruiterProfile(auth.getName()));
    }

    @PutMapping("/recruiter")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<RecruiterProfileResponse> updateRecruiterProfile(
            Authentication auth,
            @Valid @RequestBody RecruiterProfileRequest request
    ) {
        return ResponseEntity.ok(profileService.updateRecruiterProfile(auth.getName(), request));
    }
}
