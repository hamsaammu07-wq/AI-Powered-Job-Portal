package com.novahire.jobportal.service;

import com.novahire.jobportal.dto.JobSeekerProfileRequest;
import com.novahire.jobportal.dto.JobSeekerProfileResponse;
import com.novahire.jobportal.dto.RecruiterProfileRequest;
import com.novahire.jobportal.dto.RecruiterProfileResponse;
import com.novahire.jobportal.entity.JobSeekerProfile;
import com.novahire.jobportal.entity.RecruiterProfile;
import com.novahire.jobportal.entity.User;
import com.novahire.jobportal.exception.ResourceNotFoundException;
import com.novahire.jobportal.repository.JobSeekerProfileRepository;
import com.novahire.jobportal.repository.RecruiterProfileRepository;
import com.novahire.jobportal.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final JobSeekerProfileRepository jobSeekerProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;

    public ProfileService(
            UserRepository userRepository,
            JobSeekerProfileRepository jobSeekerProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository
    ) {
        this.userRepository = userRepository;
        this.jobSeekerProfileRepository = jobSeekerProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
    }

    public JobSeekerProfileResponse getJobSeekerProfile(String email) {
        User user = findUserByEmail(email);
        JobSeekerProfile profile = jobSeekerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job seeker profile not found"));
        return toJobSeekerResponse(profile);
    }

    @Transactional
    public JobSeekerProfileResponse updateJobSeekerProfile(
            String email,
            JobSeekerProfileRequest request
    ) {
        User user = findUserByEmail(email);
        JobSeekerProfile profile = jobSeekerProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    JobSeekerProfile p = new JobSeekerProfile();
                    p.setUser(user);
                    return p;
                });

        if (request.headline() != null) profile.setHeadline(request.headline().trim());
        if (request.location() != null) profile.setLocation(request.location().trim());
        if (request.experienceYears() != null) profile.setExperienceYears(request.experienceYears());
        if (request.skills() != null) profile.setSkills(new ArrayList<>(request.skills()));
        if (request.resumeSummary() != null) profile.setResumeSummary(request.resumeSummary().trim());
        if (request.portfolioUrl() != null) profile.setPortfolioUrl(request.portfolioUrl().trim());
        profile.setUpdatedAt(Instant.now());

        return toJobSeekerResponse(jobSeekerProfileRepository.save(profile));
    }

    public RecruiterProfileResponse getRecruiterProfile(String email) {
        User user = findUserByEmail(email);
        RecruiterProfile profile = recruiterProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        return toRecruiterResponse(profile);
    }

    @Transactional
    public RecruiterProfileResponse updateRecruiterProfile(
            String email,
            RecruiterProfileRequest request
    ) {
        User user = findUserByEmail(email);
        RecruiterProfile profile = recruiterProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    RecruiterProfile p = new RecruiterProfile();
                    p.setUser(user);
                    return p;
                });

        profile.setCompanyName(request.companyName().trim());
        if (request.companyWebsite() != null) profile.setCompanyWebsite(request.companyWebsite().trim());
        if (request.designation() != null) profile.setDesignation(request.designation().trim());
        if (request.location() != null) profile.setLocation(request.location().trim());
        if (request.aboutCompany() != null) profile.setAboutCompany(request.aboutCompany().trim());
        profile.setUpdatedAt(Instant.now());

        return toRecruiterResponse(recruiterProfileRepository.save(profile));
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private JobSeekerProfileResponse toJobSeekerResponse(JobSeekerProfile p) {
        return new JobSeekerProfileResponse(
                p.getId(),
                p.getUser().getId(),
                p.getUser().getFullName(),
                p.getUser().getEmail(),
                p.getHeadline(),
                p.getLocation(),
                p.getExperienceYears(),
                p.getSkills(),
                p.getResumeSummary(),
                p.getPortfolioUrl(),
                p.getUpdatedAt()
        );
    }

    private RecruiterProfileResponse toRecruiterResponse(RecruiterProfile p) {
        return new RecruiterProfileResponse(
                p.getId(),
                p.getUser().getId(),
                p.getUser().getFullName(),
                p.getUser().getEmail(),
                p.getCompanyName(),
                p.getCompanyWebsite(),
                p.getDesignation(),
                p.getLocation(),
                p.getAboutCompany(),
                p.isVerified(),
                p.getUpdatedAt()
        );
    }
}
