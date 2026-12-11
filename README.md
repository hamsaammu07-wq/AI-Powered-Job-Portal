# NovaHire AI — AI-Powered Job Portal

## Project Introduction
**NovaHire AI** is a full-stack **Java 21 + Spring Boot + React.js + PostgreSQL + Apache Kafka + Spring Cloud** job portal designed for Job Seekers, Recruiters, and Platform Administrators. It provides role-based dashboards, multi-facet job discovery across 20 career categories and 15 enterprise demo companies, PDF resume parsing with OCR detection, grounded AI resume analysis, skill-overlap job matching, and event-driven microservices.

---

## Project Objectives
- Deliver a clean, responsive **navy-blue and white** job portal with separate sequential pages and protected role-based routes.
- Secure authentication and authorization with **BCrypt password hashing**, stateless **JWT tokens**, and role enforcement (`JOB_SEEKER`, `RECRUITER`, `ADMIN`).
- Provide accurate, grounded **PDF Resume Analysis** using Apache PDFBox + configurable AI APIs without inventing unverified resume facts.
- Connect **frontend**, **Spring Boot REST APIs**, **PostgreSQL**, and **Spring Cloud + Apache Kafka** microservices cleanly.

---

## Technologies Used

### Frontend
- **React.js 18**, **JavaScript (ES6+)**, **HTML5**, **CSS3**
- **React Router DOM v6** with `ProtectedRoute` guards and sequential role navigation
- **Lucide React** icons & **Vite 6**

### Backend & Microservices
- **Java 21 (LTS)** & **Maven 3.9.9**
- **Spring Boot 3.4.1** (`Web`, `Data JPA`, `Security`, `Validation`, `Actuator`)
- **Spring Security + JJWT 0.12.6** (stateless JWT & BCrypt)
- **Spring Cloud 2024.0.0** (API Gateway, Netflix Eureka Discovery Server, Config Server)
- **Apache Kafka (`spring-kafka`)** for asynchronous domain events
- **Apache PDFBox 3.0.3** for PDF text extraction and scanned-PDF OCR detection
- **Configurable AI Provider (`RestClient`)** for Gemini / OpenAI via `AI_API_KEY`, plus a clearly labeled deterministic demo mode

### Database & DevOps
- **PostgreSQL 16** (with separate microservice databases in Docker Compose)
- **Docker** & **Docker Compose** (multi-stage builds + Apache Kafka KRaft)

---

## Features

- **Landing Page & Sequential Auth Flow:** Clean landing page (`/`), dedicated Login (`/login`) with show/hide password and forgot-password recovery, and dedicated Registration (`/register`) for Job Seekers & Recruiters (`Home → Register → Login → Dashboard`).
- **20 Job Categories & 15 Demo Companies:** Covers Java Developer, Python Developer, Full Stack, Frontend, Backend, Software Engineer, Data Analyst, Data Scientist, Software Tester, QA Engineer, UI/UX Designer, Cloud Engineer, DevOps Engineer, Business Analyst, HR Executive, Digital Marketing Executive, Cybersecurity Analyst, Technical Support Engineer, Android Developer, and Web Developer across clearly labeled `DEMO DATA` listings.
- **Advanced Job Search, Filters & Sorting:** Search by title, company, or skills; filter by location, category, company, experience level, salary range, work mode (`Remote`, `Hybrid`, `On-site`), and employment type (`Full-time`, `Part-time`, `Internship`, `Contract`); sort by Latest, Highest Salary, or Most Relevant.
- **Separate Job Seeker Pages:** Candidate Dashboard, Search Jobs, Job Details, Apply for Job, My Applications, Resume Analyzer, AI Job Recommendations, and My Profile.
- **Separate Recruiter Pages:** Recruiter Dashboard (with Hiring Pipeline Snapshot), Post Job, Manage Jobs, View Applications, and My Profile.
- **Admin Dashboard:** User suspension/activation and job moderation (`APPROVED`, `PENDING_REVIEW`, `FLAGGED`).
- **Grounded AI Resume Analyzer:** Extracts skills, education, work experience, projects, and certifications; detects scanned PDFs requiring OCR; validates AI outputs against extracted text; and recommends matching jobs with a transparent skill-overlap disclaimer.
- **Kafka Event Pipeline (Microservices):** Emits `job-created`, `application-submitted`, `application-status-updated`, and `resume-uploaded` events consumed by the Notification Service.

---

## Frontend & Backend Architecture

```text
React Frontend (5173)
  ├── Public:        / , /login , /register , /jobs , /jobs/:id
  ├── Job Seeker:    /candidate-dashboard , /candidate/applications , /resume-analyzer ,
  │                  /candidate/recommendations , /candidate/profile , /jobs/:id/apply
  ├── Recruiter:     /recruiter-dashboard , /recruiter/post-job , /recruiter/manage-jobs ,
  │                  /recruiter/applications , /recruiter/profile
  └── Admin:         /admin-dashboard
        │
        ▼  (JWT Bearer REST APIs)
Spring Boot Backend (8080)  ──OR──  Spring Cloud API Gateway (8080) + Eureka (8761) + Config (8888)
        │                               ├── Auth (8081) / User (8082) / Job (8083)
        ▼                               ├── Application (8084) / AI (8086) / Notification (8085)
PostgreSQL Database (5432)              └── Apache Kafka (9092)
```

---

## Database Details

The Spring Boot backend manages 7 normalized JPA tables (credentials provided strictly via `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables):

| Table | Entity | Purpose & Relationships |
| :--- | :--- | :--- |
| `users` | `User` | Core accounts (`id` PK, `email` unique, BCrypt `password_hash`, `role`, `active`) |
| `candidate_profiles` | `JobSeekerProfile` | 1:1 with `users` (`user_id` FK), headline, location, experience, skills (`candidate_skills`) |
| `recruiter_profiles` | `RecruiterProfile` | 1:1 with `users` (`user_id` FK), company name, website, designation, verification |
| `companies` | `Company` | Company directory (`id` PK, unique `name`, `short_code`, `demo_data`) |
| `jobs` | `Job` | Many:1 to `users` (`recruiter_id` FK) & `companies` (`company_id` FK), unique `(title, company_name, location)` |
| `resumes` | `Resume` | Many:1 to `users` (`candidate_id` FK), file metadata, extracted text, `ai_score`, `resume_parsed_skills` |
| `applications` | `JobApplication` | Many:1 to `jobs`, `users`, and `resumes` with unique `(job_id, applicant_id)` |

---

## Project Folder Structure

```text
AI-Powered-Job-Portal/
├── frontend/                     # React.js + Vite frontend
│   ├── .env.example
│   ├── Dockerfile
│   ├── package.json
│   └── src/
│       ├── api/                  # REST client (apiClient.js)
│       ├── components/           # Navbar, Footer, ProtectedRoute, JobCard, SearchFilterBar, etc.
│       ├── context/              # AuthContext (JWT, profiles, jobs, applications)
│       ├── data/                 # 20 categories, 15 demo companies, sample resume presets
│       ├── pages/                # Separate pages for Home, Auth, Candidate, Recruiter, Admin, Analyzer
│       ├── styles/               # Navy-blue & white theme variables and global CSS
│       └── utils/                # Client-side resume preview helper
│
├── backend/                      # Unified Spring Boot 3.4 + Java 21 REST API
│   ├── .env.example
│   ├── docker-compose.yml
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/novahire/jobportal/
│       │   ├── ai/               # PdfTextExtractorService, ResumeSectionParser, ConfigurableHttpAiProviderClient, AiCareerService
│       │   ├── config/           # SampleDataSeeder (20 categories, 15 companies)
│       │   ├── controller/       # Auth, Profile, Job, Application, Resume, AI, Admin controllers
│       │   ├── dto/              # Validated Java 21 records
│       │   ├── entity/           # JPA entities & relationships
│       │   ├── exception/        # GlobalExceptionHandler & custom exceptions
│       │   ├── repository/       # Spring Data JPA repositories
│       │   ├── security/         # JwtService, JwtAuthenticationFilter, SecurityConfig
│       │   └── service/          # Business logic services
│       └── test/java/com/novahire/jobportal/
│           ├── AiServiceTest.java
│           ├── DatabasePersistenceTest.java
│           └── JobPortalIntegrationTest.java
│
├── microservices/                # Spring Cloud + Apache Kafka Microservices
│   ├── .env.example
│   ├── Dockerfile
│   ├── docker-compose.yml
│   ├── pom.xml
│   ├── postgres-init/            # Creates 6 isolated microservice databases
│   ├── common-events/            # Shared Kafka event records
│   ├── config-server/            # Port 8888
│   ├── discovery-server/         # Port 8761
│   ├── api-gateway/              # Port 8080
│   ├── auth-service/             # Port 8081
│   ├── user-service/             # Port 8082
│   ├── job-service/              # Port 8083
│   ├── application-service/      # Port 8084
│   ├── notification-service/     # Port 8085
│   └── ai-service/               # Port 8086
│
└── docs/screenshots/             # Verified application screenshots
```

---

## Installation Instructions

### Prerequisites
- **Java 21 (JDK 21+)**
- **Node.js 20+** and **npm**
- **PostgreSQL 16** (or **Docker Desktop** for PostgreSQL & Kafka containers)
- **Git**

---

## How to Run the Application

### 1. Start the Backend (`http://localhost:8080`)
#### Option A: With PostgreSQL
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/job_portal"
$env:DB_USERNAME="your_postgres_username"
$env:DB_PASSWORD="your_postgres_password"
$env:AI_API_KEY="your_gemini_or_openai_key"   # optional; or set AI_DEMO_MODE=true

cd backend
mvn spring-boot:run
```

#### Option B: Local Preview Mode (no PostgreSQL installation required)
```powershell
cd backend
mvn package -DskipTests
java -jar target\job-portal-backend-1.0.0.jar --spring.profiles.active=local
```

### 2. Start the React Frontend (`http://localhost:5173`)
```powershell
cd frontend
npm install
npm run dev
```

### 3. Run the Microservices Stack (Docker Compose)
```powershell
cd microservices
copy .env.example .env   # Fill in DB_USERNAME, DB_PASSWORD, JWT_SECRET, AI_API_KEY
docker compose up --build
```

### 4. Run Automated Tests
```powershell
mvn -f backend\pom.xml test
mvn -f microservices\pom.xml test
```

---

## Screenshots

### Portal Overview & Navigation
![NovaHire AI Portal Overview](docs/screenshots/portal-overview.png)

### Interactive Dashboard Verification
![NovaHire AI Dashboard Verification](docs/screenshots/dashboard-e2e.png)
