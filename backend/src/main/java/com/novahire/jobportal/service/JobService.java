package com.novahire.jobportal.service;

import com.novahire.jobportal.dto.JobRequest;
import com.novahire.jobportal.dto.JobResponse;
import com.novahire.jobportal.entity.Company;
import com.novahire.jobportal.entity.Job;
import com.novahire.jobportal.entity.JobStatus;
import com.novahire.jobportal.entity.Role;
import com.novahire.jobportal.entity.User;
import com.novahire.jobportal.exception.BadRequestException;
import com.novahire.jobportal.exception.ForbiddenException;
import com.novahire.jobportal.exception.ResourceNotFoundException;
import com.novahire.jobportal.repository.CompanyRepository;
import com.novahire.jobportal.repository.JobApplicationRepository;
import com.novahire.jobportal.repository.JobRepository;
import com.novahire.jobportal.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class JobService {

    public static final List<String> JOB_CATEGORIES = List.of(
            "Java Developer",
            "Python Developer",
            "Full Stack Developer",
            "Frontend Developer",
            "Backend Developer",
            "Software Engineer",
            "Data Analyst",
            "Data Scientist",
            "Software Tester",
            "QA Engineer",
            "UI/UX Designer",
            "Cloud Engineer",
            "DevOps Engineer",
            "Business Analyst",
            "HR Executive",
            "Digital Marketing Executive",
            "Cybersecurity Analyst",
            "Technical Support Engineer",
            "Android Developer",
            "Web Developer"
    );

    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobApplicationRepository applicationRepository;

    public JobService(
            JobRepository jobRepository,
            UserRepository userRepository,
            CompanyRepository companyRepository,
            JobApplicationRepository applicationRepository
    ) {
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional
    public JobResponse createJob(String recruiterEmail, JobRequest request) {
        User recruiter = userRepository.findByEmailIgnoreCase(recruiterEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter account not found"));

        String title = request.title().trim();
        String companyName = request.companyName().trim();
        String location = request.location().trim();

        if (jobRepository.existsByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                title, companyName, location)) {
            throw new BadRequestException(
                    "A job with this title, company, and location already exists.");
        }

        Company company = companyRepository.findByNameIgnoreCase(companyName)
                .orElseGet(() -> {
                    Company c = new Company();
                    c.setName(companyName);
                    c.setShortCode(deriveShortCode(companyName));
                    c.setHeadquarters(location);
                    c.setDemoData(false);
                    return companyRepository.save(c);
                });

        Job job = new Job();
        job.setRecruiter(recruiter);
        job.setCompany(company);
        job.setTitle(title);
        job.setCompanyName(company.getName());
        job.setCategory(
                request.category() != null && !request.category().isBlank()
                        ? request.category().trim()
                        : "Software Engineer"
        );
        job.setLocation(location);
        job.setWorkMode(request.workMode().trim());
        job.setJobType(request.jobType().trim());
        job.setExperienceLevel(
                request.experienceLevel() != null && !request.experienceLevel().isBlank()
                        ? request.experienceLevel().trim()
                        : "1-3 Years"
        );
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setSalaryDisplay(request.salaryDisplay());
        job.setSkills(new ArrayList<>(request.skills()));
        job.setSummary(request.summary().trim());
        job.setDescription(request.description().trim());
        job.setStatus(JobStatus.ACTIVE);
        job.setApprovalStatus("APPROVED");
        job.setDemoData(false);

        return toResponse(jobRepository.save(job));
    }

    public List<JobResponse> getAllActiveJobs() {
        return jobRepository.findByStatusAndApprovalStatusNotOrderByPostedAtDesc(JobStatus.ACTIVE, "FLAGGED")
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<JobResponse> getAllJobsForAdmin() {
        return jobRepository.findAllByOrderByPostedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public JobResponse updateJobApproval(Long jobId, String approvalStatus) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));
        job.setApprovalStatus(approvalStatus);
        return toResponse(jobRepository.save(job));
    }

    public JobResponse getJobById(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + id));
        return toResponse(job);
    }

    public List<JobResponse> searchJobs(
            String keyword,
            String location,
            String category,
            String company,
            String experienceLevel,
            String workMode,
            String jobType,
            Integer minSalary,
            Integer maxSalary,
            String sort,
            List<String> userSkills
    ) {
        List<Job> results = jobRepository.searchActiveJobs(
                blankToNull(keyword),
                blankToNull(location),
                blankToNull(category),
                blankToNull(company),
                blankToNull(experienceLevel),
                blankToNull(workMode),
                blankToNull(jobType),
                minSalary,
                maxSalary
        );

        Comparator<Job> comparator = Comparator.comparing(Job::getPostedAt).reversed();
        if ("salary_desc".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(
                    (Job j) -> j.getSalaryMax() != null ? j.getSalaryMax() : 0
            ).reversed().thenComparing(Job::getPostedAt, Comparator.reverseOrder());
        } else if ("relevant".equalsIgnoreCase(sort)) {
            String kw = keyword != null ? keyword.toLowerCase().trim() : "";
            Set<String> skillSet = new HashSet<>();
            if (userSkills != null) {
                userSkills.forEach(s -> skillSet.add(s.toLowerCase().trim()));
            }
            comparator = Comparator.comparingInt(
                    (Job j) -> computeRelevanceScore(j, kw, skillSet)
            ).reversed().thenComparing(Job::getPostedAt, Comparator.reverseOrder());
        }

        return results.stream().sorted(comparator).map(this::toResponse).toList();
    }

    public Map<String, Object> getJobMetadata() {
        List<Job> activeJobs = jobRepository.findByStatusAndApprovalStatusNotOrderByPostedAtDesc(
                JobStatus.ACTIVE, "FLAGGED");

        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        for (String cat : JOB_CATEGORIES) {
            categoryCounts.put(cat, 0L);
        }
        Map<String, Long> companyCounts = new LinkedHashMap<>();
        for (Company c : companyRepository.findAllByOrderByNameAsc()) {
            companyCounts.put(c.getName(), 0L);
        }

        for (Job j : activeJobs) {
            categoryCounts.merge(j.getCategory(), 1L, Long::sum);
            companyCounts.merge(j.getCompanyName(), 1L, Long::sum);
        }

        List<Map<String, Object>> categoryItems = categoryCounts.entrySet().stream()
                .map(e -> Map.<String, Object>of("name", e.getKey(), "count", e.getValue()))
                .toList();

        List<Map<String, Object>> companyItems = companyCounts.entrySet().stream()
                .map(e -> Map.<String, Object>of(
                        "name", e.getKey(),
                        "shortCode", deriveShortCode(e.getKey()),
                        "count", e.getValue(),
                        "demoData", true
                ))
                .toList();

        return Map.of(
                "categories", categoryItems,
                "companies", companyItems,
                "totalActiveJobs", activeJobs.size()
        );
    }

    public List<JobResponse> getJobsByRecruiter(String recruiterEmail) {
        User recruiter = userRepository.findByEmailIgnoreCase(recruiterEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter account not found"));
        return jobRepository.findByRecruiterIdOrderByPostedAtDesc(recruiter.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public JobResponse toggleJobStatus(Long jobId, String actorEmail) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!job.getRecruiter().getId().equals(actor.getId()) && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Not authorized to modify this job.");
        }
        job.setStatus(job.getStatus() == JobStatus.ACTIVE ? JobStatus.PAUSED : JobStatus.ACTIVE);
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public void deleteJob(Long jobId, String actorEmail) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!job.getRecruiter().getId().equals(actor.getId()) && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Not authorized to delete this job.");
        }
        applicationRepository.deleteByJobId(jobId);
        jobRepository.delete(job);
    }

    private int computeRelevanceScore(Job job, String kw, Set<String> userSkills) {
        int score = 0;
        if (!kw.isBlank()) {
            if (job.getTitle().toLowerCase().contains(kw)) score += 40;
            if (job.getCategory().toLowerCase().contains(kw)) score += 25;
            if (job.getCompanyName().toLowerCase().contains(kw)) score += 20;
            if (job.getSkills().stream().anyMatch(s -> s.toLowerCase().contains(kw))) score += 20;
        }
        if (!userSkills.isEmpty() && job.getSkills() != null) {
            for (String req : job.getSkills()) {
                String r = req.toLowerCase().trim();
                if (userSkills.stream().anyMatch(u -> u.equals(r) || u.contains(r) || r.contains(u))) {
                    score += 15;
                }
            }
        }
        return score;
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank() || "ALL".equalsIgnoreCase(val)) ? null : val.trim();
    }

    private String deriveShortCode(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        }
        return name.substring(0, Math.min(3, name.length())).toUpperCase();
    }

    private JobResponse toResponse(Job job) {
        String shortCode = job.getCompany() != null && job.getCompany().getShortCode() != null
                ? job.getCompany().getShortCode()
                : deriveShortCode(job.getCompanyName());
        return new JobResponse(
                job.getId(),
                job.getRecruiter().getId(),
                job.getRecruiter().getFullName(),
                job.getTitle(),
                job.getCompanyName(),
                shortCode,
                job.getCategory(),
                job.getLocation(),
                job.getWorkMode(),
                job.getJobType(),
                job.getExperienceLevel(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getSalaryDisplay(),
                job.getSkills(),
                job.getSummary(),
                job.getDescription(),
                job.getStatus(),
                job.getApprovalStatus(),
                job.isDemoData(),
                job.getPostedAt()
        );
    }
}
