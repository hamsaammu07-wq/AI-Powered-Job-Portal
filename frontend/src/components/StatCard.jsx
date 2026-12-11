import React from 'react';
import './StatCard.css';

export default function StatCard({ icon: Icon, label, value, hint, dark = false }) {
  return (
    <div className={`stat-card ${dark ? 'stat-card-dark' : 'card card-hover'}`}>
      <div className="stat-card-top">
        <span className="stat-label">{label}</span>
        {Icon && (
          <span className="stat-icon-box">
            <Icon size={19} />
          </span>
        )}
      </div>
      <div className="stat-value">{value}</div>
      {hint && <div className="stat-hint">{hint}</div>}
    </div>
  );
}
