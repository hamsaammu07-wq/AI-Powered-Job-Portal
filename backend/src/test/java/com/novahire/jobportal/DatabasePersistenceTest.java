package com.novahire.jobportal;

import com.novahire.jobportal.entity.*;
import com.novahire.jobportal.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DatabasePersistenceTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobSeekerProfileRepository candidateProfileRepository;

    @Autowired
    private RecruiterProfileRepository recruiterProfileRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void allSixRequiredTablesExistInDatabaseSchema() {
        List<String> expectedTables = List.of(
                "users",
                "candidate_profiles",
                "recruiter_profiles",
                "companies",
                "jobs",
                "applications",
                "resumes"
        );

        for (String table : expectedTables) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_name) = ?",
                    Integer.class,
                    table
            );
            assertThat(count)
                    .as("Expected table %s to exist in schema", table)
                    .isGreaterThanOrEqualTo(1);
        }
    }

    @Test
    void persistsRegistrationJobsResumesAndApplicationsWithForeignKeys() {
        // 1. Store candidate & recruiter in users + profiles
        User candidate = new User();
        candidate.setFullName("DB Test Candidate");
        candidate.setEmail("db.candidate@novahire.com");
        candidate.setPasswordHash(passwordEncoder.encode("StrongPass!1"));
        candidate.setRole(Role.JOB_SEEKER);
        candidate = userRepository.save(candidate);

        JobSeekerProfile cp = new JobSeekerProfile();
        cp.setUser(candidate);
        cp.setHeadline("Java 21 Engineer");
        cp.setLocation("Pune, India");
        cp.setSkills(List.of("Java 21", "PostgreSQL", "Spring Data JPA"));
        cp = candidateProfileRepository.save(cp);

        User recruiter = new User();
        recruiter.setFullName("DB Test Recruiter");
        recruiter.setEmail("db.recruiter@novahire.com");
        recruiter.setPasswordHash(passwordEncoder.encode("StrongPass!2"));
        recruiter.setRole(Role.RECRUITER);
        recruiter = userRepository.save(recruiter);

        RecruiterProfile rp = new RecruiterProfile();
        rp.setUser(recruiter);
        rp.setCompanyName("FinPulse Tech");
        rp.setDesignation("Hiring Manager");
        rp = recruiterProfileRepository.save(rp);

        // 2. Store job in jobs table
        Job job = new Job();
        job.setRecruiter(recruiter);
        job.setTitle("PostgreSQL & Spring Data JPA Developer");
        job.setCompanyName("FinPulse Tech");
        job.setLocation("Pune, India");
        job.setWorkMode("Hybrid");
        job.setJobType("Full-time");
        job.setSkills(List.of("Java 21", "PostgreSQL"));
        job.setSummary("Database-focused Java backend role.");
        job.setDescription("Design normalized schemas and JPA repositories.");
        job = jobRepository.save(job);

        // 3. Store resume in resumes table
        Resume resume = new Resume();
        resume.setCandidate(candidate);
        resume.setFileName("Candidate_DB_Resume.pdf");
        resume.setContentType("application/pdf");
        resume.setFileSizeBytes(98400L);
        resume.setExtractedText("Java 21, Spring Data JPA, PostgreSQL");
        resume.setParsedSkills(List.of("Java 21", "PostgreSQL"));
        resume.setAiScore(95);
        resume = resumeRepository.save(resume);

        // 4. Store application in applications table
        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setApplicant(candidate);
        application.setResume(resume);
        application.setResumeFileName(resume.getFileName());
        application.setCoverLetter("Strong experience in JPA and PostgreSQL schema design.");
        application.setMatchScore(95);
        application = applicationRepository.save(application);

        // Verify persisted records and foreign key links
        assertThat(userRepository.findByEmailIgnoreCase("db.candidate@novahire.com")).isPresent();
        assertThat(candidateProfileRepository.findByUserId(candidate.getId())).isPresent();
        assertThat(recruiterProfileRepository.findByUserId(recruiter.getId())).isPresent();
        assertThat(jobRepository.findByRecruiterIdOrderByPostedAtDesc(recruiter.getId())).hasSize(1);
        assertThat(resumeRepository.findByCandidateIdOrderByUploadedAtDesc(candidate.getId())).hasSize(1);

        List<JobApplication> savedApps = applicationRepository.findByApplicantIdOrderByAppliedAtDesc(candidate.getId());
        assertThat(savedApps).hasSize(1);
        assertThat(savedApps.get(0).getJob().getId()).isEqualTo(job.getId());
        assertThat(savedApps.get(0).getResume().getId()).isEqualTo(resume.getId());
        assertThat(savedApps.get(0).getStatus()).isEqualTo(ApplicationStatus.APPLIED);
    }
}
