package com.novahire.jobportal.service;

import com.novahire.jobportal.dto.AuthResponse;
import com.novahire.jobportal.dto.LoginRequest;
import com.novahire.jobportal.dto.RegisterRequest;
import com.novahire.jobportal.entity.JobSeekerProfile;
import com.novahire.jobportal.entity.RecruiterProfile;
import com.novahire.jobportal.entity.Role;
import com.novahire.jobportal.entity.User;
import com.novahire.jobportal.exception.BadRequestException;
import com.novahire.jobportal.exception.ResourceNotFoundException;
import com.novahire.jobportal.repository.JobSeekerProfileRepository;
import com.novahire.jobportal.repository.RecruiterProfileRepository;
import com.novahire.jobportal.repository.UserRepository;
import com.novahire.jobportal.security.CustomUserDetailsService;
import com.novahire.jobportal.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JobSeekerProfileRepository jobSeekerProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            JobSeekerProfileRepository jobSeekerProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            CustomUserDetailsService userDetailsService,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.jobSeekerProfileRepository = jobSeekerProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("An account with this email already exists.");
        }

        if (request.role() == Role.RECRUITER &&
                (request.companyName() == null || request.companyName().isBlank())) {
            throw new BadRequestException("Company name is required for recruiter registration.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        // Hash the password using BCrypt before saving to PostgreSQL
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());

        User savedUser = userRepository.save(user);

        if (savedUser.getRole() == Role.JOB_SEEKER) {
            JobSeekerProfile profile = new JobSeekerProfile();
            profile.setUser(savedUser);
            profile.setHeadline(
                    request.headline() != null && !request.headline().isBlank()
                            ? request.headline().trim()
                            : "Java Full Stack Developer"
            );
            profile.setLocation(
                    request.location() != null && !request.location().isBlank()
                            ? request.location().trim()
                            : "Remote"
            );
            profile.setSkills(
                    request.skills() != null ? new ArrayList<>(request.skills()) : new ArrayList<>()
            );
            jobSeekerProfileRepository.save(profile);
        } else if (savedUser.getRole() == Role.RECRUITER) {
            RecruiterProfile profile = new RecruiterProfile();
            profile.setUser(savedUser);
            profile.setCompanyName(request.companyName().trim());
            profile.setLocation(
                    request.location() != null && !request.location().isBlank()
                            ? request.location().trim()
                            : "Remote"
            );
            profile.setDesignation("Technical Recruiter");
            recruiterProfileRepository.save(profile);
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(savedUser.getEmail());
        String token = jwtService.generateToken(
                userDetails,
                Map.of("role", savedUser.getRole().name(), "userId", savedUser.getId())
        );

        return new AuthResponse(
                token,
                "Bearer",
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtService.generateToken(
                userDetails,
                Map.of("role", user.getRole().name(), "userId", user.getId())
        );

        return new AuthResponse(
                token,
                "Bearer",
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
