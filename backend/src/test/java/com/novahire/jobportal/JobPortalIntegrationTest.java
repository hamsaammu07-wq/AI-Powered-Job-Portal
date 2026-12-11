package com.novahire.jobportal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novahire.jobportal.dto.*;
import com.novahire.jobportal.entity.ApplicationStatus;
import com.novahire.jobportal.entity.Role;
import com.novahire.jobportal.entity.User;
import com.novahire.jobportal.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JobPortalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void fullEndToEndJobPortalFlowWithJwtAndRoleChecks() throws Exception {
        // 1. Register Recruiter
        RegisterRequest recruiterReq = new RegisterRequest(
                "Priya Nair",
                "recruiter.test@novahire.com",
                "SecurePass123!",
                Role.RECRUITER,
                "CloudScale Systems",
                null,
                "Bengaluru, India",
                null
        );

        MvcResult recRegResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recruiterReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("RECRUITER"))
                .andReturn();

        String recruiterToken = extractField(recRegResult, "token");

        // Verify password is hashed with BCrypt, NOT stored in plain text
        User storedRecruiter = userRepository.findByEmailIgnoreCase("recruiter.test@novahire.com").orElseThrow();
        assertThat(storedRecruiter.getPasswordHash()).isNotEqualTo("SecurePass123!");
        assertThat(storedRecruiter.getPasswordHash()).startsWith("$2");

        // 2. Login Recruiter
        LoginRequest recLogin = new LoginRequest("recruiter.test@novahire.com", "SecurePass123!");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // 3. Register Job Seeker
        RegisterRequest seekerReq = new RegisterRequest(
                "Aarav Sharma",
                "seeker.test@novahire.com",
                "SeekerPass123!",
                Role.JOB_SEEKER,
                null,
                "Java Full Stack Developer",
                "Bengaluru, India",
                List.of("Java 21", "Spring Boot", "React.js", "PostgreSQL")
        );

        MvcResult seekerRegResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(seekerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("JOB_SEEKER"))
                .andReturn();

        String seekerToken = extractField(seekerRegResult, "token");

        // 4. Update & View Job Seeker Profile
        JobSeekerProfileRequest seekerProfileUpdate = new JobSeekerProfileRequest(
                "Senior Java 21 & Spring Boot Engineer",
                "Bengaluru, India",
                2,
                List.of("Java 21", "Spring Boot", "React.js", "PostgreSQL", "Docker"),
                "Built distributed Spring Boot APIs and responsive React frontends.",
                "https://github.com/aarav-dev"
        );

        mockMvc.perform(put("/api/profiles/job-seeker")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(seekerProfileUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headline").value("Senior Java 21 & Spring Boot Engineer"))
                .andExpect(jsonPath("$.skills.length()").value(5));

        mockMvc.perform(get("/api/profiles/job-seeker")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("seeker.test@novahire.com"));

        // 5. Update & View Recruiter Profile
        RecruiterProfileRequest recProfileUpdate = new RecruiterProfileRequest(
                "CloudScale Systems",
                "https://cloudscale.example.com",
                "Lead Technical Recruiter",
                "Bengaluru, India",
                "We build cloud-native Java platforms."
        );

        mockMvc.perform(put("/api/profiles/recruiter")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recProfileUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.designation").value("Lead Technical Recruiter"));

        // 6. Role-based Authorization check: Job Seeker CANNOT create a job (403 Forbidden)
        JobRequest jobReq = new JobRequest(
                "Java Full Stack Developer",
                "CloudScale Systems",
                "Full Stack Developer",
                "Bengaluru, India",
                "Hybrid",
                "Full-time",
                "1-3 Years",
                1200000,
                1800000,
                "₹12L – ₹18L / yr",
                List.of("Java", "Spring Boot", "React", "PostgreSQL"),
                "Build Spring Boot APIs and React UIs.",
                "Detailed description for Java + React role."
        );

        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isForbidden());

        // Recruiter CAN create a job
        MvcResult createJobRes = mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java Full Stack Developer"))
                .andReturn();

        Long jobId = Long.parseLong(extractField(createJobRes, "id"));

        // 7. View all jobs & Search jobs
        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Java Full Stack Developer"));

        mockMvc.perform(get("/api/jobs/search")
                        .param("keyword", "Spring Boot")
                        .param("workMode", "Hybrid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 8. Upload Resume and Apply for the job
        ResumeRequest resumeReq = new ResumeRequest(
                "Aarav_Sharma_Resume.pdf",
                "application/pdf",
                148200L,
                "Aarav Sharma — Java 21, Spring Boot, React.js, PostgreSQL, Docker developer.",
                List.of("Java 21", "Spring Boot", "React.js", "PostgreSQL", "Docker"),
                92
        );

        MvcResult resumeRes = mockMvc.perform(post("/api/resumes")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resumeReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("Aarav_Sharma_Resume.pdf"))
                .andReturn();

        Long resumeId = Long.parseLong(extractField(resumeRes, "id"));

        ApplyJobRequest applyReq = new ApplyJobRequest(
                jobId,
                resumeId,
                "Aarav_Sharma_Resume.pdf",
                "I have 2 years of experience building Java 21, Spring Boot, and React.js apps.",
                "₹15,00,000"
        );

        MvcResult applyResult = mockMvc.perform(post("/api/applications/apply")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(applyReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.matchScore").value(98))
                .andReturn();

        Long applicationId = Long.parseLong(extractField(applyResult, "id"));

        // 9. View applications (both Seeker and Recruiter)
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobTitle").value("Java Full Stack Developer"));

        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].applicantEmail").value("seeker.test@novahire.com"));

        // 10. Update application status (Job Seeker forbidden, Recruiter allowed)
        UpdateApplicationStatusRequest statusReq =
                new UpdateApplicationStatusRequest(ApplicationStatus.SHORTLISTED);

        mockMvc.perform(patch("/api/applications/{id}/status", applicationId)
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/applications/{id}/status", applicationId)
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));
    }

    @Test
    void validationAndUnauthorizedRequestsReturnProperErrorCodes() throws Exception {
        // Unauthenticated profile access returns 401
        mockMvc.perform(get("/api/profiles/job-seeker"))
                .andExpect(status().isUnauthorized());

        // Invalid registration DTO returns 400 with validationErrors map
        RegisterRequest badReq = new RegisterRequest(
                "",
                "not-an-email",
                "123",
                Role.JOB_SEEKER,
                null,
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    private String extractField(MvcResult result, String field) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get(field).asText();
    }
}
