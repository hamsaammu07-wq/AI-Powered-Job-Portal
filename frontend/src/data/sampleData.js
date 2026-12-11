// ============================================================================
// DEMO & REFERENCE DATA (Clearly labeled as DEMO DATA)
// ============================================================================

export const JOB_CATEGORIES = [
  'Java Developer',
  'Python Developer',
  'Full Stack Developer',
  'Frontend Developer',
  'Backend Developer',
  'Software Engineer',
  'Data Analyst',
  'Data Scientist',
  'Software Tester',
  'QA Engineer',
  'UI/UX Designer',
  'Cloud Engineer',
  'DevOps Engineer',
  'Business Analyst',
  'HR Executive',
  'Digital Marketing Executive',
  'Cybersecurity Analyst',
  'Technical Support Engineer',
  'Android Developer',
  'Web Developer',
];

export const TOP_COMPANIES = [
  { name: 'TCS', shortCode: 'TCS' },
  { name: 'Infosys', shortCode: 'INF' },
  { name: 'Wipro', shortCode: 'WIP' },
  { name: 'Accenture', shortCode: 'ACN' },
  { name: 'Capgemini', shortCode: 'CAP' },
  { name: 'Cognizant', shortCode: 'CTS' },
  { name: 'IBM', shortCode: 'IBM' },
  { name: 'Deloitte', shortCode: 'DEL' },
  { name: 'Amazon', shortCode: 'AMZ' },
  { name: 'Google', shortCode: 'GOO' },
  { name: 'Microsoft', shortCode: 'MSF' },
  { name: 'HCLTech', shortCode: 'HCL' },
  { name: 'Tech Mahindra', shortCode: 'TMH' },
  { name: 'Oracle', shortCode: 'ORC' },
  { name: 'Flipkart', shortCode: 'FLK' },
];

export const SAMPLE_USERS = [
  {
    id: 'sample-user-1',
    name: 'Aarav Sharma',
    email: 'seeker@novahire.demo',
    role: 'JOB_SEEKER',
    title: 'Java Full Stack Developer',
    location: 'Bengaluru, India',
    skills: ['Java', 'SQL', 'HTML', 'CSS', 'JavaScript', 'Spring Boot', 'React'],
    status: 'ACTIVE',
    isSample: true,
  },
  {
    id: 'sample-user-2',
    name: 'Priya Nair',
    email: 'recruiter@novahire.demo',
    role: 'RECRUITER',
    company: 'TCS',
    title: 'Senior Technical Recruiter',
    location: 'Bengaluru, India',
    status: 'ACTIVE',
    isSample: true,
  },
  {
    id: 'sample-user-3',
    name: 'Vikram Mehta',
    email: 'admin@novahire.demo',
    role: 'ADMIN',
    title: 'Platform Administrator',
    location: 'Remote',
    status: 'ACTIVE',
    isSample: true,
  },
];

export const SAMPLE_JOBS = [
  {
    id: '1',
    title: 'Java Developer (Spring Boot & SQL)',
    company: 'TCS',
    companyCode: 'TCS',
    category: 'Java Developer',
    location: 'Bengaluru, India',
    workMode: 'Hybrid',
    jobType: 'Full-time',
    experienceLevel: '1-3 Years',
    salaryMin: 700000,
    salaryMax: 1200000,
    salaryDisplay: '₹7L – ₹12L / yr',
    postedAt: '2026-12-10',
    status: 'ACTIVE',
    approvalStatus: 'APPROVED',
    isSample: true,
    skills: ['Java', 'Spring Boot', 'SQL', 'REST APIs', 'Git'],
    summary: 'DEMO DATA: Build enterprise Java microservices and SQL data layers.',
    description: 'DEMO DATA: Sample development job listing for TCS.',
  },
  {
    id: '2',
    title: 'Python Developer (FastAPI & Data)',
    company: 'Infosys',
    companyCode: 'INF',
    category: 'Python Developer',
    location: 'Pune, India',
    workMode: 'Hybrid',
    jobType: 'Full-time',
    experienceLevel: '1-3 Years',
    salaryMin: 650000,
    salaryMax: 1150000,
    salaryDisplay: '₹6.5L – ₹11.5L / yr',
    postedAt: '2026-12-10',
    status: 'ACTIVE',
    approvalStatus: 'APPROVED',
    isSample: true,
    skills: ['Python', 'Django', 'FastAPI', 'SQL', 'Docker'],
    summary: 'DEMO DATA: Develop backend automation APIs and data processing jobs in Python.',
    description: 'DEMO DATA: Sample development job listing for Infosys.',
  },
];

export const SAMPLE_APPLICATIONS = [];

export const SAMPLE_RESUME_TEXT = `Aarav Sharma
Bengaluru, India | seeker@novahire.demo | github.com/aarav-dev

SUMMARY
Motivated Java Developer with experience building REST APIs and responsive web apps using Java, SQL, HTML, CSS, JavaScript, Spring Boot, and React.

SKILLS
Java, SQL, PostgreSQL, HTML, CSS, JavaScript, React, Spring Boot, Git

EDUCATION
B.Tech in Computer Science and Engineering — NIT Bengaluru (2024)

EXPERIENCE
Software Developer Intern — Wipro (2024 - Present)
- Built REST APIs with Java and SQL, improving query speed by 28%.
- Designed responsive web interfaces using HTML, CSS, and JavaScript.

PROJECTS
AI-Powered Job Portal
- Built a full stack web portal using Java, Spring Boot, React, and PostgreSQL.

CERTIFICATIONS
Oracle Certified Associate, Java SE Programmer`;

export const SAMPLE_RESUME_PRESETS = [
  {
    id: 'java-dev',
    label: 'Java & Web Sample Resume',
    role: 'Java Developer',
    text: SAMPLE_RESUME_TEXT,
  },
  {
    id: 'data-analyst',
    label: 'Data Analyst & Python Sample Resume',
    role: 'Data Analyst',
    text: `Meera Krishnan
Hyderabad, India | meera@example.demo | linkedin.com/in/meera-data

SKILLS
Python, SQL, Excel, Power BI, Tableau, Pandas

EDUCATION
B.Sc in Data Science — Osmania University (2024)

EXPERIENCE
Data Analyst Intern — Deloitte (2024 - Present)
- Created automated Power BI and SQL dashboards reducing reporting time by 35%.

PROJECTS
Sales Forecasting & Customer Churn Dashboard using Python, Pandas, and SQL

CERTIFICATIONS
Microsoft Certified: Power BI Data Analyst Associate`,
  },
  {
    id: 'frontend-ui',
    label: 'Frontend & UI/UX Sample Resume',
    role: 'Frontend Developer',
    text: `Rohan Kulkarni
Pune, India | rohan@example.demo | github.com/rohan-ui

SKILLS
HTML, CSS, JavaScript, React, TypeScript, Figma, Git

EDUCATION
BCA in Computer Applications — Pune University (2024)

EXPERIENCE
Frontend Intern — Flipkart (2024 - Present)
- Built reusable React UI components and responsive product pages.

PROJECTS
Design System & Interactive Job Search UI built with Figma, React, HTML, and CSS

CERTIFICATIONS
Meta Front-End Developer Certificate (Coursera)`,
  },
];

export const ROLE_TEMPLATES = JOB_CATEGORIES.map((cat) => ({
  id: cat,
  label: cat,
}));

export const MICROSERVICES_PREVIEW = [
  { name: 'API Gateway (Spring Cloud)', port: '8080', status: 'Ready' },
  { name: 'Auth Service', port: '8081', status: 'Ready' },
  { name: 'User Service', port: '8082', status: 'Ready' },
  { name: 'Job Service', port: '8083', status: 'Ready' },
  { name: 'Application Service', port: '8084', status: 'Ready' },
  { name: 'Notification Service (Kafka)', port: '8085', status: 'Ready' },
  { name: 'AI Service', port: '8086', status: 'Ready' },
];
