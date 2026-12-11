import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Save } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import SampleDataBanner from '../components/SampleDataBanner';
import './DashboardPages.css';

export default function RecruiterProfilePage() {
  const { currentUser, updateRecruiterProfile } = usePortal();

  const [profileForm, setProfileForm] = useState({
    companyName: currentUser?.company || 'CloudScale Systems',
    companyWebsite: currentUser?.companyWebsite || '',
    designation: currentUser?.designation || 'Technical Recruiter',
    location: currentUser?.location || 'Bengaluru, India',
    aboutCompany: currentUser?.aboutCompany || '',
  });
  const [profileMsg, setProfileMsg] = useState('');
  const [profileErr, setProfileErr] = useState('');

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setProfileMsg('');
    setProfileErr('');
    try {
      await updateRecruiterProfile({
        companyName: profileForm.companyName.trim(),
        companyWebsite: profileForm.companyWebsite.trim(),
        designation: profileForm.designation.trim(),
        location: profileForm.location.trim(),
        aboutCompany: profileForm.aboutCompany.trim(),
      });
      setProfileMsg('Recruiter profile saved to backend!');
    } catch (err) {
      setProfileErr(err.message || 'Could not save recruiter profile.');
    }
  };

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link to="/recruiter-dashboard" className="back-link">
            <ArrowLeft size={16} /> Back to Recruiter Dashboard
          </Link>
          <h1>My Profile</h1>
          <p>
            Manage your company details and recruiter contact information for{' '}
            <strong>{currentUser?.email}</strong>.
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          <div className="card dashboard-form-panel animate-fade-up">
            <h3>Recruiter & Company Profile</h3>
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
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label" htmlFor="rec-comp">
                    Company Name *
                  </label>
                  <input
                    id="rec-comp"
                    type="text"
                    className="form-input"
                    value={profileForm.companyName}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, companyName: e.target.value })
                    }
                    required
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="rec-web">
                    Company Website
                  </label>
                  <input
                    id="rec-web"
                    type="url"
                    className="form-input"
                    placeholder="https://company.example.com"
                    value={profileForm.companyWebsite}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, companyWebsite: e.target.value })
                    }
                  />
                </div>
              </div>

              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label" htmlFor="rec-desig">
                    Designation
                  </label>
                  <input
                    id="rec-desig"
                    type="text"
                    className="form-input"
                    value={profileForm.designation}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, designation: e.target.value })
                    }
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="rec-loc">
                    Location
                  </label>
                  <input
                    id="rec-loc"
                    type="text"
                    className="form-input"
                    value={profileForm.location}
                    onChange={(e) =>
                      setProfileForm({ ...profileForm, location: e.target.value })
                    }
                  />
                </div>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="rec-about">
                  About Company
                </label>
                <textarea
                  id="rec-about"
                  rows={4}
                  className="form-textarea"
                  value={profileForm.aboutCompany}
                  onChange={(e) =>
                    setProfileForm({ ...profileForm, aboutCompany: e.target.value })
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
