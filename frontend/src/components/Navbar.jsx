import React, { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  Briefcase,
  ClipboardList,
  FileSearch,
  LayoutDashboard,
  LogOut,
  Menu,
  Plus,
  Search,
  ShieldCheck,
  Sparkles,
  User,
  X,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { getHomePathForRole } from './ProtectedRoute';
import './Navbar.css';

export default function Navbar() {
  const { currentUser, logout } = usePortal();
  const [mobileOpen, setMobileOpen] = useState(false);
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    setMobileOpen(false);
    navigate('/');
  };

  const dashboardPath = currentUser ? getHomePathForRole(currentUser.role) : '/';

  const roleLabel =
    currentUser?.role === 'RECRUITER'
      ? 'Recruiter'
      : currentUser?.role === 'ADMIN'
      ? 'Admin'
      : 'Job Seeker';

  return (
    <header className="navbar-wrapper">
      <div className="container navbar-inner">
        <Link to="/" className="brand-logo" onClick={() => setMobileOpen(false)}>
          <span className="brand-icon-glow">
            <Sparkles size={20} />
          </span>
          <span className="brand-text">
            NovaHire <span className="brand-accent">AI</span>
          </span>
        </Link>

        <nav className={`nav-links ${mobileOpen ? 'open' : ''}`} aria-label="Main navigation">
          {!currentUser ? (
            <>
              <NavLink
                to="/"
                end
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                Home
              </NavLink>
              <NavLink
                to="/jobs"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <Search size={16} />
                Search Jobs
              </NavLink>
              <NavLink
                to="/resume-analyzer"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <FileSearch size={16} />
                Resume Analyzer
              </NavLink>
            </>
          ) : currentUser.role === 'JOB_SEEKER' ? (
            <>
              <NavLink
                to="/candidate-dashboard"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <LayoutDashboard size={15} />
                Dashboard
              </NavLink>
              <NavLink
                to="/jobs"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <Search size={15} />
                Search Jobs
              </NavLink>
              <NavLink
                to="/candidate/applications"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <Briefcase size={15} />
                My Applications
              </NavLink>
              <NavLink
                to="/resume-analyzer"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <FileSearch size={15} />
                Resume Analyzer
              </NavLink>
              <NavLink
                to="/candidate/recommendations"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <Sparkles size={15} />
                Recommendations
              </NavLink>
              <NavLink
                to="/candidate/profile"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <User size={15} />
                My Profile
              </NavLink>
            </>
          ) : currentUser.role === 'RECRUITER' ? (
            <>
              <NavLink
                to="/recruiter-dashboard"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <LayoutDashboard size={15} />
                Dashboard
              </NavLink>
              <NavLink
                to="/recruiter/post-job"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <Plus size={15} />
                Post Job
              </NavLink>
              <NavLink
                to="/recruiter/manage-jobs"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <Briefcase size={15} />
                Manage Jobs
              </NavLink>
              <NavLink
                to="/recruiter/applications"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <ClipboardList size={15} />
                Applications
              </NavLink>
              <NavLink
                to="/recruiter/profile"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <User size={15} />
                My Profile
              </NavLink>
            </>
          ) : (
            <>
              <NavLink
                to="/admin-dashboard"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <ShieldCheck size={15} />
                Admin Dashboard
              </NavLink>
              <NavLink
                to="/jobs"
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <Search size={15} />
                Search Jobs
              </NavLink>
            </>
          )}

          <div className="nav-mobile-actions">
            {currentUser ? (
              <>
                <Link
                  to={dashboardPath}
                  className="btn btn-outline-light btn-sm"
                  onClick={() => setMobileOpen(false)}
                >
                  {currentUser.name} ({roleLabel})
                </Link>
                <button type="button" className="btn btn-glow btn-sm" onClick={handleLogout}>
                  <LogOut size={15} /> Logout
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="btn btn-outline-light btn-sm"
                  onClick={() => setMobileOpen(false)}
                >
                  Login
                </Link>
                <Link
                  to="/register"
                  className="btn btn-glow btn-sm"
                  onClick={() => setMobileOpen(false)}
                >
                  Register
                </Link>
              </>
            )}
          </div>
        </nav>

        <div className="nav-desktop-actions">
          {currentUser ? (
            <div className="user-pill-group">
              <Link to={dashboardPath} className="user-pill">
                <span className="user-avatar">{currentUser.name.charAt(0).toUpperCase()}</span>
                <span className="user-meta">
                  <strong>{currentUser.name.split(' ')[0]}</strong>
                  <small>{roleLabel}</small>
                </span>
              </Link>
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={handleLogout}
                title="Logout"
              >
                <LogOut size={15} />
                Logout
              </button>
            </div>
          ) : (
            <div className="auth-actions">
              <Link to="/login" className="btn btn-outline-light btn-sm">
                Login
              </Link>
              <Link to="/register" className="btn btn-glow btn-sm">
                Register
              </Link>
            </div>
          )}
        </div>

        <button
          type="button"
          className="mobile-menu-btn"
          onClick={() => setMobileOpen((prev) => !prev)}
          aria-label="Toggle navigation menu"
        >
          {mobileOpen ? <X size={24} /> : <Menu size={24} />}
        </button>
      </div>
    </header>
  );
}
