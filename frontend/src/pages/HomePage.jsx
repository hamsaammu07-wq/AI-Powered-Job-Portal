import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Briefcase,
  Building2,
  CheckCircle2,
  Cpu,
  FileSearch,
  Layers,
  LogIn,
  MapPin,
  Search,
  ShieldCheck,
  Sparkles,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { getHomePathForRole } from '../components/ProtectedRoute';
import { JOB_CATEGORIES, TOP_COMPANIES } from '../data/sampleData';
import JobCard from '../components/JobCard';
import MatchScoreGauge from '../components/MatchScoreGauge';
import SampleDataBanner from '../components/SampleDataBanner';
import './HomePage.css';

const QUICK_SEARCH_ROLES = [
  'Java Developer',
  'Full Stack Developer',
  'Data Analyst',
  'Cloud Engineer',
];

export default function HomePage() {
  const { jobs, jobMetadata, currentUser } = usePortal();
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState('');
  const [locationQuery, setLocationQuery] = useState('');

  const activeJobs = jobs.filter(
    (job) => job.status === 'ACTIVE' && job.approvalStatus !== 'FLAGGED'
  );
  const featuredJobs = activeJobs.slice(0, 6);

  const categoriesList =
    jobMetadata?.categories?.length > 0
      ? jobMetadata.categories
      : JOB_CATEGORIES.map((name) => ({
          name,
          count: activeJobs.filter((j) => j.category === name).length,
        }));

  const companiesList =
    jobMetadata?.companies?.length > 0
      ? jobMetadata.companies
      : TOP_COMPANIES.map((c) => ({
          ...c,
          count: activeJobs.filter((j) => j.company === c.name).length,
        }));

  const handleHeroSearch = (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (keyword.trim()) params.set('q', keyword.trim());
    if (locationQuery.trim()) params.set('loc', locationQuery.trim());
    const qs = params.toString();
    navigate(qs ? `/jobs?${qs}` : '/jobs');
  };

  return (
    <div className="home-page">
      {/* 1. HERO & QUICK SEARCH */}
      <section className="hero-section">
        <div className="hero-glow-orb hero-orb-1" />
        <div className="hero-glow-orb hero-orb-2" />

        <div className="container hero-grid">
          <div className="hero-copy animate-fade-up">
            <span className="hero-badge">
              <Sparkles size={15} /> AI-Powered Career & Hiring Platform
            </span>
            <h1>
              Smart Hiring & Career Growth with{' '}
              <span className="hero-highlight">NovaHire AI</span>
            </h1>
            <p className="hero-subtitle">
              Browse 20+ engineering & tech job categories across top enterprises, run PDF resume
              analysis with skill gap insights, and collaborate across Job Seeker, Recruiter, and
              Admin dashboards.
            </p>

            <form onSubmit={handleHeroSearch} className="hero-search-box">
              <div className="hero-input-wrap">
                <Search size={18} />
                <input
                  type="text"
                  placeholder="Job title, skill, or company (e.g. Java, TCS)"
                  value={keyword}
                  onChange={(e) => setKeyword(e.target.value)}
                  aria-label="Search keyword"
                />
              </div>
              <div className="hero-input-wrap">
                <MapPin size={18} />
                <input
                  type="text"
                  placeholder="Location (e.g. Bengaluru, Remote)"
                  value={locationQuery}
                  onChange={(e) => setLocationQuery(e.target.value)}
                  aria-label="Search location"
                />
              </div>
              <button type="submit" className="btn btn-glow">
                Search Jobs <ArrowRight size={16} />
              </button>
            </form>

            <div className="hero-quick-links">
              <span>Popular:</span>
              {QUICK_SEARCH_ROLES.map((role) => (
                <button
                  key={role}
                  type="button"
                  className="hero-tag-btn"
                  onClick={() => navigate(`/jobs?category=${encodeURIComponent(role)}`)}
                >
                  {role}
                </button>
              ))}
            </div>

            <div className="landing-cta-group" style={{ marginTop: '20px' }}>
              <Link to="/jobs" className="btn btn-glow">
                <Search size={17} /> Browse All Jobs ({activeJobs.length})
              </Link>
              <Link to="/resume-analyzer" className="btn btn-outline-light">
                <FileSearch size={17} /> AI Resume Analyzer
              </Link>
              {!currentUser ? (
                <>
                  <Link to="/login" className="btn btn-outline-light">
                    <LogIn size={17} /> Login
                  </Link>
                  <Link to="/register" className="btn btn-outline-light">
                    <UserPlus size={17} /> Register
                  </Link>
                </>
              ) : (
                <Link to={getHomePathForRole(currentUser.role)} className="btn btn-outline-light">
                  Open Dashboard <ArrowRight size={16} />
                </Link>
              )}
            </div>
          </div>

          <div className="hero-ai-card card-navy animate-fade-up">
            <div className="hero-ai-header">
              <div>
                <span className="chip chip-navy">AI Career Matching</span>
                <h3>Built for Full Stack Talent</h3>
              </div>
              <MatchScoreGauge score={92} label="AI Fit" size={112} />
            </div>

            <div className="hero-ai-metrics">
              <div className="ai-metric-row">
                <CheckCircle2 size={16} className="icon-cyan" />
                <span>20 Job Categories & 15 Top Companies with multi-filter search</span>
              </div>
              <div className="ai-metric-row">
                <Cpu size={16} className="icon-cyan" />
                <span>Apache PDFBox Resume Analyzer, Skill Gap & Job Recommendations</span>
              </div>
              <div className="ai-metric-row">
                <ShieldCheck size={16} className="icon-cyan" />
                <span>Java 21 Spring Boot, JWT Auth, PostgreSQL & Spring Cloud Kafka</span>
              </div>
            </div>

            <div className="hero-ai-actions">
              <Link to="/resume-analyzer" className="btn btn-glow btn-sm">
                Analyze Resume <ArrowRight size={15} />
              </Link>
              <Link to="/candidate/recommendations" className="btn btn-outline-light btn-sm">
                Recommended Jobs
              </Link>
            </div>
          </div>
        </div>
      </section>

      {/* 2. FEATURED JOBS SECTION */}
      <section className="section">
        <div className="container">
          <SampleDataBanner />

          <div className="home-section-head">
            <div>
              <h2>Featured Opportunities</h2>
              <p>
                Explore active software, data, cloud, QA, and business openings across top teams.
              </p>
            </div>
            <Link to="/jobs" className="btn btn-primary btn-sm">
              Browse All {activeJobs.length} Jobs <ArrowRight size={15} />
            </Link>
          </div>

          <div className="grid-3">
            {featuredJobs.map((job) => (
              <JobCard key={job.id} job={job} />
            ))}
          </div>
        </div>
      </section>

      {/* 3. BROWSE BY 20 JOB CATEGORIES */}
      <section className="section home-categories-section">
        <div className="container">
          <div className="home-section-head">
            <div>
              <h2>
                <Layers size={22} /> Browse by 20 Job Categories
              </h2>
              <p>Jump straight into roles tailored to your engineering or functional track.</p>
            </div>
            <Link to="/jobs" className="btn btn-secondary btn-sm">
              Open Full Job Filter <ArrowRight size={15} />
            </Link>
          </div>

          <div className="home-categories-grid">
            {categoriesList.map((cat) => (
              <Link
                key={cat.name}
                to={`/jobs?category=${encodeURIComponent(cat.name)}`}
                className="home-category-card card card-hover"
              >
                <span className="home-category-name">{cat.name}</span>
                <span className="home-category-count">{cat.count} open</span>
              </Link>
            ))}
          </div>
        </div>
      </section>

      {/* 4. TOP 15 COMPANIES */}
      <section className="section">
        <div className="container">
          <div className="home-section-head">
            <div>
              <h2>
                <Building2 size={22} /> Top Companies{' '}
                <span className="demo-inline-badge">DEMO DATA</span>
              </h2>
              <p>
                Filter demo and backend-seeded listings across 15 leading technology employers.
              </p>
            </div>
            <Link to="/jobs" className="btn btn-secondary btn-sm">
              View All Companies <ArrowRight size={15} />
            </Link>
          </div>

          <div className="home-companies-grid">
            {companiesList.map((comp) => (
              <Link
                key={comp.name}
                to={`/jobs?company=${encodeURIComponent(comp.name)}`}
                className="home-company-card card card-hover"
              >
                <span className="home-company-badge">{comp.shortCode}</span>
                <div>
                  <strong>{comp.name}</strong>
                  <small>{comp.count} open role{comp.count === 1 ? '' : 's'}</small>
                </div>
              </Link>
            ))}
          </div>
        </div>
      </section>

      {/* 5. ROLE WORKSPACES & DASHBOARDS */}
      <section className="section role-section">
        <div className="container">
          <div className="home-section-head">
            <div>
              <h2>Complete Role-Based Workspaces</h2>
              <p>
                Dedicated JWT-protected portals for Job Seekers, Recruiters, and Platform Admins.
              </p>
            </div>
          </div>

          <div className="grid-3">
            <div className="role-card card card-hover">
              <div className="role-icon-circle">
                <UserCheck size={22} />
              </div>
              <h3>Job Seeker Portal</h3>
              <p>
                Manage your Candidate Profile, track My Applications, run PDF Resume Analysis, and
                inspect AI Recommended Jobs with skill match scores.
              </p>
              <div className="role-links-stack">
                <Link to="/candidate-dashboard" className="role-link">
                  Candidate Dashboard <ArrowRight size={15} />
                </Link>
                <Link to="/resume-analyzer" className="role-link">
                  AI Resume & Skill Gap Analyzer <ArrowRight size={15} />
                </Link>
                <Link to="/candidate/applications" className="role-link">
                  My Applications & Profile <ArrowRight size={15} />
                </Link>
              </div>
            </div>

            <div className="role-card card card-hover">
              <div className="role-icon-circle">
                <Briefcase size={22} />
              </div>
              <h3>Recruiter Portal</h3>
              <p>
                Publish new openings across 20 categories, manage job status, review candidate
                matches, and update hiring pipeline stages.
              </p>
              <div className="role-links-stack">
                <Link to="/recruiter-dashboard" className="role-link">
                  Recruiter Dashboard <ArrowRight size={15} />
                </Link>
                <Link to="/recruiter/post-job" className="role-link">
                  Post a New Job <ArrowRight size={15} />
                </Link>
                <Link to="/recruiter/applications" className="role-link">
                  Manage Applications <ArrowRight size={15} />
                </Link>
              </div>
            </div>

            <div className="role-card card card-hover">
              <div className="role-icon-circle">
                <ShieldCheck size={22} />
              </div>
              <h3>Admin Governance</h3>
              <p>
                Oversee registered users, moderate pending job listings, and monitor the Spring
                Cloud & Apache Kafka microservices topology.
              </p>
              <div className="role-links-stack">
                <Link to="/admin-dashboard" className="role-link">
                  Admin Dashboard <ArrowRight size={15} />
                </Link>
                <Link to="/login" className="role-link">
                  Sign In with Role Account <ArrowRight size={15} />
                </Link>
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
