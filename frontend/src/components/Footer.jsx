import React from 'react';
import { Link } from 'react-router-dom';
import { Sparkles, RotateCcw } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import './Footer.css';

export default function Footer() {
  const { resetSampleData, backendConnected, isApiConfigured, apiBaseUrl, currentUser } =
    usePortal();

  return (
    <footer className="site-footer">
      <div className="container footer-grid">
        <div className="footer-brand">
          <div className="footer-logo">
            <Sparkles size={18} className="footer-sparkle" />
            <span>
              NovaHire <strong>AI</strong>
            </span>
          </div>
          <p>
            AI-Powered Job Portal built with React.js, Java 21, Spring Boot, Spring Security,
            PostgreSQL, Spring Cloud, and Apache Kafka.
          </p>
        </div>

        <div>
          <h4>Navigation</h4>
          <ul>
            <li><Link to="/">Home</Link></li>
            <li><Link to="/jobs">Browse All Jobs</Link></li>
            <li><Link to="/resume-analyzer">AI Resume Analyzer</Link></li>
          </ul>
        </div>

        <div>
          <h4>Account</h4>
          <ul>
            {!currentUser ? (
              <>
                <li><Link to="/login">Login</Link></li>
                <li><Link to="/register">Register</Link></li>
              </>
            ) : (
              <>
                {currentUser.role === 'JOB_SEEKER' && (
                  <>
                    <li><Link to="/candidate-dashboard">Candidate Dashboard</Link></li>
                    <li><Link to="/candidate/applications">My Applications</Link></li>
                    <li><Link to="/resume-analyzer">Resume Analyzer</Link></li>
                    <li><Link to="/candidate/recommendations">AI Recommendations</Link></li>
                    <li><Link to="/candidate/profile">My Profile</Link></li>
                  </>
                )}
                {currentUser.role === 'RECRUITER' && (
                  <>
                    <li><Link to="/recruiter-dashboard">Recruiter Dashboard</Link></li>
                    <li><Link to="/recruiter/post-job">Post Job</Link></li>
                    <li><Link to="/recruiter/manage-jobs">Manage Jobs</Link></li>
                    <li><Link to="/recruiter/applications">View Applications</Link></li>
                    <li><Link to="/recruiter/profile">My Profile</Link></li>
                  </>
                )}
                {currentUser.role === 'ADMIN' && (
                  <li><Link to="/admin-dashboard">Admin Dashboard</Link></li>
                )}
              </>
            )}
          </ul>
        </div>

        <div>
          <h4>Session</h4>
          <p className="footer-note">
            {backendConnected
              ? `Connected to Spring Boot REST API (${apiBaseUrl}).`
              : isApiConfigured
              ? `Backend API (${apiBaseUrl}) unreachable — running in preview mode.`
              : 'Static frontend preview — set VITE_API_BASE_URL to connect a deployed Spring Boot backend.'}
          </p>
          <button
            type="button"
            className="btn btn-outline-light btn-sm"
            onClick={resetSampleData}
          >
            <RotateCcw size={14} /> {backendConnected ? 'Reset Session & Refresh' : 'Reset Sample Data'}
          </button>
        </div>
      </div>

      <div className="footer-bottom">
        <div className="container footer-bottom-inner">
          <span>© 2026 NovaHire AI — Java Full Stack Project</span>
          <span>Powered by React & Spring Boot</span>
        </div>
      </div>
    </footer>
  );
}
