import React from 'react';
import './StatusBadge.css';

const STATUS_MAP = {
  APPLIED: { label: 'Applied', tone: 'info' },
  UNDER_REVIEW: { label: 'Under Review', tone: 'warning' },
  SHORTLISTED: { label: 'Shortlisted', tone: 'info' },
  INTERVIEW: { label: 'Interview', tone: 'glow' },
  OFFERED: { label: 'Offered', tone: 'success' },
  REJECTED: { label: 'Rejected', tone: 'danger' },
  ACTIVE: { label: 'Active', tone: 'success' },
  PAUSED: { label: 'Paused', tone: 'warning' },
  SUSPENDED: { label: 'Suspended', tone: 'danger' },
  APPROVED: { label: 'Approved', tone: 'success' },
  PENDING_REVIEW: { label: 'Pending Review', tone: 'warning' },
  FLAGGED: { label: 'Flagged', tone: 'danger' },
};

export default function StatusBadge({ status }) {
  const entry = STATUS_MAP[status] || { label: status, tone: 'info' };
  return <span className={`status-badge status-${entry.tone}`}>{entry.label}</span>;
}
