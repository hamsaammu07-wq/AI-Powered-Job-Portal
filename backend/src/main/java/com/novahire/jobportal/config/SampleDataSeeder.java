package com.novahire.jobportal.config;

import com.novahire.jobportal.entity.*;
import com.novahire.jobportal.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Populates clearly labeled DEMO DATA into users, candidate_profiles,
 * recruiter_profiles, companies, jobs (covering all 20 categories and 15 companies),
 * resumes, and applications when running with "dev" or "local" profile.
 */
@Component
@Profile({"dev", "local"})
public class SampleDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final JobSeekerProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final JobApplicationRepository applicationRepository;
    private final PasswordEncoder passwordEncoder;
    private final String seedUserPassword;

    public SampleDataSeeder(
            UserRepository userRepository,
            JobSeekerProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            ResumeRepository resumeRepository,
            JobApplicationRepository applicationRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.user-password:SampleDev#2026}") String seedUserPassword
    ) {
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.resumeRepository = resumeRepository;
        this.applicationRepository = applicationRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedUserPassword = seedUserPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User seeker = ensureUser("Aarav Sharma", "seeker@novahire.demo", Role.JOB_SEEKER);
        User recruiter = ensureUser("Priya Nair", "recruiter@novahire.demo", Role.RECRUITER);
        ensureUser("Vikram Mehta", "admin@novahire.demo", Role.ADMIN);

        if (candidateProfileRepository.findByUserId(seeker.getId()).isEmpty()) {
            JobSeekerProfile cp = new JobSeekerProfile();
            cp.setUser(seeker);
            cp.setHeadline("Java Full Stack Developer");
            cp.setLocation("Bengaluru, India");
            cp.setExperienceYears(2);
            cp.setSkills(List.of("Java", "SQL", "HTML", "CSS", "JavaScript", "Spring Boot", "React"));
            cp.setResumeSummary("Built web applications with Java, Spring Boot, SQL, HTML, CSS, and JavaScript.");
            cp.setPortfolioUrl("https://github.com/aarav-dev");
            candidateProfileRepository.save(cp);
        }

        if (recruiterProfileRepository.findByUserId(recruiter.getId()).isEmpty()) {
            RecruiterProfile rp = new RecruiterProfile();
            rp.setUser(recruiter);
            rp.setCompanyName("TCS");
            rp.setCompanyWebsite("https://demo.novahire.local/companies");
            rp.setDesignation("Senior Technical Recruiter");
            rp.setLocation("Bengaluru, India");
            rp.setAboutCompany("Demo recruiter account managing sample listings across partner enterprises.");
            rp.setVerified(true);
            recruiterProfileRepository.save(rp);
        }

        Map<String, Company> companies = seedCompanies();
        List<Job> seededJobs = seedAllTwentyCategories(recruiter, companies);

        if (resumeRepository.findByCandidateIdOrderByUploadedAtDesc(seeker.getId()).isEmpty()
                && !seededJobs.isEmpty()) {
            Resume resume = new Resume();
            resume.setCandidate(seeker);
            resume.setFileName("Aarav_Sharma_Demo_Resume.pdf");
            resume.setContentType("application/pdf");
            resume.setFileSizeBytes(145000L);
            resume.setExtractedText("Aarav Sharma — Java, SQL, HTML, CSS, JavaScript, Spring Boot, React");
            resume.setParsedSkills(List.of("Java", "SQL", "HTML", "CSS", "JavaScript", "Spring Boot", "React"));
            resume.setAiScore(91);
            resume = resumeRepository.save(resume);

            Job firstJob = seededJobs.get(0);
            if (!applicationRepository.existsByJobIdAndApplicantId(firstJob.getId(), seeker.getId())) {
                JobApplication app = new JobApplication();
                app.setJob(firstJob);
                app.setApplicant(seeker);
                app.setResume(resume);
                app.setResumeFileName(resume.getFileName());
                app.setCoverLetter("Sample application demonstrating Java, SQL, and Spring Boot alignment.");
                app.setExpectedSalary("₹12,00,000");
                app.setMatchScore(91);
                app.setStatus(ApplicationStatus.SHORTLISTED);
                applicationRepository.save(app);
            }
        }
    }

    private User ensureUser(String name, String email, Role role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setFullName(name);
            u.setEmail(email);
            u.setPasswordHash(passwordEncoder.encode(seedUserPassword));
            u.setRole(role);
            return userRepository.save(u);
        });
    }

    private Map<String, Company> seedCompanies() {
        List<String[]> defs = List.of(
                new String[]{"TCS", "TCS", "IT Services & Consulting", "Mumbai, India"},
                new String[]{"Infosys", "INF", "Digital Services & Consulting", "Bengaluru, India"},
                new String[]{"Wipro", "WIP", "Technology & Consulting", "Bengaluru, India"},
                new String[]{"Accenture", "ACN", "Global Professional Services", "Bengaluru, India"},
                new String[]{"Capgemini", "CAP", "IT & Engineering", "Pune, India"},
                new String[]{"Cognizant", "CTS", "Digital Engineering", "Chennai, India"},
                new String[]{"IBM", "IBM", "Enterprise Cloud & AI", "Bengaluru, India"},
                new String[]{"Deloitte", "DEL", "Advisory & Technology", "Hyderabad, India"},
                new String[]{"Amazon", "AMZ", "Cloud & E-Commerce", "Hyderabad, India"},
                new String[]{"Google", "GOO", "Cloud & AI Platforms", "Bengaluru, India"},
                new String[]{"Microsoft", "MSF", "Cloud & Enterprise Software", "Hyderabad, India"},
                new String[]{"HCLTech", "HCL", "Engineering & R&D", "Noida, India"},
                new String[]{"Tech Mahindra", "TMH", "Connected Solutions", "Pune, India"},
                new String[]{"Oracle", "ORC", "Enterprise Database & Cloud", "Bengaluru, India"},
                new String[]{"Flipkart", "FLK", "E-Commerce Engineering", "Bengaluru, India"}
        );

        Map<String, Company> map = new LinkedHashMap<>();
        for (String[] d : defs) {
            Company c = companyRepository.findByNameIgnoreCase(d[0]).orElseGet(() -> {
                Company entity = new Company();
                entity.setName(d[0]);
                entity.setShortCode(d[1]);
                entity.setIndustry(d[2]);
                entity.setHeadquarters(d[3]);
                entity.setDemoData(true);
                return companyRepository.save(entity);
            });
            map.put(d[0], c);
        }
        return map;
    }

    private List<Job> seedAllTwentyCategories(User recruiter, Map<String, Company> companies) {
        record DemoJobSpec(
                String title,
                String company,
                String category,
                String location,
                String workMode,
                String jobType,
                String experience,
                int minSal,
                int maxSal,
                String salDisplay,
                List<String> skills,
                String summary,
                String approval
        ) {}

        List<DemoJobSpec> specs = List.of(
                new DemoJobSpec("Java Developer (Spring Boot & SQL)", "TCS", "Java Developer",
                        "Bengaluru, India", "Hybrid", "Full-time", "1-3 Years", 700000, 1200000,
                        "₹7L – ₹12L / yr", List.of("Java", "Spring Boot", "SQL", "REST APIs", "Git"),
                        "DEMO DATA: Build enterprise Java microservices and SQL data layers.", "APPROVED"),
                new DemoJobSpec("Python Developer (FastAPI & Data)", "Infosys", "Python Developer",
                        "Pune, India", "Hybrid", "Full-time", "1-3 Years", 650000, 1150000,
                        "₹6.5L – ₹11.5L / yr", List.of("Python", "Django", "FastAPI", "SQL", "Docker"),
                        "DEMO DATA: Develop backend automation APIs and data processing jobs in Python.", "APPROVED"),
                new DemoJobSpec("Junior Full Stack Developer", "Wipro", "Full Stack Developer",
                        "Hyderabad, India", "Hybrid", "Full-time", "Fresher (0-1 Years)", 500000, 850000,
                        "₹5L – ₹8.5L / yr", List.of("Java", "HTML", "CSS", "JavaScript", "React", "SQL"),
                        "DEMO DATA: Build responsive web screens and Spring Boot REST endpoints.", "APPROVED"),
                new DemoJobSpec("Frontend Developer (React.js)", "Flipkart", "Frontend Developer",
                        "Bengaluru, India", "Hybrid", "Full-time", "1-3 Years", 1000000, 1700000,
                        "₹10L – ₹17L / yr", List.of("React", "JavaScript", "HTML", "CSS", "TypeScript"),
                        "DEMO DATA: Build fast e-commerce checkout and catalog experiences in React.", "APPROVED"),
                new DemoJobSpec("Backend Developer (Java & PostgreSQL)", "Amazon", "Backend Developer",
                        "Hyderabad, India", "On-site", "Full-time", "2-5 Years", 1800000, 2800000,
                        "₹18L – ₹28L / yr", List.of("Java", "Spring Boot", "PostgreSQL", "SQL", "AWS", "Kafka"),
                        "DEMO DATA: Scale distributed fulfillment APIs and relational database schemas.", "APPROVED"),
                new DemoJobSpec("Software Engineer (Core Systems)", "Google", "Software Engineer",
                        "Bengaluru, India", "Hybrid", "Full-time", "1-3 Years", 2000000, 3200000,
                        "₹20L – ₹32L / yr", List.of("Java", "Python", "Data Structures", "SQL", "Distributed Systems"),
                        "DEMO DATA: Design reliable backend services and developer productivity tools.", "APPROVED"),
                new DemoJobSpec("Data Analyst (SQL & Power BI)", "Accenture", "Data Analyst",
                        "Mumbai, India", "Hybrid", "Full-time", "1-3 Years", 600000, 1000000,
                        "₹6L – ₹10L / yr", List.of("SQL", "Excel", "Power BI", "Python", "Data Visualization"),
                        "DEMO DATA: Analyze business KPIs and deliver executive dashboards.", "APPROVED"),
                new DemoJobSpec("Data Scientist (ML & NLP)", "IBM", "Data Scientist",
                        "Bengaluru, India", "Hybrid", "Full-time", "2-5 Years", 1500000, 2400000,
                        "₹15L – ₹24L / yr", List.of("Python", "Machine Learning", "Pandas", "Scikit-learn", "SQL"),
                        "DEMO DATA: Build predictive scoring and NLP classification models.", "APPROVED"),
                new DemoJobSpec("Software Tester (Manual & API)", "Cognizant", "Software Tester",
                        "Chennai, India", "On-site", "Full-time", "Fresher (0-1 Years)", 400000, 700000,
                        "₹4L – ₹7L / yr", List.of("Manual Testing", "Postman", "SQL", "JIRA", "Test Cases"),
                        "DEMO DATA: Execute regression suites and validate REST API contracts.", "APPROVED"),
                new DemoJobSpec("QA Engineer (Selenium & Java)", "Capgemini", "QA Engineer",
                        "Pune, India", "Hybrid", "Full-time", "1-3 Years", 650000, 1100000,
                        "₹6.5L – ₹11L / yr", List.of("Selenium", "Java", "TestNG", "REST Assured", "CI/CD"),
                        "DEMO DATA: Automate end-to-end UI and API test frameworks.", "APPROVED"),
                new DemoJobSpec("UI/UX Designer (Product & Design Systems)", "Microsoft", "UI/UX Designer",
                        "Hyderabad, India", "Hybrid", "Full-time", "1-3 Years", 1200000, 2000000,
                        "₹12L – ₹20L / yr", List.of("Figma", "Wireframing", "Prototyping", "User Research", "Design Systems"),
                        "DEMO DATA: Craft accessible interfaces and interactive prototypes.", "APPROVED"),
                new DemoJobSpec("Cloud Engineer (AWS & Kubernetes)", "Deloitte", "Cloud Engineer",
                        "Hyderabad, India", "Remote", "Full-time", "2-5 Years", 1300000, 2100000,
                        "₹13L – ₹21L / yr", List.of("AWS", "Docker", "Kubernetes", "Terraform", "Linux"),
                        "DEMO DATA: Architect resilient multi-region cloud environments.", "APPROVED"),
                new DemoJobSpec("DevOps Engineer (CI/CD & Docker)", "HCLTech", "DevOps Engineer",
                        "Noida, India", "Hybrid", "Full-time", "2-5 Years", 1000000, 1600000,
                        "₹10L – ₹16L / yr", List.of("Docker", "Kubernetes", "Jenkins", "GitHub Actions", "Linux"),
                        "DEMO DATA: Automate build, containerization, and zero-downtime release pipelines.", "APPROVED"),
                new DemoJobSpec("Business Analyst (Agile & SQL)", "Deloitte", "Business Analyst",
                        "Gurugram, India", "Hybrid", "Full-time", "1-3 Years", 800000, 1300000,
                        "₹8L – ₹13L / yr", List.of("SQL", "JIRA", "Requirement Gathering", "Excel", "Agile"),
                        "DEMO DATA: Translate stakeholder goals into clear product user stories.", "APPROVED"),
                new DemoJobSpec("HR Executive (Talent Acquisition)", "Tech Mahindra", "HR Executive",
                        "Pune, India", "On-site", "Full-time", "Fresher (0-1 Years)", 380000, 620000,
                        "₹3.8L – ₹6.2L / yr", List.of("Recruitment", "Screening", "Onboarding", "HRIS", "Communication"),
                        "DEMO DATA: Coordinate campus hiring, candidate screening, and onboarding.", "APPROVED"),
                new DemoJobSpec("Digital Marketing Executive (SEO & Ads)", "Accenture", "Digital Marketing Executive",
                        "Mumbai, India", "Remote", "Part-time", "Fresher (0-1 Years)", 320000, 540000,
                        "₹3.2L – ₹5.4L / yr", List.of("SEO", "Google Analytics", "Content Marketing", "Social Media", "SEM"),
                        "DEMO DATA: Drive organic search growth and campaign attribution.", "APPROVED"),
                new DemoJobSpec("Cybersecurity Analyst (SOC & SIEM)", "IBM", "Cybersecurity Analyst",
                        "Bengaluru, India", "On-site", "Full-time", "1-3 Years", 900000, 1500000,
                        "₹9L – ₹15L / yr", List.of("Network Security", "SIEM", "OWASP", "Linux", "Incident Response"),
                        "DEMO DATA: Monitor security alerts and perform vulnerability assessments.", "APPROVED"),
                new DemoJobSpec("Technical Support Engineer (Cloud & SQL)", "Oracle", "Technical Support Engineer",
                        "Bengaluru, India", "Hybrid", "Full-time", "0-2 Years", 550000, 900000,
                        "₹5.5L – ₹9L / yr", List.of("SQL", "Linux", "Troubleshooting", "REST APIs", "Customer Support"),
                        "DEMO DATA: Diagnose enterprise database and API support tickets.", "APPROVED"),
                new DemoJobSpec("Android Developer (Kotlin & Jetpack)", "Flipkart", "Android Developer",
                        "Bengaluru, India", "Hybrid", "Full-time", "1-3 Years", 1100000, 1800000,
                        "₹11L – ₹18L / yr", List.of("Kotlin", "Android", "Jetpack Compose", "REST APIs", "Git"),
                        "DEMO DATA: Build smooth mobile shopping experiences for millions of users.", "APPROVED"),
                new DemoJobSpec("Web Developer Intern (HTML, CSS & JS)", "TCS", "Web Developer",
                        "Remote", "Remote", "Internship", "Fresher (0-1 Years)", 240000, 420000,
                        "₹2.4L – ₹4.2L / yr", List.of("HTML", "CSS", "JavaScript", "React", "Git"),
                        "DEMO DATA: Build responsive landing pages and internal portal modules.", "PENDING_REVIEW")
        );

        for (DemoJobSpec spec : specs) {
            if (!jobRepository.existsByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                    spec.title(), spec.company(), spec.location())) {
                Job job = new Job();
                job.setRecruiter(recruiter);
                job.setCompany(companies.get(spec.company()));
                job.setTitle(spec.title());
                job.setCompanyName(spec.company());
                job.setCategory(spec.category());
                job.setLocation(spec.location());
                job.setWorkMode(spec.workMode());
                job.setJobType(spec.jobType());
                job.setExperienceLevel(spec.experience());
                job.setSalaryMin(spec.minSal());
                job.setSalaryMax(spec.maxSal());
                job.setSalaryDisplay(spec.salDisplay());
                job.setSkills(spec.skills());
                job.setSummary(spec.summary());
                job.setDescription(spec.summary() + " Note: Sample DEMO DATA listing for portfolio & development testing.");
                job.setStatus(JobStatus.ACTIVE);
                job.setApprovalStatus(spec.approval());
                job.setDemoData(true);
                jobRepository.save(job);
            }
        }

        return jobRepository.findByStatusAndApprovalStatusNotOrderByPostedAtDesc(
                JobStatus.ACTIVE, "FLAGGED");
    }
}
