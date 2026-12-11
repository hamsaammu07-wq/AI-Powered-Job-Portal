import React from 'react';
import './MatchScoreGauge.css';

export default function MatchScoreGauge({ score = 0, label = 'AI Match', size = 124 }) {
  const clamped = Math.max(0, Math.min(100, score));
  const stroke = 10;
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference - (clamped / 100) * circumference;

  return (
    <div className="gauge-wrap" style={{ width: size, height: size }}>
      <svg width={size} height={size} className="gauge-svg">
        <defs>
          <linearGradient id="blueGlowGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#38bdf8" />
            <stop offset="100%" stopColor="#2563eb" />
          </linearGradient>
        </defs>
        <circle
          className="gauge-track"
          cx={size / 2}
          cy={size / 2}
          r={radius}
          strokeWidth={stroke}
        />
        <circle
          className="gauge-progress"
          cx={size / 2}
          cy={size / 2}
          r={radius}
          strokeWidth={stroke}
          strokeDasharray={circumference}
          strokeDashoffset={dashOffset}
          stroke="url(#blueGlowGrad)"
        />
      </svg>
      <div className="gauge-center">
        <span className="gauge-value">{clamped}%</span>
        <span className="gauge-label">{label}</span>
      </div>
    </div>
  );
}
