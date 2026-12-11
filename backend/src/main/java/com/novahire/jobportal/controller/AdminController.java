package com.novahire.jobportal.controller;

import com.novahire.jobportal.dto.JobResponse;
import com.novahire.jobportal.entity.Job;
import com.novahire.jobportal.entity.JobApplication;
import com.novahire.jobportal.entity.Role;
import com.novahire.jobportal.entity.User;
import com.novahire.jobportal.exception.BadRequestException;
import com.novahire.jobportal.exception.ResourceNotFoundException;
import com.novahire.jobportal.repository.JobApplicationRepository;
import com.novahire.jobportal.repository.JobRepository;
import com.novahire.jobportal.repository.UserRepository;
import com.novahire.jobportal.service.JobService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final JobService jobService;

    public AdminController(
            UserRepository userRepository,
            JobRepository jobRepository,
            JobApplicationRepository applicationRepository,
            JobService jobService
    ) {
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.jobService = jobService;
    }

    public record AdminUserDto(Long id, String fullName, String email, Role role, boolean active, Instant createdAt) {}

    @GetMapping("/users")
    public List<AdminUserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(u -> new AdminUserDto(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.isActive(), u.getCreatedAt()))
                .toList();
    }

    @PatchMapping("/users/{id}/toggle-status")
    public ResponseEntity<AdminUserDto> toggleUserStatus(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be suspended.");
        }
        user.setActive(!user.isActive());
        User saved = userRepository.save(user);
        return ResponseEntity.ok(new AdminUserDto(
                saved.getId(), saved.getFullName(), saved.getEmail(), saved.getRole(), saved.isActive(), saved.getCreatedAt()));
    }

    @GetMapping("/jobs")
    public List<JobResponse> getAllJobs() {
        return jobService.getAllJobsForAdmin();
    }

    @PatchMapping("/jobs/{id}/approval")
    public ResponseEntity<JobResponse> updateJobApproval(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        String status = body.get("approvalStatus");
        if (status == null || !List.of("APPROVED", "PENDING_REVIEW", "FLAGGED").contains(status)) {
            throw new BadRequestException("Invalid approvalStatus. Use APPROVED, PENDING_REVIEW, or FLAGGED.");
        }
        return ResponseEntity.ok(jobService.updateJobApproval(id, status));
    }

    @GetMapping("/summary")
    public Map<String, Object> getSummary() {
        List<User> users = userRepository.findAll();
        List<Job> jobs = jobRepository.findAll();
        List<JobApplication> apps = applicationRepository.findAll();
        return Map.of(
                "totalUsers", users.size(),
                "totalJobs", jobs.size(),
                "totalApplications", apps.size()
        );
    }
}
