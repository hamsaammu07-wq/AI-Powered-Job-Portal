import React, { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  CheckCircle2,
  Eye,
  EyeOff,
  KeyRound,
  LogIn,
  ShieldCheck,
  UserCheck,
  Users,
  Wifi,
  WifiOff,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { getHomePathForRole } from '../components/ProtectedRoute';
import { validateEmail, validateLoginForm } from '../utils/authValidation';
import './AuthPages.css';

export default function LoginPage() {
  const {
    currentUser,
    token,
    backendConnected,
    isApiConfigured,
    apiBaseUrl,
    login,
    loginAsSampleRole,
  } = usePortal();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState(location.state?.registeredEmail || '');
  const [password, setPassword] = useState('');
  const registeredMessage = location.state?.registeredMessage || '';
  const redirectFrom = location.state?.from || '';
  const [showPassword, setShowPassword] = useState(false);
  const [showForgot, setShowForgot] = useState(false);
  const [forgotEmail, setForgotEmail] = useState('');
  const [forgotError, setForgotError] = useState('');
  const [forgotNotice, setForgotNotice] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (currentUser && token) {
    return <Navigate to={getHomePathForRole(currentUser.role)} replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const { isValid, errors } = validateLoginForm({ email, password });
    if (!isValid) {
      setFieldErrors(errors);
      setError('Please correct the highlighted fields below.');
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    const res = await login(email, password);
    setSubmitting(false);

    if (!res.ok) {
      if (res.validationErrors) {
        setFieldErrors({
          email: res.validationErrors.email || '',
          password: res.validationErrors.password || '',
        });
      }
      setError(res.error);
      return;
    }

    navigate(getHomePathForRole(res.user.role), { replace: true });
  };

  const handleSampleSignIn = async (role) => {
    setError('');
    setFieldErrors({});
    setSubmitting(true);
    const res = await loginAsSampleRole(role);
    setSubmitting(false);
    if (!res.ok) {
      setError(res.error);
      return;
    }
    navigate(getHomePathForRole(res.user.role), { replace: true });
  };

  const handleForgotSubmit = (e) => {
    e.preventDefault();
    const emailErr = validateEmail(forgotEmail);
    if (emailErr) {
      setForgotError(emailErr);
      setForgotNotice('');
      return;
    }
    setForgotError('');
    setForgotNotice(
      `Password recovery email delivery (/api/auth/forgot-password) is not yet implemented on the backend. Please contact your system administrator or create a new account (entered: ${forgotEmail.trim()}).`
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
            Sign in with your registered credentials to verify your JWT session with the Spring Boot
            backend and open your Job Seeker, Recruiter, or Admin dashboard.
          </p>

          <div className={`api-status-pill ${backendConnected ? 'connected' : 'offline'}`}>
            {backendConnected ? <Wifi size={15} /> : <WifiOff size={15} />}
            <span>
              {backendConnected
                ? `Backend Auth API Connected (${apiBaseUrl})`
                : isApiConfigured
                ? `Backend Auth API Offline (${apiBaseUrl})`
                : 'Backend URL Not Configured (Set VITE_API_BASE_URL)'}
            </span>
          </div>

          <div className="sample-login-box">
            <span className="sample-login-title">
              Seeded Test Accounts (Database Sign-In)
            </span>
            <div className="sample-role-btns">
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={() => handleSampleSignIn('JOB_SEEKER')}
                disabled={submitting || !backendConnected}
                title={
                  backendConnected
                    ? 'Sign in via POST /api/auth/login'
                    : 'Start the Spring Boot backend to authenticate seeded users'
                }
              >
                <UserCheck size={15} /> Job Seeker
              </button>
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={() => handleSampleSignIn('RECRUITER')}
                disabled={submitting || !backendConnected}
                title={
                  backendConnected
                    ? 'Sign in via POST /api/auth/login'
                    : 'Start the Spring Boot backend to authenticate seeded users'
                }
              >
                <Users size={15} /> Recruiter
              </button>
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={() => handleSampleSignIn('ADMIN')}
                disabled={submitting || !backendConnected}
                title={
                  backendConnected
                    ? 'Sign in via POST /api/auth/login'
                    : 'Start the Spring Boot backend to authenticate seeded users'
                }
              >
                <ShieldCheck size={15} /> Admin
              </button>
            </div>
            <small className="sample-creds-hint">
              {backendConnected ? (
                <>
                  Authenticates against live backend (<code>SampleDev#2026</code> /{' '}
                  <code>seeker@novahire.demo</code>)
                </>
              ) : (
                <>
                  Requires running Spring Boot backend (<code>dev</code> or <code>local</code>{' '}
                  profile) connected to PostgreSQL/H2. Offline fake login is disabled.
                </>
              )}
            </small>
          </div>
        </div>

        <div className="auth-form-card card animate-fade-up">
          <div className="auth-form-header">
            <h2>Login to Your Account</h2>
            <p>Enter your registered email address and password below.</p>
          </div>

          {registeredMessage && (
            <div className="auth-alert-success" role="status">
              <CheckCircle2 size={18} />
              <span>{registeredMessage}</span>
            </div>
          )}

          {!registeredMessage && redirectFrom && (
            <div className="auth-alert-info" role="status">
              <KeyRound size={18} />
              <span>
                Sign in with your registered role account to open <code>{redirectFrom}</code>.
              </span>
            </div>
          )}

          {error && (
            <div className="auth-alert-error" role="alert">
              <AlertCircle size={18} />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="auth-form" noValidate>
            <div className="form-group">
              <label className="form-label" htmlFor="login-email">
                Email Address *
              </label>
              <input
                id="login-email"
                name="email"
                type="email"
                autoComplete="email"
                className={`form-input ${fieldErrors.email ? 'input-error' : ''}`}
                placeholder="name@example.com"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value);
                  setFieldErrors((prev) => ({ ...prev, email: '' }));
                  setError('');
                }}
                aria-invalid={Boolean(fieldErrors.email)}
                aria-describedby={fieldErrors.email ? 'login-email-error' : undefined}
              />
              {fieldErrors.email && (
                <span id="login-email-error" className="field-error-text">
                  {fieldErrors.email}
                </span>
              )}
            </div>

            <div className="form-group">
              <div className="label-row">
                <label className="form-label" htmlFor="login-password">
                  Password *
                </label>
                <button
                  type="button"
                  className="text-link-btn"
                  onClick={() => {
                    setShowForgot((prev) => !prev);
                    setForgotNotice('');
                    setForgotError('');
                  }}
                >
                  Forgot password?
                </button>
              </div>
              <div className="password-input-wrap">
                <input
                  id="login-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  className={`form-input password-input ${fieldErrors.password ? 'input-error' : ''}`}
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => {
                    setPassword(e.target.value);
                    setFieldErrors((prev) => ({ ...prev, password: '' }));
                    setError('');
                  }}
                  aria-invalid={Boolean(fieldErrors.password)}
                  aria-describedby={fieldErrors.password ? 'login-password-error' : undefined}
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
              {fieldErrors.password && (
                <span id="login-password-error" className="field-error-text">
                  {fieldErrors.password}
                </span>
              )}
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
            <form onSubmit={handleForgotSubmit} className="forgot-box" noValidate>
              <label className="form-label" htmlFor="forgot-email">
                Password Recovery
              </label>
              <div className="forgot-row">
                <input
                  id="forgot-email"
                  type="email"
                  className={`form-input ${forgotError ? 'input-error' : ''}`}
                  placeholder="Enter your registered email"
                  value={forgotEmail}
                  onChange={(e) => {
                    setForgotEmail(e.target.value);
                    setForgotError('');
                  }}
                />
                <button type="submit" className="btn btn-secondary btn-sm">
                  Check Recovery
                </button>
              </div>
              {forgotError && <span className="field-error-text">{forgotError}</span>}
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
