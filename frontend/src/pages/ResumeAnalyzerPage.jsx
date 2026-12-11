import React, { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Award,
  Briefcase,
  CheckCircle2,
  Cpu,
  FileText,
  FolderGit2,
  GraduationCap,
  Sparkles,
  UploadCloud,
  Wand2,
} from 'lucide-react';
import { apiRequest } from '../api/apiClient';
import {
  JOB_CATEGORIES,
  SAMPLE_RESUME_PRESETS,
  SAMPLE_RESUME_TEXT,
} from '../data/sampleData';
import { usePortal } from '../context/AuthContext';
import { getHomePathForRole } from '../components/ProtectedRoute';
import { analyzeResumeText } from '../utils/resumeAnalyzer';
import MatchScoreGauge from '../components/MatchScoreGauge';
import SampleDataBanner from '../components/SampleDataBanner';
import './ResumeAnalyzerPage.css';

export default function ResumeAnalyzerPage() {
  const { token, currentUser } = usePortal();
  const [selectedRole, setSelectedRole] = useState(JOB_CATEGORIES[0]);
  const [resumeText, setResumeText] = useState(SAMPLE_RESUME_TEXT);
  const [uploadedFile, setUploadedFile] = useState(null);
  const [useDemoMode, setUseDemoMode] = useState(true);
  const [backendResult, setBackendResult] = useState(null);
  const [apiError, setApiError] = useState('');
  const [loading, setLoading] = useState(false);

  const localFallback = useMemo(
    () => analyzeResumeText(resumeText, ['Java', 'SQL', 'HTML', 'CSS', 'JavaScript']),
    [resumeText]
  );

  const handleFileUpload = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadedFile(file);
    setApiError('');

    if (file.type === 'text/plain' || file.name.endsWith('.txt') || file.name.endsWith('.md')) {
      const reader = new FileReader();
      reader.onload = (evt) => {
        if (typeof evt.target?.result === 'string') {
          setResumeText(evt.target.result);
        }
      };
      reader.readAsText(file);
    }
  };

  const runBackendAnalysis = async () => {
    setApiError('');
    if (!token || (currentUser?.role !== 'JOB_SEEKER' && currentUser?.role !== 'ADMIN')) {
      setApiError('Sign in as a Job Seeker to run the backend PDF & AI Resume Analyzer.');
      return;
    }

    setLoading(true);
    try {
      let data;
      const isPdf = uploadedFile && uploadedFile.name.toLowerCase().endsWith('.pdf');
      if (isPdf) {
        const fd = new FormData();
        fd.append('file', uploadedFile);
        data = await apiRequest(
          `/ai/resume/analyze?targetRole=${encodeURIComponent(selectedRole)}&demo=${useDemoMode}`,
          { method: 'POST', token, body: fd, isFormData: true }
        );
        if (data?.extractedTextPreview && !data.ocrRequired) {
          setResumeText(data.extractedTextPreview);
        }
      } else {
        data = await apiRequest(`/ai/resume/analyze-text?demo=${useDemoMode}`, {
          method: 'POST',
          token,
          body: {
            fileName: uploadedFile?.name || 'pasted-resume.txt',
            targetRole: selectedRole,
            resumeText,
          },
        });
      }
      setBackendResult(data);
    } catch (err) {
      setApiError(err.message || 'Backend AI service failed.');
    } finally {
      setLoading(false);
    }
  };

  const displayScore = backendResult ? backendResult.overallScore : localFallback.overallScore;
  const skills = backendResult ? backendResult.identifiedSkills : localFallback.detectedSkills;
  const education = backendResult ? backendResult.education : [];
  const experience = backendResult ? backendResult.experience : [];
  const projects = backendResult ? backendResult.projects : [];
  const certifications = backendResult ? backendResult.certifications : [];
  const strengths = backendResult ? backendResult.strengths : [];
  const missingSkills = backendResult ? backendResult.missingSkills : localFallback.missingTargetSkills;
  const suggestions = backendResult ? backendResult.improvementSuggestions : localFallback.suggestions;
  const recommendedJobs = backendResult?.recommendedJobs || [];

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to={currentUser ? getHomePathForRole(currentUser.role) : '/'} className="back-link">
            <ArrowLeft size={16} /> {currentUser ? 'Back to Dashboard' : 'Back to Home'}
          </Link>
          <span className="chip chip-navy">
            <Sparkles size={14} /> Grounded AI & PDFBox Resume Analyzer
          </span>
          <h1>AI Resume Analyzer</h1>
          <p>
            Upload a PDF resume or paste text to extract verified skills, education, work
            experience, projects, and certifications—never invented—and match against open jobs.
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          {apiError && <div className="auth-alert-error">{apiError}</div>}

          {backendResult?.ocrRequired && (
            <div className="auth-alert-error">
              <strong>OCR Required (Scanned PDF Detected):</strong> {backendResult.ocrMessage}
            </div>
          )}

          {backendResult && !backendResult.ocrRequired && (
            <div
              className="sample-banner"
              style={{
                background: backendResult.demoMode
                  ? 'rgba(37, 99, 235, 0.08)'
                  : 'var(--success-bg)',
                borderColor: backendResult.demoMode
                  ? 'rgba(37, 99, 235, 0.25)'
                  : 'var(--success-border)',
              }}
            >
              <span className="sample-banner-badge">
                {backendResult.demoMode ? 'BASIC EXTRACTION & DEMO' : 'LIVE AI API (GROUNDED)'}
              </span>
              <span className="sample-banner-text">
                {backendResult.notice ||
                  `Analyzed via ${backendResult.provider} and saved to resumes table (ID #${backendResult.savedResumeId}).`}
              </span>
            </div>
          )}

          <div className="analyzer-grid">
            {/* LEFT INPUT PANEL */}
            <div className="card analyzer-input-card">
              <div className="analyzer-controls-top">
                <div className="form-group" style={{ flex: 1 }}>
                  <label className="form-label" htmlFor="target-role">
                    Target Job Category
                  </label>
                  <select
                    id="target-role"
                    className="form-select"
                    value={selectedRole}
                    onChange={(e) => setSelectedRole(e.target.value)}
                  >
                    {JOB_CATEGORIES.map((cat) => (
                      <option key={cat} value={cat}>
                        {cat}
                      </option>
                    ))}
                  </select>
                </div>

                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setResumeText('');
                    setUploadedFile(null);
                    setBackendResult(null);
                  }}
                >
                  Clear
                </button>
              </div>

              <div className="skill-group">
                <span className="skill-group-label">Sample Resume Presets (Demo)</span>
                <div className="skill-chips-row">
                  {SAMPLE_RESUME_PRESETS.map((preset) => (
                    <button
                      key={preset.id}
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => {
                        setResumeText(preset.text);
                        setSelectedRole(preset.role);
                        setUploadedFile(null);
                        setBackendResult(null);
                      }}
                    >
                      <Wand2 size={13} /> {preset.label}
                    </button>
                  ))}
                </div>
              </div>

              <label htmlFor="analyzer-file" className="analyzer-upload-strip">
                <UploadCloud size={18} />
                <span>
                  {uploadedFile
                    ? `Selected: ${uploadedFile.name} — click "Analyze Resume" below`
                    : 'Upload PDF resume (extracted via Apache PDFBox) or .TXT file'}
                </span>
                <input
                  id="analyzer-file"
                  type="file"
                  accept=".pdf,.txt,.md"
                  onChange={handleFileUpload}
                  className="sr-only-input"
                />
              </label>

              <div className="form-group">
                <label className="form-label" htmlFor="resume-textarea">
                  Resume Text ({localFallback.wordCount} words)
                </label>
                <textarea
                  id="resume-textarea"
                  rows={13}
                  className="form-textarea analyzer-textarea"
                  placeholder="Paste your resume text or upload a PDF above..."
                  value={resumeText}
                  onChange={(e) => setResumeText(e.target.value)}
                />
              </div>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  gap: '12px',
                  flexWrap: 'wrap',
                }}
              >
                <label style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', fontSize: '0.85rem' }}>
                  <input
                    type="checkbox"
                    checked={useDemoMode}
                    onChange={(e) => setUseDemoMode(e.target.checked)}
                  />
                  Basic Extraction / Demo Mode (uncheck to require live <code>AI_API_KEY</code>)
                </label>
                <button
                  type="button"
                  className="btn btn-glow"
                  disabled={loading}
                  onClick={runBackendAnalysis}
                >
                  <Cpu size={16} /> {loading ? 'Analyzing...' : 'Analyze Resume'}
                </button>
              </div>
            </div>

            {/* RIGHT RESULTS PANEL */}
            <div className="analyzer-results-col">
              <div className="card-navy analyzer-score-card">
                <div className="score-card-top">
                  <div>
                    <span className="chip chip-navy">Resume Quality Score</span>
                    <h2>{selectedRole}</h2>
                    <p>
                      {backendResult
                        ? `Verified ${skills.length} skill(s) directly from your resume text.`
                        : 'Click "Analyze Resume" to run backend extraction, section parsing, and job matching.'}
                    </p>
                  </div>
                  <MatchScoreGauge score={displayScore} label="Quality" size={124} />
                </div>
              </div>

              {/* SECTION 1: VERIFIED EXTRACTED INFORMATION */}
              <div className="card analyzer-box">
                <h3>
                  <FileText size={18} /> Verified Extracted Information (From Resume Text)
                </h3>

                <div className="skill-group">
                  <span className="skill-group-label">Identified Skills</span>
                  <div className="skill-chips-row">
                    {skills.length > 0 ? (
                      skills.map((skill) => (
                        <span key={skill} className="chip chip-matched">
                          <CheckCircle2 size={13} /> {skill}
                        </span>
                      ))
                    ) : (
                      <span className="muted-empty">No skills detected in resume text.</span>
                    )}
                  </div>
                </div>

                {backendResult && (
                  <>
                    <div className="skill-group">
                      <span className="skill-group-label">
                        <GraduationCap size={13} /> Education
                      </span>
                      {education.length > 0 ? (
                        <ul className="suggestions-list">
                          {education.map((e) => (
                            <li key={e}>{e}</li>
                          ))}
                        </ul>
                      ) : (
                        <span className="muted-empty">No education section found in text.</span>
                      )}
                    </div>

                    <div className="skill-group">
                      <span className="skill-group-label">
                        <Briefcase size={13} /> Work Experience
                      </span>
                      {experience.length > 0 ? (
                        <ul className="suggestions-list">
                          {experience.map((e) => (
                            <li key={e}>{e}</li>
                          ))}
                        </ul>
                      ) : (
                        <span className="muted-empty">No work experience lines found in text.</span>
                      )}
                    </div>

                    <div className="skill-group">
                      <span className="skill-group-label">
                        <FolderGit2 size={13} /> Projects
                      </span>
                      {projects.length > 0 ? (
                        <ul className="suggestions-list">
                          {projects.map((p) => (
                            <li key={p}>{p}</li>
                          ))}
                        </ul>
                      ) : (
                        <span className="muted-empty">No projects section found in text.</span>
                      )}
                    </div>

                    <div className="skill-group">
                      <span className="skill-group-label">
                        <Award size={13} /> Certifications
                      </span>
                      {certifications.length > 0 ? (
                        <ul className="suggestions-list">
                          {certifications.map((c) => (
                            <li key={c}>{c}</li>
                          ))}
                        </ul>
                      ) : (
                        <span className="muted-empty">No certifications listed in text.</span>
                      )}
                    </div>
                  </>
                )}
              </div>

              {/* SECTION 2: AI INSIGHTS & SUGGESTIONS */}
              <div className="card analyzer-box">
                <h3>Strengths, Missing Skills & Improvement Suggestions</h3>

                {strengths.length > 0 && (
                  <div className="skill-group">
                    <span className="skill-group-label">Strengths</span>
                    <ul className="suggestions-list">
                      {strengths.map((s) => (
                        <li key={s}>{s}</li>
                      ))}
                    </ul>
                  </div>
                )}

                <div className="skill-group">
                  <span className="skill-group-label">Missing Skills for {selectedRole}</span>
                  <div className="skill-chips-row">
                    {missingSkills.length > 0 ? (
                      missingSkills.map((skill) => (
                        <span key={skill} className="chip chip-missing">
                          <AlertCircle size={13} /> {skill}
                        </span>
                      ))
                    ) : (
                      <span className="chip chip-matched">Core role skills covered!</span>
                    )}
                  </div>
                </div>

                <div className="skill-group">
                  <span className="skill-group-label">Suggestions to Improve</span>
                  <ul className="suggestions-list">
                    {suggestions.map((tip) => (
                      <li key={tip}>{tip}</li>
                    ))}
                  </ul>
                </div>
              </div>

              {/* SECTION 3: SUITABLE JOB RECOMMENDATIONS */}
              {recommendedJobs.length > 0 && (
                <div className="card analyzer-box">
                  <h3>Suitable Job Recommendations</h3>
                  <small style={{ color: 'var(--text-muted)' }}>
                    {backendResult.matchDisclaimer}
                  </small>
                  <div className="matched-mini-list">
                    {recommendedJobs.map((rec) => (
                      <Link
                        key={rec.jobId}
                        to={`/jobs/${rec.jobId}`}
                        className="matched-mini-item"
                        style={{ flexDirection: 'column', alignItems: 'stretch', gap: '8px' }}
                      >
                        <div style={{ display: 'flex', justifyContent: 'space-between', gap: '8px' }}>
                          <div>
                            <strong>{rec.title}</strong>
                            <small>
                              {rec.companyName} • {rec.category} • {rec.location}
                              {rec.demoData ? ' (DEMO DATA)' : ''}
                            </small>
                          </div>
                          <span className="ai-match-pill">{rec.matchScore}% Skill Match</span>
                        </div>
                        <small style={{ color: 'var(--text-secondary)' }}>
                          {rec.matchExplanation}
                        </small>
                      </Link>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
