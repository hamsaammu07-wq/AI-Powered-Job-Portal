import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, Cpu, AlertCircle, Sparkles } from 'lucide-react';
import { apiRequest } from '../api/apiClient';
import { usePortal } from '../context/AuthContext';
import { calculateSkillMatch } from '../utils/resumeAnalyzer';
import JobCard from '../components/JobCard';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function CandidateRecommendationsPage() {
  const { currentUser, jobs, token } = usePortal();
  const [useDemoMode, setUseDemoMode] = useState(true);
  const [backendRecs, setBackendRecs] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const userSkills =
    currentUser?.skills?.length > 0
      ? currentUser.skills
      : ['Java', 'SQL', 'HTML', 'CSS', 'JavaScript'];

  const rankedJobs = jobs
    .filter((j) => j.status === 'ACTIVE' && j.approvalStatus !== 'FLAGGED')
    .sort(
      (a, b) =>
        calculateSkillMatch(userSkills, b.skills) -
        calculateSkillMatch(userSkills, a.skills)
    );

  const fetchBackendRecommendations = async () => {
    setError('');
    setLoading(true);
    try {
      const data = await apiRequest(
        `/ai/recommendations?skills=${encodeURIComponent(userSkills.join(','))}&demo=${useDemoMode}`,
        { token }
      );
      setBackendRecs(data);
    } catch (err) {
      setError(err.message || 'Could not fetch AI job recommendations.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <section className="page-header">
        <div className="container dashboard-header-row">
          <div>
            <Link to="/candidate-dashboard" className="back-link">
              <ArrowLeft size={16} /> Back to Candidate Dashboard
            </Link>
            <h1>AI Job Recommendations</h1>
            <p>
              Comparing your profile skills ({userSkills.join(', ')}) against active job
              requirements.
            </p>
          </div>
          <div className="dashboard-header-actions">
            <button
              type="button"
              className="btn btn-glow"
              disabled={loading}
              onClick={fetchBackendRecommendations}
            >
              <Cpu size={16} /> {loading ? 'Matching...' : 'Run Backend Job Matching'}
            </button>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          <div
            className="card"
            style={{
              padding: '16px 20px',
              marginBottom: '22px',
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              gap: '12px',
              flexWrap: 'wrap',
            }}
          >
            <label style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', fontSize: '0.9rem' }}>
              <input
                type="checkbox"
                checked={useDemoMode}
                onChange={(e) => setUseDemoMode(e.target.checked)}
              />
              Use Backend Demo Matching (uncheck to require live <code>AI_API_KEY</code>)
            </label>
            <Link to="/candidate/profile" className="btn btn-secondary btn-sm">
              Update My Skills
            </Link>
          </div>

          {error && <div className="auth-alert-error">{error}</div>}

          {backendRecs?.recommendations?.length > 0 && (
            <div className="dashboard-block" style={{ marginTop: 0, marginBottom: '32px' }}>
              <div className="section-heading">
                <div>
                  <h2>Matched Jobs Breakdown</h2>
                  <p>
                    {backendRecs.matchDisclaimer}
                  </p>
                </div>
              </div>
              <div className="grid-2">
                {backendRecs.recommendations.slice(0, 8).map((rec) => (
                  <div key={rec.jobId} className="card" style={{ padding: '20px', display: 'flex', flexDirection: 'column', gap: '10px' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '8px' }}>
                      <div>
                        <Link to={`/jobs/${rec.jobId}`} className="table-link">
                          {rec.title}
                        </Link>
                        <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                          {rec.companyName} • {rec.category} {rec.demoData ? '• DEMO DATA' : ''}
                        </div>
                      </div>
                      <span className="ai-match-pill">
                        <Sparkles size={14} /> {rec.matchScore}% Skill Match
                      </span>
                    </div>

                    <p style={{ color: 'var(--text-secondary)', fontSize: '0.88rem' }}>
                      {rec.matchExplanation}
                    </p>

                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
                      {(rec.matchedSkills || []).map((s) => (
                        <span key={s} className="chip" style={{ background: 'var(--success-bg)', color: 'var(--success-text)', borderColor: 'var(--success-border)' }}>
                          <CheckCircle2 size={12} /> {s}
                        </span>
                      ))}
                      {(rec.missingSkills || []).map((s) => (
                        <span key={s} className="chip" style={{ background: 'var(--warning-bg)', color: 'var(--warning-text)', borderColor: 'var(--warning-border)' }}>
                          <AlertCircle size={12} /> Missing: {s}
                        </span>
                      ))}
                    </div>

                    <div style={{ display: 'flex', gap: '8px', marginTop: '4px' }}>
                      <Link to={`/jobs/${rec.jobId}`} className="btn btn-secondary btn-sm">
                        View Details
                      </Link>
                      <Link to={`/jobs/${rec.jobId}/apply`} className="btn btn-primary btn-sm">
                        Apply Now
                      </Link>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          <div className="section-heading">
            <div>
              <h2>Recommended Jobs by Skill Overlap</h2>
              <p>Skill overlap score is informational and does not guarantee hiring probability.</p>
            </div>
          </div>

          <div className="grid-3">
            {rankedJobs.slice(0, 6).map((job) => (
              <JobCard key={job.id} job={job} />
            ))}
          </div>
        </div>
      </section>
    </div>
  );
}
