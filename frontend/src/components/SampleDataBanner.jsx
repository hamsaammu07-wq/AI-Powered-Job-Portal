import React from 'react';
import { CheckCircle2, Database } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import './SampleDataBanner.css';

export default function SampleDataBanner({ message }) {
  const { backendConnected } = usePortal();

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
          Connected to Java 21 Spring Boot backend at <code>http://localhost:8080/api</code>.
        </span>
      </div>
    );
  }

  return (
    <div className="sample-banner" role="note">
      <span className="sample-banner-badge">
        <Database size={14} /> SAMPLE DATA
      </span>
      <span className="sample-banner-text">
        {message ||
          'Backend API at http://localhost:8080 is offline. Displaying local sample preview data.'}
      </span>
    </div>
  );
}
