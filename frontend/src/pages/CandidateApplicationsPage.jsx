import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Briefcase, Sparkles } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import StatusBadge from '../components/StatusBadge';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function CandidateApplicationsPage() {
  const { currentUser, applications } = usePortal();
  const candidateEmail = currentUser?.email || '';

  const myApps = applications.filter(
    (app) => !app.applicantEmail || app.applicantEmail.toLowerCase() === candidateEmail.toLowerCase()
  );

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to="/candidate-dashboard" className="back-link">
            <ArrowLeft size={16} /> Back to Candidate Dashboard
          </Link>
          <h1>My Applications</h1>
          <p>Track every job application and see live status updates from recruiters.</p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          {myApps.length === 0 ? (
            <div className="card dashboard-empty">
              <p>You haven’t submitted any applications yet.</p>
              <Link to="/jobs" className="btn btn-primary btn-sm">
                <Briefcase size={15} /> Search Jobs & Apply
              </Link>
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Role</th>
                    <th>Company</th>
                    <th>Resume</th>
                    <th>AI Match</th>
                    <th>Applied Date</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {myApps.map((app) => (
                    <tr key={app.id}>
                      <td>
                        <Link to={`/jobs/${app.jobId}`} className="table-link">
                          {app.jobTitle}
                        </Link>
                      </td>
                      <td>{app.company}</td>
                      <td>
                        <code className="file-code">{app.resumeFileName}</code>
                      </td>
                      <td>
                        <span className="ai-match-pill">
                          <Sparkles size={13} /> {app.matchScore}%
                        </span>
                      </td>
                      <td>{app.appliedAt}</td>
                      <td>
                        <StatusBadge status={app.status} />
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
