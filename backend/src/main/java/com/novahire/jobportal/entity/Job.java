package com.novahire.jobportal.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "jobs",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_jobs_title_company_location",
            columnNames = {"title", "company_name", "location"}
        )
    }
)
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "recruiter_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_jobs_recruiter")
    )
    private User recruiter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "company_id",
        foreignKey = @ForeignKey(name = "fk_jobs_company")
    )
    private Company company;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(name = "company_name", nullable = false, length = 140)
    private String companyName;

    @Column(nullable = false, length = 100)
    private String category = "Software Engineer";

    @Column(nullable = false, length = 120)
    private String location;

    @Column(nullable = false, length = 40)
    private String workMode; // Remote, Hybrid, On-site

    @Column(nullable = false, length = 40)
    private String jobType; // Full-time, Part-time, Internship, Contract

    @Column(length = 60)
    private String experienceLevel;

    private Integer salaryMin;
    private Integer salaryMax;

    @Column(length = 80)
    private String salaryDisplay;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "job_required_skills",
        joinColumns = @JoinColumn(
            name = "job_id",
            foreignKey = @ForeignKey(name = "fk_job_required_skills_job")
        )
    )
    @Column(name = "skill", length = 80)
    private List<String> skills = new ArrayList<>();

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private JobStatus status = JobStatus.ACTIVE;

    @Column(nullable = false, length = 25)
    private String approvalStatus = "APPROVED";

    @Column(nullable = false)
    private boolean demoData = false;

    @Column(nullable = false, updatable = false)
    private Instant postedAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getRecruiter() { return recruiter; }
    public void setRecruiter(User recruiter) { this.recruiter = recruiter; }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getWorkMode() { return workMode; }
    public void setWorkMode(String workMode) { this.workMode = workMode; }

    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }

    public String getExperienceLevel() { return experienceLevel; }
    public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }

    public Integer getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Integer salaryMin) { this.salaryMin = salaryMin; }

    public Integer getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Integer salaryMax) { this.salaryMax = salaryMax; }

    public String getSalaryDisplay() { return salaryDisplay; }
    public void setSalaryDisplay(String salaryDisplay) { this.salaryDisplay = salaryDisplay; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }

    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }

    public boolean isDemoData() { return demoData; }
    public void setDemoData(boolean demoData) { this.demoData = demoData; }

    public Instant getPostedAt() { return postedAt; }
    public void setPostedAt(Instant postedAt) { this.postedAt = postedAt; }
}
