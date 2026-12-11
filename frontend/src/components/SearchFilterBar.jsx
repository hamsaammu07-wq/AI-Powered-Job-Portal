import React from 'react';
import { MapPin, Search, RotateCcw } from 'lucide-react';
import { JOB_CATEGORIES, TOP_COMPANIES } from '../data/sampleData';
import './SearchFilterBar.css';

export default function SearchFilterBar({ filters, onChange, onReset }) {
  return (
    <div className="search-filter-bar card">
      <div className="filter-row-top">
        <div className="filter-input-group">
          <Search size={18} className="filter-icon" />
          <input
            type="text"
            className="filter-input"
            placeholder="Search job title, company name, or skills (e.g. Python, TCS, SQL)..."
            value={filters.keyword}
            onChange={(e) => onChange('keyword', e.target.value)}
            aria-label="Search keyword"
          />
        </div>

        <div className="filter-input-group">
          <MapPin size={18} className="filter-icon" />
          <input
            type="text"
            className="filter-input"
            placeholder="Location (e.g. Bengaluru, Hyderabad, Remote)"
            value={filters.location}
            onChange={(e) => onChange('location', e.target.value)}
            aria-label="Location"
          />
        </div>

        <button type="button" className="btn btn-secondary btn-sm" onClick={onReset}>
          <RotateCcw size={14} /> Reset Filters
        </button>
      </div>

      <div className="filter-row-facets">
        <select
          className="filter-select"
          value={filters.category}
          onChange={(e) => onChange('category', e.target.value)}
          aria-label="Job Category"
        >
          <option value="ALL">All 20 Categories</option>
          {JOB_CATEGORIES.map((cat) => (
            <option key={cat} value={cat}>
              {cat}
            </option>
          ))}
        </select>

        <select
          className="filter-select"
          value={filters.company}
          onChange={(e) => onChange('company', e.target.value)}
          aria-label="Company"
        >
          <option value="ALL">All Companies</option>
          {TOP_COMPANIES.map((c) => (
            <option key={c.name} value={c.name}>
              {c.name}
            </option>
          ))}
        </select>

        <select
          className="filter-select"
          value={filters.experienceLevel}
          onChange={(e) => onChange('experienceLevel', e.target.value)}
          aria-label="Experience Level"
        >
          <option value="ALL">All Experience</option>
          <option value="Fresher">Fresher (0-1 Years)</option>
          <option value="1-3 Years">1-3 Years</option>
          <option value="2-5 Years">2-5 Years</option>
        </select>

        <select
          className="filter-select"
          value={filters.minSalary}
          onChange={(e) => onChange('minSalary', e.target.value)}
          aria-label="Minimum Salary"
        >
          <option value="">Any Salary</option>
          <option value="500000">₹5L+ / yr</option>
          <option value="800000">₹8L+ / yr</option>
          <option value="1200000">₹12L+ / yr</option>
          <option value="1800000">₹18L+ / yr</option>
        </select>

        <select
          className="filter-select"
          value={filters.workMode}
          onChange={(e) => onChange('workMode', e.target.value)}
          aria-label="Work Mode"
        >
          <option value="ALL">All Work Modes</option>
          <option value="Remote">Remote</option>
          <option value="Hybrid">Hybrid</option>
          <option value="On-site">On-site</option>
        </select>

        <select
          className="filter-select"
          value={filters.jobType}
          onChange={(e) => onChange('jobType', e.target.value)}
          aria-label="Employment Type"
        >
          <option value="ALL">All Types</option>
          <option value="Full-time">Full-time</option>
          <option value="Part-time">Part-time</option>
          <option value="Internship">Internship</option>
          <option value="Contract">Contract</option>
        </select>
      </div>
    </div>
  );
}
