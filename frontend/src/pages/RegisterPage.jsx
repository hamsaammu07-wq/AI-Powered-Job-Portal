import React, { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Briefcase,
  Check,
  Eye,
  EyeOff,
  Sparkles,
  UserPlus,
  Wifi,
  WifiOff,
} from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { getHomePathForRole } from '../components/ProtectedRoute';
import { getPasswordStrength, validateRegisterForm } from '../utils/authValidation';
import './AuthPages.css';

export default function RegisterPage() {
  const { currentUser, token, backendConnected, isApiConfigured, apiBaseUrl, register } =
    usePortal();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    role: 'JOB_SEEKER',
    name: '',
    email: '',
    password: '',
    confirmPassword: '',
    company: '',
    targetTitle: 'Java Full Stack Developer',
    location: 'Bengaluru, India',
    skills: 'Java 21, Spring Boot, React.js, PostgreSQL',
  });
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (currentUser && token) {
    return <Navigate to={getHomePathForRole(currentUser.role)} replace />;
  }

  const strength = getPasswordStrength(form.password);
  const passwordsMatch =
    Boolean(form.confirmPassword) && form.password === form.confirmPassword;

  const handleChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    setFieldErrors((prev) => ({ ...prev, [field]: '' }));
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const { isValid, errors } = validateRegisterForm(form);
    if (!isValid) {
      setFieldErrors(errors);
      setError('Please correct the highlighted fields below.');
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    const res = await register(form);
    setSubmitting(false);

    if (!res.ok) {
      if (res.validationErrors) {
        setFieldErrors({
          name: res.validationErrors.fullName || '',
          email: res.validationErrors.email || '',
          password: res.validationErrors.password || '',
          company: res.validationErrors.companyName || '',
        });
      }
      setError(res.error);
      return;
    }

    navigate('/login', {
      state: {
        registeredEmail: res.email,
        registeredMessage: 'Registration successful! Please log in with your email and password.',
      },
    });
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
            <Sparkles size={14} /> Create Your NovaHire Profile
          </span>
          <h1>Start Your AI-Powered Journey</h1>
          <p>
            Register as a Job Seeker to search jobs, analyze resumes, and track applications, or
            register as a Recruiter to publish roles and hire top talent.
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

          <ul className="auth-highlights">
            <li>BCrypt-hashed passwords and stateless JWT authentication</li>
            <li>PostgreSQL / JPA persistence for users and role profiles</li>
            <li>Dedicated role-based Candidate and Recruiter dashboards</li>
          </ul>
        </div>

        <div className="auth-form-card card animate-fade-up">
          <div className="auth-form-header">
            <h2>Create Account</h2>
            <p>Select your role and complete all required fields below.</p>
          </div>

          <div className="role-toggle-grid" role="group" aria-label="Account role">
            <button
              type="button"
              className={`role-toggle-btn ${form.role === 'JOB_SEEKER' ? 'active' : ''}`}
              onClick={() => handleChange('role', 'JOB_SEEKER')}
            >
              <UserPlus size={17} /> Job Seeker
            </button>
            <button
              type="button"
              className={`role-toggle-btn ${form.role === 'RECRUITER' ? 'active' : ''}`}
              onClick={() => handleChange('role', 'RECRUITER')}
            >
              <Briefcase size={17} /> Recruiter
            </button>
          </div>

          {error && (
            <div className="auth-alert-error" role="alert">
              <AlertCircle size={18} />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="auth-form" noValidate>
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="reg-name">
                  Full Name *
                </label>
                <input
                  id="reg-name"
                  name="fullName"
                  type="text"
                  autoComplete="name"
                  className={`form-input ${fieldErrors.name ? 'input-error' : ''}`}
                  placeholder="e.g. Riya Verma"
                  value={form.name}
                  onChange={(e) => handleChange('name', e.target.value)}
                  aria-invalid={Boolean(fieldErrors.name)}
                  aria-describedby={fieldErrors.name ? 'reg-name-error' : undefined}
                />
                {fieldErrors.name && (
                  <span id="reg-name-error" className="field-error-text">
                    {fieldErrors.name}
                  </span>
                )}
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="reg-email">
                  Email Address *
                </label>
                <input
                  id="reg-email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  className={`form-input ${fieldErrors.email ? 'input-error' : ''}`}
                  placeholder="riya@example.com"
                  value={form.email}
                  onChange={(e) => handleChange('email', e.target.value)}
                  aria-invalid={Boolean(fieldErrors.email)}
                  aria-describedby={fieldErrors.email ? 'reg-email-error' : undefined}
                />
                {fieldErrors.email && (
                  <span id="reg-email-error" className="field-error-text">
                    {fieldErrors.email}
                  </span>
                )}
              </div>
            </div>

            {form.role === 'RECRUITER' ? (
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label" htmlFor="reg-company">
                    Company Name *
                  </label>
                  <input
                    id="reg-company"
                    name="companyName"
                    type="text"
                    autoComplete="organization"
                    className={`form-input ${fieldErrors.company ? 'input-error' : ''}`}
                    placeholder="e.g. CloudScale Systems"
                    value={form.company}
                    onChange={(e) => handleChange('company', e.target.value)}
                    aria-invalid={Boolean(fieldErrors.company)}
                    aria-describedby={fieldErrors.company ? 'reg-company-error' : undefined}
                  />
                  {fieldErrors.company && (
                    <span id="reg-company-error" className="field-error-text">
                      {fieldErrors.company}
                    </span>
                  )}
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="reg-loc">
                    Office Location
                  </label>
                  <input
                    id="reg-loc"
                    type="text"
                    className="form-input"
                    value={form.location}
                    onChange={(e) => handleChange('location', e.target.value)}
                  />
                </div>
              </div>
            ) : (
              <>
                <div className="grid-2">
                  <div className="form-group">
                    <label className="form-label" htmlFor="reg-title">
                      Target Role
                    </label>
                    <input
                      id="reg-title"
                      type="text"
                      className="form-input"
                      value={form.targetTitle}
                      onChange={(e) => handleChange('targetTitle', e.target.value)}
                    />
                  </div>
                  <div className="form-group">
                    <label className="form-label" htmlFor="reg-loc-seeker">
                      Preferred Location
                    </label>
                    <input
                      id="reg-loc-seeker"
                      type="text"
                      className="form-input"
                      value={form.location}
                      onChange={(e) => handleChange('location', e.target.value)}
                    />
                  </div>
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="reg-skills">
                    Key Skills (comma separated)
                  </label>
                  <input
                    id="reg-skills"
                    type="text"
                    className="form-input"
                    value={form.skills}
                    onChange={(e) => handleChange('skills', e.target.value)}
                  />
                </div>
              </>
            )}

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="reg-pass">
                  Password *
                </label>
                <div className="password-input-wrap">
                  <input
                    id="reg-pass"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="new-password"
                    className={`form-input password-input ${fieldErrors.password ? 'input-error' : ''}`}
                    placeholder="Min. 6 characters"
                    value={form.password}
                    onChange={(e) => handleChange('password', e.target.value)}
                    aria-invalid={Boolean(fieldErrors.password)}
                    aria-describedby={fieldErrors.password ? 'reg-pass-error' : undefined}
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
                  <span id="reg-pass-error" className="field-error-text">
                    {fieldErrors.password}
                  </span>
                )}
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="reg-confirm">
                  Confirm Password *
                </label>
                <div className="password-input-wrap">
                  <input
                    id="reg-confirm"
                    name="confirmPassword"
                    type={showConfirmPassword ? 'text' : 'password'}
                    autoComplete="new-password"
                    className={`form-input password-input ${
                      fieldErrors.confirmPassword ? 'input-error' : ''
                    }`}
                    placeholder="Re-enter password"
                    value={form.confirmPassword}
                    onChange={(e) => handleChange('confirmPassword', e.target.value)}
                    aria-invalid={Boolean(fieldErrors.confirmPassword)}
                    aria-describedby={
                      fieldErrors.confirmPassword ? 'reg-confirm-error' : undefined
                    }
                  />
                  <button
                    type="button"
                    className="password-toggle-btn"
                    onClick={() => setShowConfirmPassword((prev) => !prev)}
                    aria-label={
                      showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'
                    }
                  >
                    {showConfirmPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                  </button>
                </div>
                {fieldErrors.confirmPassword && (
                  <span id="reg-confirm-error" className="field-error-text">
                    {fieldErrors.confirmPassword}
                  </span>
                )}
              </div>
            </div>

            {form.password && (
              <div className="password-rules-box">
                <span className="password-strength-label">
                  Password strength: <strong>{strength.label}</strong>
                </span>
                <div className="password-rules-list">
                  <span className={`password-rule ${strength.checks.minLength ? 'met' : ''}`}>
                    <Check size={13} /> 6+ characters
                  </span>
                  <span className={`password-rule ${strength.checks.hasNumber ? 'met' : ''}`}>
                    <Check size={13} /> Includes a number
                  </span>
                  <span className={`password-rule ${passwordsMatch ? 'met' : ''}`}>
                    <Check size={13} /> Passwords match
                  </span>
                </div>
              </div>
            )}

            <button
              type="submit"
              className="btn btn-glow auth-submit-btn"
              disabled={submitting}
            >
              {submitting ? 'Creating Account...' : 'Register'}
            </button>
          </form>

          <p className="auth-footer-text">
            Already have an account? <Link to="/login">Login here</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
