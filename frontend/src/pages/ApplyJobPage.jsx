import React, { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  CheckCircle2,
  FileText,
  Send,
  Sparkles,
  UploadCloud,
} from 'lucide-react';
import { apiRequest } from '../api/apiClient';
import { usePortal } from '../context/AuthContext';
import { calculateSkillMatch } from '../utils/resumeAnalyzer';
import './ApplyJobPage.css';

export default function ApplyJobPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { jobs, currentUser, token, submitApplication, loginAsSampleRole } = usePortal();

  const job = jobs.find((j) => String(j.id) === String(id));

  const [form, setForm] = useState({
    applicantName: currentUser?.name || '',
    applicantEmail: currentUser?.email || '',
    phone: '+91 98765 43210',
    expectedSalary: job?.salaryDisplay || '₹14,00,000',
    portfolioUrl: 'https://github.com/developer-portfolio',
    coverLetter: '',
    resumeFileName: '',
    resumeFileSize: '',
  });
  const [selectedFile, setSelectedFile] = useState(null);
  const [error, setError] = useState('');
  const [submittedApp, setSubmittedApp] = useState(null);

  if (!job) {
    return (
      <div className="container section">
        <div className="empty-state card">
          <h2>Job Not Found</h2>
          <Link to="/jobs" className="btn btn-primary">
            Browse Jobs
          </Link>
        </div>
      </div>
    );
  }

  const userSkills =
    currentUser?.skills?.length > 0
      ? currentUser.skills
      : ['Java 21', 'Spring Boot', 'React.js', 'PostgreSQL'];
  const matchScore = calculateSkillMatch(userSkills, job.skills);

  const handleFileChange = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setSelectedFile(file);
    const kb = Math.max(1, Math.round(file.size / 1024));
    setForm((prev) => ({
      ...prev,
      resumeFileName: file.name,
      resumeFileSize: `${kb} KB`,
    }));
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!currentUser || currentUser.role !== 'JOB_SEEKER') {
      setError('Please sign in as a Job Seeker to apply for jobs.');
      return;
    }
    if (!form.applicantName.trim() || !form.applicantEmail.trim()) {
      setError('Please enter your full name and email address.');
      return;
    }
    if (!form.resumeFileName) {
      setError('Please attach a resume file (PDF, DOCX, or TXT).');
      return;
    }
    if (form.coverLetter.trim().length < 20) {
      setError('Please write a brief cover note (at least 20 characters).');
      return;
    }

    try {
      let resumeId = null;
      if (token && selectedFile) {
        try {
          const savedResume = await apiRequest('/resumes', {
            method: 'POST',
            token,
            body: {
              fileName: selectedFile.name,
              contentType: selectedFile.type || 'application/pdf',
              fileSizeBytes: selectedFile.size,
              extractedText: `Uploaded resume ${selectedFile.name} for ${job.title}`,
              parsedSkills: userSkills,
              aiScore: matchScore,
            },
          });
          resumeId = savedResume?.id || null;
        } catch {
          // Non-fatal: application still stores resumeFileName
        }
      }

      const created = await submitApplication({
        jobId: job.id,
        resumeId,
        jobTitle: job.title,
        company: job.company,
        applicantName: form.applicantName.trim(),
        applicantEmail: form.applicantEmail.trim().toLowerCase(),
        resumeFileName: form.resumeFileName,
        expectedSalary: form.expectedSalary.trim(),
        coverLetter: form.coverLetter.trim(),
        matchScore,
      });

      setSubmittedApp(created);
    } catch (err) {
      setError(err.message || 'Could not submit application.');
    }
  };

  if (submittedApp) {
    return (
      <div className="container section">
        <div className="apply-success-card card animate-fade-up">
          <div className="success-icon-ring">
            <CheckCircle2 size={38} />
          </div>
          <h2>Application Submitted!</h2>
          <p>
            Your application for <strong>{job.title}</strong> at <strong>{job.company}</strong>{' '}
            has been recorded with resume <code>{submittedApp.resumeFileName}</code>.
          </p>
          <div className="success-actions">
            <button
              type="button"
              className="btn btn-glow"
              onClick={() => navigate('/candidate-dashboard')}
            >
              Track in Candidate Dashboard
            </button>
            <Link to="/jobs" className="btn btn-secondary">
              Browse More Jobs
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to={`/jobs/${job.id}`} className="back-link">
            <ArrowLeft size={16} /> Back to Job Details
          </Link>
          <h1>Apply for {job.title}</h1>
          <p>
            {job.company} • {job.location} ({job.workMode}) • {job.salaryDisplay}
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container apply-grid">
          <form className="card apply-form-card" onSubmit={handleSubmit}>
            <h2>Candidate Application Form</h2>
            <p className="apply-subtext">
              Your submitted application immediately appears in both Candidate & Recruiter
              dashboards.
            </p>

            {(!currentUser || currentUser.role !== 'JOB_SEEKER') && (
              <div className="sample-banner" style={{ marginBottom: 0 }}>
                <span className="sample-banner-text">
                  Job Seeker login is required to submit applications to the backend.
                </span>
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => loginAsSampleRole('JOB_SEEKER')}
                >
                  Sign in as Sample Job Seeker
                </button>
              </div>
            )}

            {error && <div className="auth-alert-error">{error}</div>}

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="app-name">
                  Full Name *
                </label>
                <input
                  id="app-name"
                  type="text"
                  className="form-input"
                  value={form.applicantName}
                  onChange={(e) => setForm({ ...form, applicantName: e.target.value })}
                  placeholder="Aarav Sharma"
                />
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="app-email">
                  Email Address *
                </label>
                <input
                  id="app-email"
                  type="email"
                  className="form-input"
                  value={form.applicantEmail}
                  onChange={(e) => setForm({ ...form, applicantEmail: e.target.value })}
                  placeholder="seeker@novahire.demo"
                />
              </div>
            </div>

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="app-salary">
                  Expected Compensation
                </label>
                <input
                  id="app-salary"
                  type="text"
                  className="form-input"
                  value={form.expectedSalary}
                  onChange={(e) => setForm({ ...form, expectedSalary: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="app-portfolio">
                  GitHub / LinkedIn URL
                </label>
                <input
                  id="app-portfolio"
                  type="url"
                  className="form-input"
                  value={form.portfolioUrl}
                  onChange={(e) => setForm({ ...form, portfolioUrl: e.target.value })}
                />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="resume-upload">
                Upload Resume (PDF, DOCX, or TXT) *
              </label>
              <label htmlFor="resume-upload" className="upload-dropzone">
                <UploadCloud size={28} />
                {form.resumeFileName ? (
                  <span className="uploaded-file-pill">
                    <FileText size={16} /> {form.resumeFileName} ({form.resumeFileSize})
                  </span>
                ) : (
                  <span>Click to select a resume file from your computer</span>
                )}
                <input
                  id="resume-upload"
                  type="file"
                  accept=".pdf,.doc,.docx,.txt"
                  onChange={handleFileChange}
                  className="sr-only-input"
                />
              </label>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="app-cover">
                Why are you a great fit for this role? *
              </label>
              <textarea
                id="app-cover"
                rows={4}
                className="form-textarea"
                placeholder="Highlight your Java, Spring Boot, React.js, or database experience..."
                value={form.coverLetter}
                onChange={(e) => setForm({ ...form, coverLetter: e.target.value })}
              />
            </div>

            <button type="submit" className="btn btn-glow">
              <Send size={16} /> Submit Application
            </button>
          </form>

          <aside className="card-navy apply-summary-card">
            <span className="chip chip-navy">
              <Sparkles size={14} /> Pre-Submit Check
            </span>
            <h3>AI Match Estimate: {matchScore}%</h3>
            <p>
              Based on your current profile skills compared with {job.company}’s requirements:
            </p>
            <div className="apply-skills-list">
              {job.skills.map((skill) => (
                <span key={skill} className="chip chip-navy">
                  {skill}
                </span>
              ))}
            </div>
            <Link to="/resume-analyzer" className="btn btn-outline-light btn-sm">
              Improve Score in Resume Analyzer
            </Link>
          </aside>
        </div>
      </section>
    </div>
  );
}
