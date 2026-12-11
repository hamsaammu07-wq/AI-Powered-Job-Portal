import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Save } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function CandidateProfilePage() {
  const { currentUser, updateCandidateProfile } = usePortal();

  const userSkills =
    currentUser?.skills?.length > 0
      ? currentUser.skills
      : ['Java 21', 'Spring Boot', 'React.js', 'PostgreSQL'];

  const [profileForm, setProfileForm] = useState({
    headline: currentUser?.title || 'Java Full Stack Developer',
    location: currentUser?.location || 'Bengaluru, India',
    experienceYears: currentUser?.experienceYears ?? 1,
    skills: userSkills.join(', '),
    resumeSummary: currentUser?.resumeSummary || '',
    portfolioUrl: currentUser?.portfolioUrl || '',
  });
  const [profileMsg, setProfileMsg] = useState('');
  const [profileErr, setProfileErr] = useState('');

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setProfileMsg('');
    setProfileErr('');
    try {
      const parsed = profileForm.skills
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      await updateCandidateProfile({
        headline: profileForm.headline.trim(),
        location: profileForm.location.trim(),
        experienceYears: Number(profileForm.experienceYears) || 0,
        skills: parsed,
        resumeSummary: profileForm.resumeSummary.trim(),
        portfolioUrl: profileForm.portfolioUrl.trim(),
      });
      setProfileMsg('Profile saved to backend!');
    } catch (err) {
      setProfileErr(err.message || 'Could not update profile.');
    }
  };

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to="/candidate-dashboard" className="back-link">
            <ArrowLeft size={16} /> Back to Candidate Dashboard
          </Link>
          <h1>My Profile</h1>
          <p>
            Manage your headline, location, experience, skills, and portfolio for{' '}
            <strong>{currentUser?.email}</strong>.
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          <div className="card dashboard-form-panel animate-fade-up">
            <h3>Job Seeker Profile Details</h3>
            {profileErr && <div className="auth-alert-error">{profileErr}</div>}
            {profileMsg && (
              <div
                className="sample-banner"
                style={{
                  background: 'var(--success-bg)',
                  borderColor: 'var(--success-border)',
                  color: 'var(--success-text)',
                }}
              >
                <strong>{profileMsg}</strong>
              </div>
            )}

            <form className="panel-form-grid" onSubmit={handleSaveProfile}>
              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label" htmlFor="cand-headline">
                    Headline
                  </label>
                  <input
                    id="cand-headline"
                    type="text"
                    className="form-input"
                    value={profileForm.headline}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, headline: e.target.value })
                    }
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="cand-loc">
                    Location
                  </label>
                  <input
                    id="cand-loc"
                    type="text"
                    className="form-input"
                    value={profileForm.location}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, location: e.target.value })
                    }
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="cand-exp">
                    Experience (Years)
                  </label>
                  <input
                    id="cand-exp"
                    type="number"
                    min="0"
                    max="50"
                    className="form-input"
                    value={profileForm.experienceYears}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, experienceYears: e.target.value })
                    }
                  />
                </div>
              </div>

              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label" htmlFor="cand-skills">
                    Skills (comma separated)
                  </label>
                  <input
                    id="cand-skills"
                    type="text"
                    className="form-input"
                    value={profileForm.skills}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, skills: e.target.value })
                    }
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="cand-portfolio">
                    Portfolio / GitHub URL
                  </label>
                  <input
                    id="cand-portfolio"
                    type="url"
                    className="form-input"
                    placeholder="https://github.com/username"
                    value={profileForm.portfolioUrl}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, portfolioUrl: e.target.value })
                    }
                  />
                </div>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="cand-summary">
                  Resume Summary
                </label>
                <textarea
                  id="cand-summary"
                  rows={4}
                  className="form-textarea"
                  value={profileForm.resumeSummary}
                  onChange={(e) =>
                    setProfileForm({ ...profileForm, resumeSummary: e.target.value })
                  }
                />
              </div>

              <div>
                <button type="submit" className="btn btn-glow">
                  <Save size={15} /> Save Profile
                </button>
              </div>
            </form>
          </div>
        </div>
      </section>
    </div>
  );
}
