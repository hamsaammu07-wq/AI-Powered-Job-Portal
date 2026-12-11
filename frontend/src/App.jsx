import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { PortalProvider } from './context/AuthContext';
import Navbar from './components/Navbar';
import Footer from './components/Footer';
import ProtectedRoute from './components/ProtectedRoute';
import HomePage from './pages/HomePage';
import RegisterPage from './pages/RegisterPage';
import LoginPage from './pages/LoginPage';
import JobListingPage from './pages/JobListingPage';
import JobDetailsPage from './pages/JobDetailsPage';
import ApplyJobPage from './pages/ApplyJobPage';
import CandidateDashboardPage from './pages/CandidateDashboardPage';
import CandidateApplicationsPage from './pages/CandidateApplicationsPage';
import CandidateRecommendationsPage from './pages/CandidateRecommendationsPage';
import CandidateProfilePage from './pages/CandidateProfilePage';
import RecruiterDashboardPage from './pages/RecruiterDashboardPage';
import RecruiterPostJobPage from './pages/RecruiterPostJobPage';
import RecruiterManageJobsPage from './pages/RecruiterManageJobsPage';
import RecruiterApplicationsPage from './pages/RecruiterApplicationsPage';
import RecruiterProfilePage from './pages/RecruiterProfilePage';
import ResumeAnalyzerPage from './pages/ResumeAnalyzerPage';
import AdminDashboardPage from './pages/AdminDashboardPage';

export default function App() {
  return (
    <PortalProvider>
      <BrowserRouter>
        <div className="app-shell">
          <Navbar />
          <main className="main-content">
            <Routes>
              {/* Public Routes */}
              <Route path="/" element={<HomePage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/jobs" element={<JobListingPage />} />
              <Route path="/jobs/:id" element={<JobDetailsPage />} />

              {/* Job Seeker Protected Routes */}
              <Route
                path="/candidate-dashboard"
                element={
                  <ProtectedRoute allowedRoles={['JOB_SEEKER']}>
                    <CandidateDashboardPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/candidate/applications"
                element={
                  <ProtectedRoute allowedRoles={['JOB_SEEKER']}>
                    <CandidateApplicationsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/candidate/recommendations"
                element={
                  <ProtectedRoute allowedRoles={['JOB_SEEKER']}>
                    <CandidateRecommendationsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/candidate/profile"
                element={
                  <ProtectedRoute allowedRoles={['JOB_SEEKER']}>
                    <CandidateProfilePage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/jobs/:id/apply"
                element={
                  <ProtectedRoute allowedRoles={['JOB_SEEKER']}>
                    <ApplyJobPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/resume-analyzer"
                element={
                  <ProtectedRoute allowedRoles={['JOB_SEEKER', 'ADMIN']}>
                    <ResumeAnalyzerPage />
                  </ProtectedRoute>
                }
              />

              {/* Recruiter Protected Routes */}
              <Route
                path="/recruiter-dashboard"
                element={
                  <ProtectedRoute allowedRoles={['RECRUITER']}>
                    <RecruiterDashboardPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/recruiter/post-job"
                element={
                  <ProtectedRoute allowedRoles={['RECRUITER']}>
                    <RecruiterPostJobPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/recruiter/manage-jobs"
                element={
                  <ProtectedRoute allowedRoles={['RECRUITER']}>
                    <RecruiterManageJobsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/recruiter/applications"
                element={
                  <ProtectedRoute allowedRoles={['RECRUITER']}>
                    <RecruiterApplicationsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/recruiter/profile"
                element={
                  <ProtectedRoute allowedRoles={['RECRUITER']}>
                    <RecruiterProfilePage />
                  </ProtectedRoute>
                }
              />

              {/* Admin Protected Route */}
              <Route
                path="/admin-dashboard"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN']}>
                    <AdminDashboardPage />
                  </ProtectedRoute>
                }
              />

              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </main>
          <Footer />
        </div>
      </BrowserRouter>
    </PortalProvider>
  );
}
