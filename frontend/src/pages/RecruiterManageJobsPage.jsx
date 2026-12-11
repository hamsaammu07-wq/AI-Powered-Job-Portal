import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, PauseCircle, PlayCircle, Plus, Trash2 } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import StatusBadge from '../components/StatusBadge';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function RecruiterManageJobsPage() {
  const { currentUser, jobs, toggleJobStatus, deleteJob } = usePortal();
  const [actionError, setActionError] = useState('');

  const myJobs = jobs.filter(
    (j) => String(j.recruiterId) === String(currentUser?.id) || !j.recruiterId
  );

  const handleToggleJob = async (jobId) => {
    setActionError('');
    try {
      await toggleJobStatus(jobId);
    } catch (err) {
      setActionError(err.message || 'Failed to update job status.');
    }
  };

  const handleDeleteJob = async (jobId) => {
    setActionError('');
    try {
      await deleteJob(jobId);
    } catch (err) {
      setActionError(err.message || 'Failed to delete job.');
    }
  };

  return (
    <div>
      <section className="page-header">
        <div className="container dashboard-header-row">
          <div>
            <Link to="/recruiter-dashboard" className="back-link">
              <ArrowLeft size={16} /> Back to Recruiter Dashboard
            </Link>
            <h1>Manage Jobs</h1>
            <p>Pause, reactivate, or remove your published job postings.</p>
          </div>
          <Link to="/recruiter/post-job" className="btn btn-glow">
            <Plus size={16} /> Post Job
          </Link>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          {actionError && <div className="auth-alert-error">{actionError}</div>}

          {myJobs.length === 0 ? (
            <div className="card dashboard-empty">
              <p>You haven’t posted any jobs yet.</p>
              <Link to="/recruiter/post-job" className="btn btn-primary btn-sm">
                <Plus size={14} /> Post Your First Job
              </Link>
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Job Title</th>
                    <th>Location</th>
                    <th>Posted</th>
                    <th>Status</th>
                    <th>Approval</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {myJobs.map((job) => (
                    <tr key={job.id}>
                      <td>
                        <Link to={`/jobs/${job.id}`} className="table-link">
                          {job.title}
                        </Link>
                      </td>
                      <td>
                        {job.location} ({job.workMode})
                      </td>
                      <td>{job.postedAt}</td>
                      <td>
                        <StatusBadge status={job.status} />
                      </td>
                      <td>
                        <StatusBadge status={job.approvalStatus || 'APPROVED'} />
                      </td>
                      <td>
                        <div className="table-actions">
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => handleToggleJob(job.id)}
                          >
                            {job.status === 'ACTIVE' ? (
                              <>
                                <PauseCircle size={14} /> Pause
                              </>
                            ) : (
                              <>
                                <PlayCircle size={14} /> Activate
                              </>
                            )}
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => handleDeleteJob(job.id)}
                          >
                            <Trash2 size={14} /> Delete
                          </button>
                        </div>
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
