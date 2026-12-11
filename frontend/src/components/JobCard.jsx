import React from 'react';
import { Link } from 'react-router-dom';
import {
  Bookmark,
  Briefcase,
  Clock,
  MapPin,
  Sparkles,
  ArrowRight,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { calculateSkillMatch } from '../utils/resumeAnalyzer';
import './JobCard.css';

export default function JobCard({ job }) {
  const { currentUser, savedJobIds, toggleSaveJob } = usePortal();
  const isSaved = savedJobIds.includes(job.id);

  const userSkills =
    currentUser?.skills?.length > 0
      ? currentUser.skills
      : ['Java', 'Spring Boot', 'React', 'SQL'];
  const matchScore = calculateSkillMatch(userSkills, job.skills);

  return (
    <article className="job-card card card-hover animate-fade-up">
      <div className="job-card-header">
        <div className="job-company-wrap">
          <div className="company-avatar">{job.companyCode || 'AI'}</div>
          <div>
            <h3 className="job-title">
              <Link to={`/jobs/${job.id}`}>{job.title}</Link>
            </h3>
            <p className="job-company-name">
              {job.company}
              {job.category && <span className="sample-pill">{job.category}</span>}
              {job.isSample && (
                <span
                  className="sample-pill"
                  style={{ background: '#eff6ff', color: '#1d4ed8', borderColor: '#bfdbfe' }}
                  title="Sample development listing — not a real vacancy"
                >
                  DEMO DATA
                </span>
              )}
            </p>
          </div>
        </div>

        <button
          type="button"
          className={`bookmark-btn ${isSaved ? 'saved' : ''}`}
          onClick={() => toggleSaveJob(job.id)}
          aria-label={isSaved ? 'Remove from saved jobs' : 'Save job'}
          title={isSaved ? 'Saved' : 'Save job'}
        >
          <Bookmark size={18} fill={isSaved ? 'currentColor' : 'none'} />
        </button>
      </div>

      <p className="job-summary">{job.summary}</p>

      <div className="job-meta-row">
        <span>
          <MapPin size={15} /> {job.location} ({job.workMode})
        </span>
        <span>
          <Briefcase size={15} /> {job.jobType} • {job.experienceLevel}
        </span>
        <span>
          <Clock size={15} /> {job.postedAt}
        </span>
      </div>

      <div className="job-skills">
        {(job.skills || []).slice(0, 4).map((skill) => (
          <span key={skill} className="chip">
            {skill}
          </span>
        ))}
        {(job.skills || []).length > 4 && (
          <span className="chip">+{job.skills.length - 4} more</span>
        )}
      </div>

      <div className="job-card-footer">
        <div className="job-salary-match">
          <strong className="job-salary">{job.salaryDisplay}</strong>
          <span className="ai-match-pill" title="Skill overlap score (not a hiring guarantee)">
            <Sparkles size={13} /> {matchScore}% Skill Match
          </span>
        </div>

        <div className="job-card-actions">
          <Link to={`/jobs/${job.id}`} className="btn btn-secondary btn-sm">
            Details
          </Link>
          <Link to={`/jobs/${job.id}/apply`} className="btn btn-primary btn-sm">
            Apply <ArrowRight size={14} />
          </Link>
        </div>
      </div>
    </article>
  );
}
