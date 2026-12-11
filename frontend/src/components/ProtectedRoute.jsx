import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { usePortal } from '../context/AuthContext';

export function getHomePathForRole(role) {
  if (role === 'RECRUITER') return '/recruiter-dashboard';
  if (role === 'ADMIN') return '/admin-dashboard';
  return '/candidate-dashboard';
}

export default function ProtectedRoute({ allowedRoles, children }) {
  const { currentUser, token } = usePortal();
  const location = useLocation();

  if (!currentUser || !token) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  }

  if (allowedRoles && !allowedRoles.includes(currentUser.role)) {
    return <Navigate to={getHomePathForRole(currentUser.role)} replace />;
  }

  return children;
}
