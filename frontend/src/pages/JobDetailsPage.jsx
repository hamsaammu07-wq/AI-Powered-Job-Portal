import React from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  ArrowRight,
  Bookmark,
  Briefcase,
  Building2,
  CheckCircle2,
  Clock,
  MapPin,
  Sparkles,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { calculateSkillMatch } from '../utils/resumeAnalyzer';
import MatchScoreGauge from '../components/MatchScoreGauge';
import StatusBadge from '../components/StatusBadge';
import './JobDetailsPage.css';

export default function JobDetailsPage() {
  const { id } = useParams();
  const { jobs, currentUser, savedJobIds, toggleSaveJob, applications } = usePortal();

  const job = jobs.find((j) => j.id === id);

  if (!job) {
    return (
      <div className="container section">
        <div className="empty-state card">
          <h2>Job Posting Not Found</h2>
          <p>This job listing may have been removed or the link is invalid.</p>
          <Link to="/jobs" className="btn btn-primary">
            Back to Job Listings
          </Link>
        </div>
      </div>
    );
  }

  const userSkills =
    currentUser?.skills?.length > 0
      ? currentUser.skills
      : ['Java 21', 'Spring Boot', 'React.js', 'PostgreSQL'];
  const matchScore = calculateSkillMatch(userSkills, job.skills);
  const isSaved = savedJobIds.includes(job.id);
  const alreadyApplied = applications.some(
    (app) =>
      app.jobId === job.id &&
      (!currentUser || app.applicantEmail === currentUser.email)
  );

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to="/jobs" className="back-link">
            <ArrowLeft size={16} /> Back to Job Listings
          </Link>

          <div className="details-hero-row">
            <div className="details-hero-main">
              <div className="details-badges">
                <StatusBadge status={job.status} />
                {job.isSample && <span className="chip chip-navy">Sample Listing</span>}
              </div>
              <h1>{job.title}</h1>
              <div className="details-meta-strip">
                <span><Building2 size={16} /> {job.company}</span>
                <span><MapPin size={16} /> {job.location} ({job.workMode})</span>
                <span><Briefcase size={16} /> {job.jobType} • {job.experienceLevel}</span>
                <span><Clock size={16} /> Posted {job.postedAt}</span>
              </div>
            </div>

            <div className="details-hero-actions">
              <button
                type="button"
                className="btn btn-outline-light"
                onClick={() => toggleSaveJob(job.id)}
              >
                <Bookmark size={16} fill={isSaved ? 'currentColor' : 'none'} />
                {isSaved ? 'Saved' : 'Save Job'}
              </button>
              <Link to={`/jobs/${job.id}/apply`} className="btn btn-glow">
                {alreadyApplied ? 'Apply Again' : 'Apply Now'} <ArrowRight size={16} />
              </Link>
            </div>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container details-layout">
          <div className="details-main-col">
            <div className="card details-card">
              <h2>Role Overview</h2>
              <p className="details-paragraph">{job.description}</p>

              <h3>Key Responsibilities</h3>
              <ul className="details-list">
                {(job.responsibilities || []).map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>

              <h3>Requirements</h3>
              <ul className="details-list">
                {(job.requirements || []).map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>

              <h3>Required Tech Stack</h3>
              <div className="details-skills-wrap">
                {job.skills.map((skill) => {
                  const matched = userSkills.some(
                    (s) => s.toLowerCase() === skill.toLowerCase()
                  );
                  return (
                    <span
                      key={skill}
                      className={`chip ${matched ? 'chip-matched' : ''}`}
                    >
                      {matched && <CheckCircle2 size={13} />} {skill}
                    </span>
                  );
                })}
              </div>
            </div>
          </div>

          <aside className="details-side-col">
            <div className="card-navy details-ai-card">
              <div className="details-ai-top">
                <div>
                  <span className="chip chip-navy">
                    <Sparkles size={13} /> AI Fit Breakdown
                  </span>
                  <h3>Your Skill Match</h3>
                </div>
                <MatchScoreGauge score={matchScore} label="Match" size={108} />
              </div>
              <p className="details-ai-note">
                Calculated by comparing your profile skills ({userSkills.slice(0, 3).join(', ')})
                against this role’s {job.skills.length} required skills.
              </p>
              <Link to="/resume-analyzer" className="btn btn-outline-light btn-sm">
                Analyze Resume for This Role
              </Link>
            </div>

            <div className="card details-card">
              <h3>Compensation & Benefits</h3>
              <p className="salary-highlight">{job.salaryDisplay}</p>
              <div className="benefits-list">
                {(job.benefits || ['Flexible Schedule', 'Health Insurance']).map((b) => (
                  <span key={b} className="benefit-pill">
                    <CheckCircle2 size={14} /> {b}
                  </span>
                ))}
              </div>
              <Link
                to={`/jobs/${job.id}/apply`}
                className="btn btn-primary"
                style={{ width: '100%', marginTop: '14px' }}
              >
                Proceed to Application <ArrowRight size={16} />
              </Link>
            </div>
          </aside>
        </div>
      </section>
    </div>
  );
}
