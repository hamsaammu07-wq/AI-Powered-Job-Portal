import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { API_BASE_URL, IS_API_CONFIGURED, apiRequest } from '../api/apiClient';
import {
  SAMPLE_APPLICATIONS,
  SAMPLE_JOBS,
  SAMPLE_USERS,
} from '../data/sampleData';

const PortalContext = createContext(null);

const STORAGE_KEYS = {
  CURRENT_USER: 'novahire_current_user_v2',
  TOKEN: 'novahire_jwt_token_v2',
  SAVED_JOBS: 'novahire_saved_jobs_v2',
};

function loadJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

function normalizeBackendJob(j) {
  const company = j.companyName || j.company || 'Tech Company';
  const words = company.trim().split(/\s+/);
  const companyCode =
    words.length >= 2
      ? (words[0][0] + words[1][0]).toUpperCase()
      : company.slice(0, 2).toUpperCase();

  return {
    id: String(j.id),
    title: j.title,
    company,
    companyCode: j.companyShortCode || companyCode,
    category: j.category || 'Software Engineer',
    location: j.location,
    workMode: j.workMode || 'Hybrid',
    jobType: j.jobType || 'Full-time',
    experienceLevel: j.experienceLevel || '1-3 Years',
    salaryMin: j.salaryMin || 0,
    salaryMax: j.salaryMax || 0,
    salaryDisplay: j.salaryDisplay || 'Competitive',
    postedAt: j.postedAt ? String(j.postedAt).slice(0, 10) : new Date().toISOString().slice(0, 10),
    recruiterId: j.recruiterId,
    recruiterName: j.recruiterName,
    status: j.status || 'ACTIVE',
    approvalStatus: j.approvalStatus || 'APPROVED',
    isSample: Boolean(j.demoData),
    skills: Array.isArray(j.skills) ? j.skills : [],
    summary: j.summary || '',
    description: j.description || j.summary || '',
    responsibilities: [
      'Design and build scalable services and clean user interfaces.',
      'Collaborate across engineering and product teams.',
    ],
    requirements: (Array.isArray(j.skills) ? j.skills : []).map(
      (s) => `Hands-on experience with ${s}`
    ),
    benefits: ['Health Insurance', 'Flexible Work', 'Learning Budget'],
  };
}

function normalizeBackendApplication(a) {
  return {
    id: String(a.id),
    jobId: String(a.jobId),
    jobTitle: a.jobTitle,
    company: a.companyName || a.company,
    applicantName: a.applicantName,
    applicantEmail: a.applicantEmail,
    resumeFileName: a.resumeFileName,
    coverLetter: a.coverLetter,
    expectedSalary: a.expectedSalary,
    matchScore: a.matchScore ?? 75,
    status: a.status,
    appliedAt: a.appliedAt ? String(a.appliedAt).slice(0, 10) : new Date().toISOString().slice(0, 10),
    isSample: false,
  };
}

export function PortalProvider({ children }) {
  const [backendConnected, setBackendConnected] = useState(false);
  const [token, setToken] = useState(() => {
    const saved = localStorage.getItem(STORAGE_KEYS.TOKEN) || '';
    return saved === 'demo-offline-token' ? '' : saved;
  });
  const [currentUser, setCurrentUser] = useState(() => {
    const savedToken = localStorage.getItem(STORAGE_KEYS.TOKEN) || '';
    if (!savedToken || savedToken === 'demo-offline-token') {
      return null;
    }
    return loadJson(STORAGE_KEYS.CURRENT_USER, null);
  });
  const [users, setUsers] = useState(SAMPLE_USERS);
  const [jobs, setJobs] = useState(SAMPLE_JOBS);
  const [jobMetadata, setJobMetadata] = useState({ categories: [], companies: [] });
  const [applications, setApplications] = useState(SAMPLE_APPLICATIONS);
  const [savedJobIds, setSavedJobIds] = useState(() =>
    loadJson(STORAGE_KEYS.SAVED_JOBS, [])
  );

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.SAVED_JOBS, JSON.stringify(savedJobIds));
  }, [savedJobIds]);

  useEffect(() => {
    if (currentUser && token) {
      localStorage.setItem(STORAGE_KEYS.CURRENT_USER, JSON.stringify(currentUser));
      localStorage.setItem(STORAGE_KEYS.TOKEN, token);
    } else {
      localStorage.removeItem(STORAGE_KEYS.CURRENT_USER);
      localStorage.removeItem(STORAGE_KEYS.TOKEN);
    }
  }, [currentUser, token]);

  const refreshJobs = useCallback(async () => {
    if (!IS_API_CONFIGURED) {
      setBackendConnected(false);
      return false;
    }
    try {
      const [data, meta] = await Promise.all([
        apiRequest('/jobs'),
        apiRequest('/jobs/metadata').catch(() => null),
      ]);
      if (Array.isArray(data)) {
        setJobs(data.map(normalizeBackendJob));
        if (meta) setJobMetadata(meta);
        setBackendConnected(true);
        return true;
      }
    } catch {
      setBackendConnected(false);
    }
    return false;
  }, []);

  const searchJobsFromBackend = useCallback(async (paramsObj = {}) => {
    const query = new URLSearchParams();
    Object.entries(paramsObj).forEach(([k, v]) => {
      if (v !== undefined && v !== null && String(v).trim() !== '' && v !== 'ALL') {
        if (Array.isArray(v)) {
          v.forEach((item) => query.append(k, item));
        } else {
          query.set(k, String(v));
        }
      }
    });
    const data = await apiRequest(`/jobs/search?${query.toString()}`);
    return Array.isArray(data) ? data.map(normalizeBackendJob) : [];
  }, []);

  const refreshAuthenticatedData = useCallback(
    async (activeToken, activeUser) => {
      if (!activeToken || !activeUser) return;
      try {
        if (activeUser.role === 'JOB_SEEKER') {
          try {
            const prof = await apiRequest('/profiles/job-seeker', { token: activeToken });
            if (prof) {
              setCurrentUser((prev) =>
                prev
                  ? {
                      ...prev,
                      title: prof.headline || prev.title,
                      location: prof.location || prev.location,
                      experienceYears: prof.experienceYears ?? prev.experienceYears,
                      resumeSummary: prof.resumeSummary || prev.resumeSummary,
                      portfolioUrl: prof.portfolioUrl || prev.portfolioUrl,
                      skills: Array.isArray(prof.skills) ? prof.skills : prev.skills,
                    }
                  : prev
              );
            }
          } catch {
            // Optional if profile doesn't exist yet
          }
        }

        if (activeUser.role === 'RECRUITER') {
          try {
            const [myJobs, publicJobs, recProf] = await Promise.all([
              apiRequest('/jobs/my', { token: activeToken }),
              apiRequest('/jobs'),
              apiRequest('/profiles/recruiter', { token: activeToken }).catch(() => null),
            ]);
            const map = new Map();
            (publicJobs || []).forEach((j) => map.set(String(j.id), normalizeBackendJob(j)));
            (myJobs || []).forEach((j) => map.set(String(j.id), normalizeBackendJob(j)));
            setJobs(Array.from(map.values()));
            if (recProf) {
              setCurrentUser((prev) =>
                prev
                  ? {
                      ...prev,
                      company: recProf.companyName || prev.company,
                      companyWebsite: recProf.companyWebsite || '',
                      designation: recProf.designation || 'Technical Recruiter',
                      location: recProf.location || prev.location,
                      aboutCompany: recProf.aboutCompany || '',
                    }
                  : prev
              );
            }
          } catch {
            // ignore
          }
        }

        const apps = await apiRequest('/applications', { token: activeToken });
        if (Array.isArray(apps)) {
          setApplications(apps.map(normalizeBackendApplication));
        }

        if (activeUser.role === 'ADMIN') {
          const [adminUsers, adminJobs] = await Promise.all([
            apiRequest('/admin/users', { token: activeToken }),
            apiRequest('/admin/jobs', { token: activeToken }),
          ]);
          if (Array.isArray(adminUsers)) {
            setUsers(
              adminUsers.map((u) => ({
                id: String(u.id),
                name: u.fullName,
                email: u.email,
                role: u.role,
                status: u.active ? 'ACTIVE' : 'SUSPENDED',
                title: u.role,
                isSample: false,
              }))
            );
          }
          if (Array.isArray(adminJobs)) {
            setJobs(adminJobs.map(normalizeBackendJob));
          }
        }
      } catch (err) {
        if (err?.status === 401) {
          setToken('');
          setCurrentUser(null);
          setApplications([]);
        }
      }
    },
    []
  );

  useEffect(() => {
    refreshJobs().then((ok) => {
      if (ok && token && currentUser) {
        refreshAuthenticatedData(token, currentUser);
      }
    });
  }, [refreshJobs, refreshAuthenticatedData, token]);

  const login = async (email, password) => {
    try {
      const res = await apiRequest('/auth/login', {
        method: 'POST',
        body: { email: email.trim().toLowerCase(), password },
      });
      const userObj = {
        id: String(res.userId),
        name: res.fullName,
        email: res.email,
        role: res.role,
        skills: [],
        isSample: false,
      };
      setToken(res.token);
      setCurrentUser(userObj);
      setBackendConnected(true);
      await refreshJobs();
      await refreshAuthenticatedData(res.token, userObj);
      return { ok: true, user: userObj };
    } catch (err) {
      if (err instanceof TypeError) {
        setBackendConnected(false);
        return {
          ok: false,
          networkError: true,
          error: IS_API_CONFIGURED
            ? `Authentication server unreachable (${API_BASE_URL}). Verify the Spring Boot backend is running and connected to PostgreSQL.`
            : 'Production backend URL is not configured yet (VITE_API_BASE_URL is unset). Deploy the Spring Boot backend and set VITE_API_BASE_URL to enable live login.',
        };
      }
      return {
        ok: false,
        error: err.message || 'Invalid email or password.',
        validationErrors: err.validationErrors || null,
      };
    }
  };

  const loginAsSampleRole = async (role) => {
    const emailMap = {
      JOB_SEEKER: 'seeker@novahire.demo',
      RECRUITER: 'recruiter@novahire.demo',
      ADMIN: 'admin@novahire.demo',
    };
    const email = emailMap[role];
    if (!email) return { ok: false, error: 'Unknown sample role.' };
    return login(email, 'SampleDev#2026');
  };

  const register = async (payload) => {
    try {
      const skillsList =
        payload.role === 'JOB_SEEKER'
          ? (payload.skills || '')
              .split(',')
              .map((s) => s.trim())
              .filter(Boolean)
          : [];

      const res = await apiRequest('/auth/register', {
        method: 'POST',
        body: {
          fullName: payload.name.trim(),
          email: payload.email.trim().toLowerCase(),
          password: payload.password,
          role: payload.role,
          companyName: payload.role === 'RECRUITER' ? payload.company.trim() : null,
          headline: payload.targetTitle?.trim() || 'Java Full Stack Developer',
          location: payload.location?.trim() || 'Remote',
          skills: skillsList,
        },
      });

      setBackendConnected(true);
      return { ok: true, email: res.email, role: res.role };
    } catch (err) {
      if (err instanceof TypeError) {
        setBackendConnected(false);
        return {
          ok: false,
          networkError: true,
          error: IS_API_CONFIGURED
            ? `Authentication server unreachable (${API_BASE_URL}). Verify the Spring Boot backend is running and connected to PostgreSQL.`
            : 'Production backend URL is not configured yet (VITE_API_BASE_URL is unset). Deploy the Spring Boot backend and set VITE_API_BASE_URL to register users.',
        };
      }
      return {
        ok: false,
        error: err.message || 'Registration failed.',
        validationErrors: err.validationErrors || null,
      };
    }
  };

  const logout = () => {
    setToken('');
    setCurrentUser(null);
    setApplications([]);
    refreshJobs();
  };

  const updateCandidateProfile = async (profilePayload) => {
    if (!token) {
      throw new Error('Please sign in as a Job Seeker to update your profile.');
    }
    const updated = await apiRequest('/profiles/job-seeker', {
      method: 'PUT',
      token,
      body: profilePayload,
    });
    setCurrentUser((prev) =>
      prev
        ? {
            ...prev,
            title: updated.headline || prev.title,
            location: updated.location || prev.location,
            experienceYears: updated.experienceYears ?? prev.experienceYears,
            resumeSummary: updated.resumeSummary || prev.resumeSummary,
            portfolioUrl: updated.portfolioUrl || prev.portfolioUrl,
            skills: Array.isArray(updated.skills) ? updated.skills : prev.skills,
          }
        : prev
    );
    return updated;
  };

  const updateRecruiterProfile = async (profilePayload) => {
    if (!token) {
      throw new Error('Please sign in as a Recruiter to update your profile.');
    }
    const updated = await apiRequest('/profiles/recruiter', {
      method: 'PUT',
      token,
      body: profilePayload,
    });
    setCurrentUser((prev) =>
      prev
        ? {
            ...prev,
            company: updated.companyName || prev.company,
            companyWebsite: updated.companyWebsite || '',
            designation: updated.designation || '',
            location: updated.location || prev.location,
            aboutCompany: updated.aboutCompany || '',
          }
        : prev
    );
    return updated;
  };

  const toggleSaveJob = (jobId) => {
    const key = String(jobId);
    setSavedJobIds((prev) =>
      prev.includes(key) ? prev.filter((id) => id !== key) : [...prev, key]
    );
  };

  const submitApplication = async (applicationPayload) => {
    if (!token) {
      throw new Error('Please sign in as a Job Seeker before submitting an application.');
    }
    const created = await apiRequest('/applications/apply', {
      method: 'POST',
      token,
      body: {
        jobId: Number(applicationPayload.jobId),
        resumeId: applicationPayload.resumeId ? Number(applicationPayload.resumeId) : null,
        resumeFileName: applicationPayload.resumeFileName,
        coverLetter: applicationPayload.coverLetter,
        expectedSalary: applicationPayload.expectedSalary,
      },
    });
    const normalized = normalizeBackendApplication(created);
    setApplications((prev) => [normalized, ...prev]);
    return normalized;
  };

  const createJob = async (jobPayload) => {
    if (!token) {
      throw new Error('Please sign in as a Recruiter before posting a job.');
    }
    const created = await apiRequest('/jobs', {
      method: 'POST',
      token,
      body: {
        title: jobPayload.title,
        companyName: jobPayload.company,
        category: jobPayload.category || 'Software Engineer',
        location: jobPayload.location,
        workMode: jobPayload.workMode,
        jobType: jobPayload.jobType,
        experienceLevel: jobPayload.experienceLevel,
        salaryMin: jobPayload.salaryMin,
        salaryMax: jobPayload.salaryMax,
        salaryDisplay: jobPayload.salaryDisplay,
        skills: jobPayload.skills,
        summary: jobPayload.summary,
        description: jobPayload.description || jobPayload.summary,
      },
    });
    const normalized = normalizeBackendJob(created);
    setJobs((prev) => [normalized, ...prev]);
    return normalized;
  };

  const toggleJobStatus = async (jobId) => {
    if (!token) return;
    const updated = await apiRequest(`/jobs/${jobId}/toggle-status`, {
      method: 'PATCH',
      token,
    });
    const normalized = normalizeBackendJob(updated);
    setJobs((prev) => prev.map((j) => (j.id === String(jobId) ? normalized : j)));
  };

  const deleteJob = async (jobId) => {
    if (!token) return;
    await apiRequest(`/jobs/${jobId}`, {
      method: 'DELETE',
      token,
    });
    setJobs((prev) => prev.filter((j) => j.id !== String(jobId)));
  };

  const updateApplicationStatus = async (applicationId, nextStatus) => {
    if (!token) return;
    const updated = await apiRequest(`/applications/${applicationId}/status`, {
      method: 'PATCH',
      token,
      body: { status: nextStatus },
    });
    const normalized = normalizeBackendApplication(updated);
    setApplications((prev) =>
      prev.map((a) => (a.id === String(applicationId) ? normalized : a))
    );
  };

  const toggleUserStatus = async (userId) => {
    if (!token) {
      throw new Error('Please sign in as Admin to manage users.');
    }
    const updated = await apiRequest(`/admin/users/${userId}/toggle-status`, {
      method: 'PATCH',
      token,
    });
    setUsers((prev) =>
      prev.map((u) =>
        u.id === String(userId)
          ? { ...u, status: updated.active ? 'ACTIVE' : 'SUSPENDED' }
          : u
      )
    );
  };

  const updateJobApproval = async (jobId, approvalStatus) => {
    if (!token) {
      throw new Error('Please sign in as Admin to moderate jobs.');
    }
    const updated = await apiRequest(`/admin/jobs/${jobId}/approval`, {
      method: 'PATCH',
      token,
      body: { approvalStatus },
    });
    const normalized = normalizeBackendJob(updated);
    setJobs((prev) => prev.map((j) => (j.id === String(jobId) ? normalized : j)));
  };

  const resetSampleData = () => {
    logout();
    refreshJobs();
  };

  return (
    <PortalContext.Provider
      value={{
        backendConnected,
        isApiConfigured: IS_API_CONFIGURED,
        apiBaseUrl: API_BASE_URL,
        token,
        currentUser,
        users,
        jobs,
        jobMetadata,
        applications,
        savedJobIds,
        login,
        loginAsSampleRole,
        register,
        logout,
        updateCandidateProfile,
        updateRecruiterProfile,
        refreshJobs,
        searchJobsFromBackend,
        toggleSaveJob,
        submitApplication,
        createJob,
        toggleJobStatus,
        deleteJob,
        updateApplicationStatus,
        toggleUserStatus,
        updateJobApproval,
        resetSampleData,
      }}
    >
      {children}
    </PortalContext.Provider>
  );
}

export function usePortal() {
  const ctx = useContext(PortalContext);
  if (!ctx) throw new Error('usePortal must be used inside PortalProvider');
  return ctx;
}
