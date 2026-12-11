import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, Briefcase, Eye, EyeOff, Sparkles, UserPlus } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import './AuthPages.css';

export default function RegisterPage() {
  const { register } = usePortal();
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
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.name.trim() || !form.email.trim() || !form.password) {
      setError('Please fill in all required fields.');
      return;
    }
    if (form.password.length < 6) {
      setError('Password must be at least 6 characters.');
      return;
    }
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    if (form.role === 'RECRUITER' && !form.company.trim()) {
      setError('Please provide your company name for a Recruiter account.');
      return;
    }

    setSubmitting(true);
    const res = await register(form);
    setSubmitting(false);
    if (!res.ok) {
      setError(res.error);
      return;
    }

    // Sequential flow: Home -> Register -> Login -> Dashboard
    navigate('/login', {
      state: {
        registeredEmail: res.email,
        registeredMessage: 'Registration successful! Please log in to open your dashboard.',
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
          <ul className="auth-highlights">
            <li>BCrypt-hashed passwords and JWT authentication</li>
            <li>Personalized AI job match scores across all listings</li>
            <li>Dedicated role-based Candidate and Recruiter dashboards</li>
          </ul>
        </div>

        <div className="auth-form-card card animate-fade-up">
          <div className="auth-form-header">
            <h2>Register</h2>
            <p>Choose your role and complete your details below.</p>
          </div>

          <div className="role-toggle-grid">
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

          {error && <div className="auth-alert-error">{error}</div>}

          <form onSubmit={handleSubmit} className="auth-form">
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="reg-name">
                  Full Name *
                </label>
                <input
                  id="reg-name"
                  type="text"
                  className="form-input"
                  placeholder="e.g. Riya Verma"
                  value={form.name}
                  onChange={(e) => handleChange('name', e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="reg-email">
                  Email Address *
                </label>
                <input
                  id="reg-email"
                  type="email"
                  className="form-input"
                  placeholder="riya@example.com"
                  value={form.email}
                  onChange={(e) => handleChange('email', e.target.value)}
                />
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
                    type="text"
                    className="form-input"
                    placeholder="e.g. CloudScale Systems"
                    value={form.company}
                    onChange={(e) => handleChange('company', e.target.value)}
                  />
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
                    type={showPassword ? 'text' : 'password'}
                    className="form-input password-input"
                    placeholder="Min. 6 characters"
                    value={form.password}
                    onChange={(e) => handleChange('password', e.target.value)}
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
              <div className="form-group">
                <label className="form-label" htmlFor="reg-confirm">
                  Confirm Password *
                </label>
                <input
                  id="reg-confirm"
                  type={showPassword ? 'text' : 'password'}
                  className="form-input"
                  placeholder="Re-enter password"
                  value={form.confirmPassword}
                  onChange={(e) => handleChange('confirmPassword', e.target.value)}
                />
              </div>
            </div>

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
