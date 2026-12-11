import React from 'react';
import { CheckCircle2, Database } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import './SampleDataBanner.css';

export default function SampleDataBanner({ message }) {
  const { backendConnected, isApiConfigured, apiBaseUrl } = usePortal();

  if (backendConnected) {
    return (
      <div
        className="sample-banner"
        role="note"
        style={{
          background: 'rgba(16, 185, 129, 0.08)',
          borderColor: 'rgba(16, 185, 129, 0.3)',
        }}
      >
        <span
          className="sample-banner-badge"
          style={{ background: '#047857', color: '#ffffff' }}
        >
          <CheckCircle2 size={14} /> LIVE SPRING BOOT API
        </span>
        <span className="sample-banner-text">
          Connected to Java 21 Spring Boot backend at <code>{apiBaseUrl}</code>.
        </span>
      </div>
    );
  }

  const defaultOfflineMessage = isApiConfigured
    ? `Backend API at ${apiBaseUrl} is unreachable. Displaying local sample preview data.`
    : 'Production backend API URL is not configured (VITE_API_BASE_URL unset). Displaying sample preview data.';

  return (
    <div className="sample-banner" role="note">
      <span className="sample-banner-badge">
        <Database size={14} /> SAMPLE DATA
      </span>
      <span className="sample-banner-text">
        {message || defaultOfflineMessage}
      </span>
    </div>
  );
}
