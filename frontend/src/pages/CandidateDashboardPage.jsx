import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Bookmark,
  Briefcase,
  CheckCircle2,
  FileSearch,
  LogOut,
  Search,
  Sparkles,
  TrendingUp,
  User,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import StatCard from '../components/StatCard';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function CandidateDashboardPage() {
  const { currentUser, applications, savedJobIds, logout } = usePortal();
  const navigate = useNavigate();

  const candidateEmail = currentUser?.email || '';
  const candidateName = currentUser?.name || 'Job Seeker';
  const userSkills =
    currentUser?.skills?.length > 0
      ? currentUser.skills
      : ['Java 21', 'Spring Boot', 'React.js', 'PostgreSQL'];

  const myApps = applications.filter(
    (app) => !app.applicantEmail || app.applicantEmail.toLowerCase() === candidateEmail.toLowerCase()
  );
  const shortlistedCount = myApps.filter((a) =>
    ['SHORTLISTED', 'INTERVIEW', 'OFFERED'].includes(a.status)
  ).length;

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <div>
      <section className="page-header">
        <div className="container dashboard-header-row">
          <div>
            <span className="chip chip-navy">Job Seeker Workspace</span>
            <h1>Welcome, {candidateName}</h1>
            <p>
              Choose a section below to search jobs, track applications, analyze your resume, or
              manage your profile.
            </p>
          </div>
          <div className="dashboard-header-actions">
            <Link to="/jobs" className="btn btn-glow">
              <Search size={16} /> Search Jobs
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
              label="Applications Sent"
              value={myApps.length}
              hint="Active pipeline"
              dark
            />
            <StatCard
              icon={CheckCircle2}
              label="Shortlisted / Interview"
              value={shortlistedCount}
              hint="Recruiter progressed"
            />
            <StatCard
              icon={Bookmark}
              label="Saved Jobs"
              value={savedJobIds.length}
              hint="Bookmarked roles"
            />
            <StatCard
              icon={TrendingUp}
              label="Profile Skills"
              value={userSkills.length}
              hint={userSkills.slice(0, 2).join(', ')}
            />
          </div>

          <div className="dashboard-block">
            <div className="section-heading">
              <div>
                <h2>Job Seeker Pages</h2>
                <p>Open any dedicated tool on its own page.</p>
              </div>
            </div>

            <div className="grid-3">
              <Link to="/jobs" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <Search size={22} />
                </div>
                <h3>Search Jobs</h3>
                <p>Filter open roles by keyword, skill, location, and work mode.</p>
                <span className="role-link">
                  Open Search Jobs <ArrowRight size={15} />
                </span>
              </Link>

              <Link to="/candidate/applications" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <Briefcase size={22} />
                </div>
                <h3>My Applications ({myApps.length})</h3>
                <p>Track your submitted job applications and recruiter status updates.</p>
                <span className="role-link">
                  View My Applications <ArrowRight size={15} />
                </span>
              </Link>

              <Link to="/resume-analyzer" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <FileSearch size={22} />
                </div>
                <h3>Resume Analyzer</h3>
                <p>Upload a PDF resume for Apache PDFBox extraction and AI ATS review.</p>
                <span className="role-link">
                  Open Resume Analyzer <ArrowRight size={15} />
                </span>
              </Link>

              <Link to="/candidate/recommendations" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <Sparkles size={22} />
                </div>
                <h3>AI Job Recommendations</h3>
                <p>See ranked jobs matched to your skills with clear AI explanations.</p>
                <span className="role-link">
                  View Recommendations <ArrowRight size={15} />
                </span>
              </Link>

              <Link to="/candidate/profile" className="role-card card card-hover">
                <div className="role-icon-circle">
                  <User size={22} />
                </div>
                <h3>My Profile</h3>
                <p>Update your headline, location, experience, skills, and portfolio URL.</p>
                <span className="role-link">
                  Edit My Profile <ArrowRight size={15} />
                </span>
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
