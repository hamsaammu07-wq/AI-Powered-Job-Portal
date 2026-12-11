import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Briefcase,
  CheckCircle2,
  ClipboardList,
  LogOut,
  Plus,
  Sparkles,
  User,
  Users,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import StatCard from '../components/StatCard';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function RecruiterDashboardPage() {
  const { currentUser, jobs, applications, logout } = usePortal();
  const navigate = useNavigate();

  const recruiterName = currentUser?.name || 'Recruiter';
  const myJobs = jobs.filter(
    (j) => String(j.recruiterId) === String(currentUser?.id) || !j.recruiterId
  );
  const myJobIds = new Set(myJobs.map((j) => j.id));
  const incomingApps = applications.filter((a) => myJobIds.has(a.jobId));

  const activeCount = myJobs.filter((j) => j.status === 'ACTIVE').length;
  const shortlistedCount = incomingApps.filter((a) =>
    ['SHORTLISTED', 'INTERVIEW', 'OFFERED'].includes(a.status)
  ).length;
  const avgMatch = incomingApps.length
    ? Math.round(
        incomingApps.reduce((acc, a) => acc + (a.matchScore || 75), 0) /
          incomingApps.length
      )
    : 0;

  const stages = ['APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'INTERVIEW', 'OFFERED', 'REJECTED'];

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <div>
      <section className="page-header">
        <div className="container dashboard-header-row">
          <div>
            <span className="chip chip-navy">Recruiter Workspace</span>
            <h1>Welcome, {recruiterName}</h1>
            <p>
              Overview of your active job postings, incoming applicants, and dedicated hiring
              pages.
            </p>
          </div>
          <div className="dashboard-header-actions">
            <Link to="/recruiter/post-job" className="btn btn-glow">
              <Plus size={16} /> Post Job
            </Link>
            <button type="button" className="btn btn-outline-light" onClick={handleLogout}>
              <LogOut size={16} /> Logout
            </button>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          <div className="grid-4 dashboard-stats">
            <StatCard
              icon={Briefcase}
              label="Active Postings"
              value={activeCount}
              hint={`${myJobs.length} total jobs`}
              dark
            />
            <StatCard
              icon={Users}
              label="Total Applicants"
              value={incomingApps.length}
              hint="Across your roles"
            />
            <StatCard
              icon={CheckCircle2}
              label="Shortlisted"
              value={shortlistedCount}
              hint="In active review"
            />
            <StatCard
              icon={Sparkles}
              label="Avg AI Match"
              value={`${avgMatch}%`}
              hint="Candidate skill fit"
            />
          </div>

          <div className="dashboard-block">
            <div className="section-heading">
              <div>
                <h2>Recruiter Pages</h2>
                <p>Open any recruiter tool on its own dedicated page.</p>
              </div>
            </div>

            <div className="grid-2">
              <Link to="/recruiter/post-job" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <Plus size={22} />
                </div>
                <h3>Post Job</h3>
                <p>Publish a new job opening with required skills, compensation, and work mode.</p>
                <span className="role-link">
                  Open Post Job <ArrowRight size={15} />
                </span>
              </Link>

              <Link to="/recruiter/manage-jobs" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <Briefcase size={22} />
                </div>
                <h3>Manage Jobs ({myJobs.length})</h3>
                <p>View your posted jobs, pause or reactivate listings, or remove old postings.</p>
                <span className="role-link">
                  Open Manage Jobs <ArrowRight size={15} />
                </span>
              </Link>

              <Link to="/recruiter/applications" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <ClipboardList size={22} />
                </div>
                <h3>View Applications ({incomingApps.length})</h3>
                <p>Inspect applicant resumes, AI match scores, and update hiring stages.</p>
                <span className="role-link">
                  Open View Applications <ArrowRight size={15} />
                </span>
              </Link>

              <Link to="/recruiter/profile" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <User size={22} />
                </div>
                <h3>My Profile</h3>
                <p>Update your company name, website, designation, and company overview.</p>
                <span className="role-link">
                  Edit My Profile <ArrowRight size={15} />
                </span>
              </Link>
            </div>
          </div>

          <div className="dashboard-block">
            <div className="card dashboard-form-panel">
              <h3>Hiring Pipeline Snapshot</h3>
              <div className="analytics-bars">
                {stages.map((stage) => {
                  const count = incomingApps.filter((a) => a.status === stage).length;
                  const pct = incomingApps.length
                    ? Math.round((count / incomingApps.length) * 100)
                    : 0;
                  return (
                    <div key={stage} className="analytics-bar-row">
                      <strong>{stage.replace('_', ' ')}</strong>
                      <div className="analytics-track">
                        <div className="analytics-fill" style={{ width: `${pct}%` }} />
                      </div>
                      <span>{count}</span>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
