import React, { useState } from 'react';
import {
  Briefcase,
  CheckCircle2,
  Flag,
  Server,
  ShieldAlert,
  ShieldCheck,
  Users,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { MICROSERVICES_PREVIEW } from '../data/sampleData';
import StatCard from '../components/StatCard';
import StatusBadge from '../components/StatusBadge';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function AdminDashboardPage() {
  const {
    currentUser,
    users,
    jobs,
    applications,
    toggleUserStatus,
    updateJobApproval,
    loginAsSampleRole,
  } = usePortal();
  const [roleFilter, setRoleFilter] = useState('ALL');
  const [actionError, setActionError] = useState('');
  const [actionNotice, setActionNotice] = useState('');

  const isAdmin = currentUser?.role === 'ADMIN';
  const filteredUsers =
    roleFilter === 'ALL' ? users : users.filter((u) => u.role === roleFilter);

  const activeJobs = jobs.filter((j) => j.status === 'ACTIVE').length;
  const pendingReview = jobs.filter((j) => j.approvalStatus === 'PENDING_REVIEW').length;

  const handleToggleUser = async (userId) => {
    setActionError('');
    setActionNotice('');
    try {
      await toggleUserStatus(userId);
      setActionNotice('User account status updated.');
    } catch (err) {
      setActionError(err.message || 'Could not update user status.');
    }
  };

  const handleApproval = async (jobId, status) => {
    setActionError('');
    setActionNotice('');
    try {
      await updateJobApproval(jobId, status);
      setActionNotice(`Job moderation status set to ${status}.`);
    } catch (err) {
      setActionError(err.message || 'Could not update job moderation status.');
    }
  };

  return (
    <div>
      <section className="page-header">
        <div className="container dashboard-header-row">
          <div>
            <span className="chip chip-navy">Admin Control Center</span>
            <h1>Platform Governance & Moderation</h1>
            <p>
              Manage platform users, moderate job postings, and inspect the Spring Cloud
              microservices topology.
            </p>
          </div>
          {!isAdmin && (
            <button
              type="button"
              className="btn btn-glow"
              onClick={() => loginAsSampleRole('ADMIN')}
            >
              <ShieldCheck size={16} /> Sign in as Sample Admin
            </button>
          )}
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          {!isAdmin && (
            <div className="auth-alert-error">
              Admin actions require an Admin JWT session. Click{' '}
              <strong>Sign in as Sample Admin</strong> above to manage live backend users and
              jobs.
            </div>
          )}

          {actionError && <div className="auth-alert-error">{actionError}</div>}
          {actionNotice && (
            <div
              className="sample-banner"
              style={{
                background: 'var(--success-bg)',
                borderColor: 'var(--success-border)',
                color: 'var(--success-text)',
              }}
            >
              <strong>{actionNotice}</strong>
            </div>
          )}

          <div className="grid-4 dashboard-stats">
            <StatCard
              icon={Users}
              label="Registered Users"
              value={users.length}
              hint="Seekers, Recruiters & Admins"
              dark
            />
            <StatCard
              icon={Briefcase}
              label="Active Job Listings"
              value={activeJobs}
              hint={`${jobs.length} total listings`}
            />
            <StatCard
              icon={ShieldAlert}
              label="Pending Moderation"
              value={pendingReview}
              hint="Awaiting admin approval"
            />
            <StatCard
              icon={CheckCircle2}
              label="Applications Logged"
              value={applications.length}
              hint="Across all companies"
            />
          </div>

          <div className="dashboard-block">
            <div className="section-heading">
              <div>
                <h2>User Management</h2>
                <p>Filter accounts by role and suspend or reactivate access.</p>
              </div>
              <select
                className="form-select"
                style={{ width: 'auto' }}
                value={roleFilter}
                onChange={(e) => setRoleFilter(e.target.value)}
                aria-label="Filter users by role"
              >
                <option value="ALL">All Roles</option>
                <option value="JOB_SEEKER">Job Seekers</option>
                <option value="RECRUITER">Recruiters</option>
                <option value="ADMIN">Admins</option>
              </select>
            </div>

            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Company / Title</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredUsers.map((user) => (
                    <tr key={user.id}>
                      <td>
                        <strong>{user.name}</strong>
                      </td>
                      <td>{user.email}</td>
                      <td>
                        <span className="chip">{user.role}</span>
                      </td>
                      <td>{user.company || user.title || '—'}</td>
                      <td>
                        <StatusBadge status={user.status} />
                      </td>
                      <td>
                        <button
                          type="button"
                          className={`btn btn-sm ${
                            user.status === 'ACTIVE' ? 'btn-danger' : 'btn-secondary'
                          }`}
                          disabled={!isAdmin || user.role === 'ADMIN'}
                          onClick={() => handleToggleUser(user.id)}
                        >
                          {user.role === 'ADMIN'
                            ? 'Protected'
                            : user.status === 'ACTIVE'
                            ? 'Suspend'
                            : 'Activate'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="dashboard-block">
            <div className="section-heading">
              <div>
                <h2>Job Posting Moderation Queue</h2>
                <p>Approve or flag job posts before they appear in candidate search results.</p>
              </div>
            </div>

            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Job Title</th>
                    <th>Company</th>
                    <th>Posted</th>
                    <th>Moderation Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {jobs.map((job) => (
                    <tr key={job.id}>
                      <td>
                        <strong>{job.title}</strong>
                      </td>
                      <td>{job.company}</td>
                      <td>{job.postedAt}</td>
                      <td>
                        <StatusBadge status={job.approvalStatus || 'APPROVED'} />
                      </td>
                      <td>
                        <div className="table-actions">
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            disabled={!isAdmin}
                            onClick={() => handleApproval(job.id, 'APPROVED')}
                          >
                            <ShieldCheck size={14} /> Approve
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            disabled={!isAdmin}
                            onClick={() => handleApproval(job.id, 'FLAGGED')}
                          >
                            <Flag size={14} /> Flag
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="dashboard-block">
            <div className="section-heading">
              <div>
                <h2>Microservices Topology (Spring Cloud + Kafka)</h2>
                <p>Implemented under <code>microservices/</code> for container deployment.</p>
              </div>
            </div>

            <div className="microservices-grid">
              {MICROSERVICES_PREVIEW.map((svc) => (
                <div key={svc.name} className="card service-node-card">
                  <div>
                    <strong>{svc.name}</strong>
                    <small>Port: {svc.port}</small>
                  </div>
                  <span className="chip">
                    <Server size={12} /> Ready
                  </span>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
