import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, Plus } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { JOB_CATEGORIES } from '../data/sampleData';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function RecruiterPostJobPage() {
  const { currentUser, createJob } = usePortal();
  const navigate = useNavigate();

  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [jobForm, setJobForm] = useState({
    title: '',
    company: currentUser?.company || 'TCS',
    category: JOB_CATEGORIES[0],
    location: 'Bengaluru, India',
    workMode: 'Hybrid',
    jobType: 'Full-time',
    experienceLevel: '1-3 Years',
    salaryMin: 800000,
    salaryMax: 1400000,
    salaryDisplay: '₹8L – ₹14L / yr',
    skills: 'Java, Spring Boot, SQL, HTML, CSS',
    summary: '',
  });

  const handleCreateJob = async (e) => {
    e.preventDefault();
    if (!jobForm.title.trim() || !jobForm.company.trim() || !jobForm.summary.trim()) {
      setFormError('Please enter a job title, company name, and summary.');
      return;
    }

    const parsedSkills = jobForm.skills
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

    setSubmitting(true);
    setFormError('');
    try {
      await createJob({
        title: jobForm.title.trim(),
        company: jobForm.company.trim(),
        category: jobForm.category,
        location: jobForm.location.trim(),
        workMode: jobForm.workMode,
        jobType: jobForm.jobType,
        experienceLevel: jobForm.experienceLevel.trim(),
        salaryMin: Number(jobForm.salaryMin) || 500000,
        salaryMax: Number(jobForm.salaryMax) || 1200000,
        salaryDisplay: jobForm.salaryDisplay.trim(),
        recruiterEmail: currentUser?.email || '',
        skills: parsedSkills.length ? parsedSkills : ['Java', 'SQL'],
        summary: jobForm.summary.trim(),
        description: jobForm.summary.trim(),
      });
      navigate('/recruiter/manage-jobs');
    } catch (err) {
      setFormError(err.message || 'Could not publish job.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to="/recruiter-dashboard" className="back-link">
            <ArrowLeft size={16} /> Back to Recruiter Dashboard
          </Link>
          <h1>Post a New Job</h1>
          <p>Publish an open position with category, required skills, and salary range.</p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          <div className="card dashboard-form-panel animate-fade-up">
            <h3>Job Details</h3>
            {formError && <div className="auth-alert-error">{formError}</div>}
            <form onSubmit={handleCreateJob} className="panel-form-grid">
              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label" htmlFor="post-title">
                    Job Title *
                  </label>
                  <input
                    id="post-title"
                    type="text"
                    className="form-input"
                    placeholder="e.g. Python & FastAPI Developer"
                    value={jobForm.title}
                    onChange={(e) => setJobForm({ ...jobForm, title: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="post-company">
                    Company *
                  </label>
                  <input
                    id="post-company"
                    type="text"
                    className="form-input"
                    value={jobForm.company}
                    onChange={(e) => setJobForm({ ...jobForm, company: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="post-category">
                    Job Category *
                  </label>
                  <select
                    id="post-category"
                    className="form-select"
                    value={jobForm.category}
                    onChange={(e) => setJobForm({ ...jobForm, category: e.target.value })}
                  >
                    {JOB_CATEGORIES.map((cat) => (
                      <option key={cat} value={cat}>
                        {cat}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid-4">
                <div className="form-group">
                  <label className="form-label" htmlFor="post-loc">
                    Location
                  </label>
                  <input
                    id="post-loc"
                    type="text"
                    className="form-input"
                    value={jobForm.location}
                    onChange={(e) => setJobForm({ ...jobForm, location: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="post-mode">
                    Work Mode
                  </label>
                  <select
                    id="post-mode"
                    className="form-select"
                    value={jobForm.workMode}
                    onChange={(e) => setJobForm({ ...jobForm, workMode: e.target.value })}
                  >
                    <option value="Hybrid">Hybrid</option>
                    <option value="Remote">Remote</option>
                    <option value="On-site">On-site</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="post-type">
                    Employment Type
                  </label>
                  <select
                    id="post-type"
                    className="form-select"
                    value={jobForm.jobType}
                    onChange={(e) => setJobForm({ ...jobForm, jobType: e.target.value })}
                  >
                    <option value="Full-time">Full-time</option>
                    <option value="Part-time">Part-time</option>
                    <option value="Internship">Internship</option>
                    <option value="Contract">Contract</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="post-exp">
                    Experience Level
                  </label>
                  <select
                    id="post-exp"
                    className="form-select"
                    value={jobForm.experienceLevel}
                    onChange={(e) => setJobForm({ ...jobForm, experienceLevel: e.target.value })}
                  >
                    <option value="Fresher (0-1 Years)">Fresher (0-1 Years)</option>
                    <option value="1-3 Years">1-3 Years</option>
                    <option value="2-5 Years">2-5 Years</option>
                    <option value="3-6 Years">3-6 Years</option>
                  </select>
                </div>
              </div>

              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label" htmlFor="post-sal-min">
                    Min Salary (INR/yr)
                  </label>
                  <input
                    id="post-sal-min"
                    type="number"
                    className="form-input"
                    value={jobForm.salaryMin}
                    onChange={(e) => setJobForm({ ...jobForm, salaryMin: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="post-sal-max">
                    Max Salary (INR/yr)
                  </label>
                  <input
                    id="post-sal-max"
                    type="number"
                    className="form-input"
                    value={jobForm.salaryMax}
                    onChange={(e) => setJobForm({ ...jobForm, salaryMax: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="post-sal">
                    Salary Display
                  </label>
                  <input
                    id="post-sal"
                    type="text"
                    className="form-input"
                    value={jobForm.salaryDisplay}
                    onChange={(e) => setJobForm({ ...jobForm, salaryDisplay: e.target.value })}
                  />
                </div>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="post-skills">
                  Required Skills (comma separated)
                </label>
                <input
                  id="post-skills"
                  type="text"
                  className="form-input"
                  value={jobForm.skills}
                  onChange={(e) => setJobForm({ ...jobForm, skills: e.target.value })}
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="post-summary">
                  Role Summary & Description *
                </label>
                <textarea
                  id="post-summary"
                  rows={4}
                  className="form-textarea"
                  placeholder="Describe what the candidate will build and own..."
                  value={jobForm.summary}
                  onChange={(e) => setJobForm({ ...jobForm, summary: e.target.value })}
                />
              </div>

              <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap' }}>
                <button type="submit" className="btn btn-glow" disabled={submitting}>
                  <Plus size={16} /> {submitting ? 'Publishing...' : 'Publish Job Posting'}
                </button>
                <Link to="/recruiter-dashboard" className="btn btn-secondary">
                  Cancel
                </Link>
              </div>
            </form>
          </div>
        </div>
      </section>
    </div>
  );
}
