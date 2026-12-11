import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Sparkles } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import StatusBadge from '../components/StatusBadge';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function RecruiterApplicationsPage() {
  const { currentUser, jobs, applications, updateApplicationStatus } = usePortal();
  const [actionError, setActionError] = useState('');

  const myJobs = jobs.filter(
    (j) => String(j.recruiterId) === String(currentUser?.id) || !j.recruiterId
  );
  const myJobIds = new Set(myJobs.map((j) => j.id));
  const incomingApps = applications.filter((a) => myJobIds.has(a.jobId));

  const handleUpdateAppStatus = async (appId, status) => {
    setActionError('');
    try {
      await updateApplicationStatus(appId, status);
    } catch (err) {
      setActionError(err.message || 'Failed to update application status.');
    }
  };

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to="/recruiter-dashboard" className="back-link">
            <ArrowLeft size={16} /> Back to Recruiter Dashboard
          </Link>
          <h1>View Applications</h1>
          <p>Review candidates who applied to your openings and update their hiring stage.</p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          {actionError && <div className="auth-alert-error">{actionError}</div>}

          {incomingApps.length === 0 ? (
            <div className="card dashboard-empty">
              <p>No applicants yet for your posted roles.</p>
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Candidate</th>
                    <th>Applied For</th>
                    <th>Resume</th>
                    <th>AI Match</th>
                    <th>Current Stage</th>
                    <th>Update Stage</th>
                  </tr>
                </thead>
                <tbody>
                  {incomingApps.map((app) => (
                    <tr key={app.id}>
                      <td>
                        <strong>{app.applicantName}</strong>
                        <br />
                        <small style={{ color: 'var(--text-muted)' }}>
                          {app.applicantEmail}
                        </small>
                      </td>
                      <td>{app.jobTitle}</td>
                      <td>
                        <code className="file-code">{app.resumeFileName}</code>
                      </td>
                      <td>
                        <span className="ai-match-pill">
                          <Sparkles size={13} /> {app.matchScore}%
                        </span>
                      </td>
                      <td>
                        <StatusBadge status={app.status} />
                      </td>
                      <td>
                        <select
                          className="status-select"
                          value={app.status}
                          onChange={(e) => handleUpdateAppStatus(app.id, e.target.value)}
                          aria-label={`Update status for ${app.applicantName}`}
                        >
                          <option value="APPLIED">Applied</option>
                          <option value="UNDER_REVIEW">Under Review</option>
                          <option value="SHORTLISTED">Shortlisted</option>
                          <option value="INTERVIEW">Interview</option>
                          <option value="OFFERED">Offered</option>
                          <option value="REJECTED">Rejected</option>
                        </select>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </section>
    </div>
  );
}
