import React from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  CheckCircle2,
  Cpu,
  LogIn,
  Search,
  Sparkles,
  UserPlus,
} from 'lucide-react';
import MatchScoreGauge from '../components/MatchScoreGauge';
import './HomePage.css';

export default function HomePage() {
  return (
    <div className="home-page">
      <section className="hero-section landing-only-hero">
        <div className="hero-glow-orb hero-orb-1" />
        <div className="hero-glow-orb hero-orb-2" />

        <div className="container hero-grid">
          <div className="hero-copy animate-fade-up">
            <span className="hero-badge">
              <Sparkles size={15} /> AI-Powered Career & Hiring Platform
            </span>
            <h1>
              Smart Hiring & Career Growth with{' '}
              <span className="hero-highlight">NovaHire AI</span>
            </h1>
            <p className="hero-subtitle">
              Discover Java, Spring Boot, React, and Cloud engineering opportunities, analyze your
              PDF resume with AI, and manage applications in a dedicated role-based workspace.
            </p>

            <div className="landing-cta-group">
              <Link to="/jobs" className="btn btn-glow">
                <Search size={17} /> Search Jobs <ArrowRight size={16} />
              </Link>
              <Link to="/login" className="btn btn-outline-light">
                <LogIn size={17} /> Login
              </Link>
              <Link to="/register" className="btn btn-outline-light">
                <UserPlus size={17} /> Register
              </Link>
            </div>
          </div>

          <div className="hero-ai-card card-navy animate-fade-up">
            <div className="hero-ai-header">
              <div>
                <span className="chip chip-navy">AI Career Matching</span>
                <h3>Built for Tech Talent</h3>
              </div>
              <MatchScoreGauge score={92} label="AI Fit" size={112} />
            </div>

            <div className="hero-ai-metrics">
              <div className="ai-metric-row">
                <CheckCircle2 size={16} className="icon-cyan" />
                <span>Dedicated Job Seeker & Recruiter portals with JWT security</span>
              </div>
              <div className="ai-metric-row">
                <Cpu size={16} className="icon-cyan" />
                <span>PDF Resume Analyzer, Skill Gap Insights & Smart Recommendations</span>
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
