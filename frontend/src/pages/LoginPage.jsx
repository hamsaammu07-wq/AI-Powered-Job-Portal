import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  Eye,
  EyeOff,
  KeyRound,
  LogIn,
  ShieldCheck,
  UserCheck,
  Users,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { getHomePathForRole } from '../components/ProtectedRoute';
import './AuthPages.css';

export default function LoginPage() {
  const { login, loginAsSampleRole } = usePortal();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState(location.state?.registeredEmail || '');
  const [password, setPassword] = useState('');
  const registeredMessage = location.state?.registeredMessage || '';
  const [showPassword, setShowPassword] = useState(false);
  const [showForgot, setShowForgot] = useState(false);
  const [forgotEmail, setForgotEmail] = useState('');
  const [forgotNotice, setForgotNotice] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    const res = await login(email, password);
    setSubmitting(false);
    if (!res.ok) {
      setError(res.error);
      return;
    }
    navigate(getHomePathForRole(res.user.role));
  };

  const handleSampleSignIn = async (role) => {
    setError('');
    setSubmitting(true);
    const res = await loginAsSampleRole(role);
    setSubmitting(false);
    if (!res.ok) {
      setError(res.error);
      return;
    }
    navigate(getHomePathForRole(res.user.role));
  };

  const handleForgotSubmit = (e) => {
    e.preventDefault();
    if (!forgotEmail.trim()) return;
    setForgotNotice(
      `Password reset instructions are not mailed in local dev mode. Contact your administrator or register a new account if needed (entered: ${forgotEmail.trim()}).`
    );
  };

  return (
    <div className="auth-page">
      <div className="container">
        <Link to="/" className="auth-back-link">
          <ArrowLeft size={16} /> Back to Home
        </Link>
      </div>
      <div className="container auth-container">
        <div className="auth-info-panel card-navy animate-fade-up">
          <span className="chip chip-navy">
            <KeyRound size={14} /> Role-Based Portal Access
          </span>
          <h1>Welcome Back to NovaHire AI</h1>
          <p>
            Sign in with your registered credentials to access your Job Seeker or Recruiter
            dashboard.
          </p>

          <div className="sample-login-box">
            <span className="sample-login-title">Quick Sign-In (Sample Accounts)</span>
            <div className="sample-role-btns">
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={() => handleSampleSignIn('JOB_SEEKER')}
              >
                <UserCheck size={15} /> Sample Job Seeker
              </button>
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={() => handleSampleSignIn('RECRUITER')}
              >
                <Users size={15} /> Sample Recruiter
              </button>
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={() => handleSampleSignIn('ADMIN')}
              >
                <ShieldCheck size={15} /> Sample Admin
              </button>
            </div>
            <small className="sample-creds-hint">
              Sample password: <code>SampleDev#2026</code> (e.g. <code>seeker@novahire.demo</code>)
            </small>
          </div>
        </div>

        <div className="auth-form-card card animate-fade-up">
          <div className="auth-form-header">
            <h2>Login to Your Account</h2>
            <p>Enter your email address and password below.</p>
          </div>

          {registeredMessage && (
            <div
              className="sample-banner"
              style={{
                background: 'var(--success-bg)',
                borderColor: 'var(--success-border)',
                color: 'var(--success-text)',
                marginBottom: '16px',
              }}
            >
              <strong>{registeredMessage}</strong>
            </div>
          )}

          {error && <div className="auth-alert-error">{error}</div>}

          <form onSubmit={handleSubmit} className="auth-form">
            <div className="form-group">
              <label className="form-label" htmlFor="login-email">
                Email Address
              </label>
              <input
                id="login-email"
                type="email"
                className="form-input"
                placeholder="seeker@novahire.demo"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value);
                  setError('');
                }}
                required
              />
            </div>

            <div className="form-group">
              <div className="label-row">
                <label className="form-label" htmlFor="login-password">
                  Password
                </label>
                <button
                  type="button"
                  className="text-link-btn"
                  onClick={() => {
                    setShowForgot((prev) => !prev);
                    setForgotNotice('');
                  }}
                >
                  Forgot password?
                </button>
              </div>
              <div className="password-input-wrap">
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  className="form-input password-input"
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => {
                    setPassword(e.target.value);
                    setError('');
                  }}
                  required
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              className="btn btn-glow auth-submit-btn"
              disabled={submitting}
            >
              <LogIn size={17} /> {submitting ? 'Signing In...' : 'Login'}
            </button>
          </form>

          {showForgot && (
            <form onSubmit={handleForgotSubmit} className="forgot-box">
              <label className="form-label" htmlFor="forgot-email">
                Password Recovery
              </label>
              <div className="forgot-row">
                <input
                  id="forgot-email"
                  type="email"
                  className="form-input"
                  placeholder="Enter your registered email"
                  value={forgotEmail}
                  onChange={(e) => setForgotEmail(e.target.value)}
                  required
                />
                <button type="submit" className="btn btn-secondary btn-sm">
                  Request Reset
                </button>
              </div>
              {forgotNotice && <small className="forgot-note">{forgotNotice}</small>}
            </form>
          )}

          <p className="auth-footer-text">
            Don’t have an account? <Link to="/register">Register here</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
