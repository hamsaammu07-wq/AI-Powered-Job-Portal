import React, { useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { ArrowLeft, Bookmark, Building2, Layers, Sparkles } from 'lucide-react';
import { usePortal } from '../context/AuthContext';
import { getHomePathForRole } from '../components/ProtectedRoute';
import { JOB_CATEGORIES, TOP_COMPANIES } from '../data/sampleData';
import { calculateSkillMatch } from '../utils/resumeAnalyzer';
import JobCard from '../components/JobCard';
import SearchFilterBar from '../components/SearchFilterBar';
import SampleDataBanner from '../components/SampleDataBanner';
import './JobListingPage.css';

const INITIAL_FILTERS = {
  keyword: '',
  location: '',
  category: 'ALL',
  company: 'ALL',
  experienceLevel: 'ALL',
  minSalary: '',
  workMode: 'ALL',
  jobType: 'ALL',
};

export default function JobListingPage() {
  const {
    jobs,
    jobMetadata,
    currentUser,
    savedJobIds,
    backendConnected,
    searchJobsFromBackend,
  } = usePortal();
  const [searchParams] = useSearchParams();

  const [filters, setFilters] = useState({
    ...INITIAL_FILTERS,
    keyword: searchParams.get('q') || '',
    location: searchParams.get('loc') || '',
    category: searchParams.get('category') || 'ALL',
    company: searchParams.get('company') || 'ALL',
  });

  useEffect(() => {
    setFilters((prev) => ({
      ...prev,
      keyword: searchParams.get('q') || '',
      location: searchParams.get('loc') || '',
      category: searchParams.get('category') || 'ALL',
      company: searchParams.get('company') || 'ALL',
    }));
  }, [searchParams]);
  const [sortBy, setSortBy] = useState('latest');
  const [savedOnly, setSavedOnly] = useState(false);
  const [backendFilteredJobs, setBackendFilteredJobs] = useState(null);
  const [searching, setSearching] = useState(false);

  const userSkills =
    currentUser?.skills?.length > 0
      ? currentUser.skills
      : ['Java', 'Spring Boot', 'React', 'SQL'];

  useEffect(() => {
    if (!backendConnected) {
      setBackendFilteredJobs(null);
      return;
    }

    let cancelled = false;
    const timer = setTimeout(async () => {
      setSearching(true);
      try {
        const res = await searchJobsFromBackend({
          keyword: filters.keyword,
          location: filters.location,
          category: filters.category,
          company: filters.company,
          experienceLevel: filters.experienceLevel,
          minSalary: filters.minSalary ? Number(filters.minSalary) : undefined,
          workMode: filters.workMode,
          jobType: filters.jobType,
          sort: sortBy,
          skills: sortBy === 'relevant' ? userSkills : undefined,
        });
        if (!cancelled) setBackendFilteredJobs(res);
      } catch {
        if (!cancelled) setBackendFilteredJobs(null);
      } finally {
        if (!cancelled) setSearching(false);
      }
    }, 150);

    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [backendConnected, filters, sortBy, searchJobsFromBackend]);

  const handleFilterChange = (field, value) => {
    setFilters((prev) => ({ ...prev, [field]: value }));
  };

  const handleReset = () => {
    setFilters(INITIAL_FILTERS);
    setSavedOnly(false);
    setSortBy('latest');
  };

  const displayedJobs = useMemo(() => {
    const source = backendFilteredJobs !== null ? backendFilteredJobs : jobs;
    return source
      .filter((job) => job.status === 'ACTIVE' && job.approvalStatus !== 'FLAGGED')
      .filter((job) => (!savedOnly ? true : savedJobIds.includes(job.id)))
      .filter((job) => {
        if (backendFilteredJobs !== null) return true;
        if (filters.category !== 'ALL' && job.category !== filters.category) return false;
        if (filters.company !== 'ALL' && job.company !== filters.company) return false;
        if (
          filters.experienceLevel !== 'ALL' &&
          job.experienceLevel !== filters.experienceLevel
        ) {
          return false;
        }
        if (filters.workMode !== 'ALL' && job.workMode !== filters.workMode) return false;
        if (filters.jobType !== 'ALL' && job.jobType !== filters.jobType) return false;
        if (
          filters.minSalary &&
          (job.salaryMax || 0) < Number(filters.minSalary)
        ) {
          return false;
        }
        if (
          filters.location.trim() &&
          !job.location.toLowerCase().includes(filters.location.toLowerCase())
        ) {
          return false;
        }
        if (filters.keyword.trim()) {
          const kw = filters.keyword.toLowerCase();
          const hay = [job.title, job.company, job.category, ...(job.skills || [])]
            .join(' ')
            .toLowerCase();
          if (!hay.includes(kw)) return false;
        }
        return true;
      })
      .sort((a, b) => {
        if (backendFilteredJobs !== null) return 0; // Already sorted by backend
        if (sortBy === 'salary_desc') return (b.salaryMax || 0) - (a.salaryMax || 0);
        if (sortBy === 'relevant') {
          return (
            calculateSkillMatch(userSkills, b.skills) -
            calculateSkillMatch(userSkills, a.skills)
          );
        }
        return (b.postedAt || '').localeCompare(a.postedAt || '');
      });
  }, [backendFilteredJobs, jobs, filters, savedOnly, savedJobIds, sortBy, userSkills]);

  const categoriesList =
    jobMetadata?.categories?.length > 0
      ? jobMetadata.categories
      : JOB_CATEGORIES.map((name) => ({
          name,
          count: jobs.filter((j) => j.category === name).length,
        }));

  const companiesList =
    jobMetadata?.companies?.length > 0
      ? jobMetadata.companies
      : TOP_COMPANIES.map((c) => ({
          ...c,
          count: jobs.filter((j) => j.company === c.name).length,
          demoData: true,
        }));

  return (
    <div>
      <section className="page-header">
        <div className="container">
          <Link
            to={currentUser ? getHomePathForRole(currentUser.role) : '/'}
            className="back-link"
          >
            <ArrowLeft size={16} />{' '}
            {currentUser ? 'Back to Dashboard' : 'Back to Home'}
          </Link>
          <h1>Browse & Search Jobs</h1>
          <p>
            Explore 20+ tech and business categories across top enterprise companies with live
            PostgreSQL/JPA filtering and skill-based matching.
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <SampleDataBanner />

          {/* BROWSE BY CATEGORY */}
          <div className="browse-section">
            <div className="browse-header">
              <h2>
                <Layers size={19} /> Browse by Category (20 Roles)
              </h2>
              {filters.category !== 'ALL' && (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => handleFilterChange('category', 'ALL')}
                >
                  Clear Category
                </button>
              )}
            </div>
            <div className="category-chips-grid">
              {categoriesList.map((cat) => (
                <button
                  key={cat.name}
                  type="button"
                  className={`category-pill-btn ${filters.category === cat.name ? 'active' : ''}`}
                  onClick={() =>
                    handleFilterChange(
                      'category',
                      filters.category === cat.name ? 'ALL' : cat.name
                    )
                  }
                >
                  <span>{cat.name}</span>
                  <span className="pill-count">{cat.count}</span>
                </button>
              ))}
            </div>
          </div>

          {/* TOP COMPANIES */}
          <div className="browse-section">
            <div className="browse-header">
              <h2>
                <Building2 size={19} /> Top Companies{' '}
                <span className="demo-inline-badge">DEMO DATA</span>
              </h2>
              {filters.company !== 'ALL' && (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => handleFilterChange('company', 'ALL')}
                >
                  Clear Company
                </button>
              )}
            </div>
            <div className="companies-strip">
              {companiesList.map((comp) => (
                <button
                  key={comp.name}
                  type="button"
                  className={`company-chip-card ${filters.company === comp.name ? 'active' : ''}`}
                  onClick={() =>
                    handleFilterChange(
                      'company',
                      filters.company === comp.name ? 'ALL' : comp.name
                    )
                  }
                >
                  <span className="company-mini-badge">{comp.shortCode}</span>
                  <div>
                    <strong>{comp.name}</strong>
                    <small>{comp.count} demo job{comp.count === 1 ? '' : 's'}</small>
                  </div>
                </button>
              ))}
            </div>
          </div>

          {/* JOB SEARCH FILTERS */}
          <SearchFilterBar
            filters={filters}
            onChange={handleFilterChange}
            onReset={handleReset}
          />

          {/* BROWSE ALL JOBS HEADER + SORT */}
          <div className="listing-toolbar">
            <div className="listing-count">
              {searching ? (
                'Searching backend...'
              ) : (
                <>
                  Showing <strong>{displayedJobs.length}</strong> open position
                  {displayedJobs.length === 1 ? '' : 's'}
                </>
              )}
            </div>

            <div className="listing-controls">
              <button
                type="button"
                className={`btn btn-sm ${savedOnly ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setSavedOnly((prev) => !prev)}
              >
                <Bookmark size={14} /> Saved Only ({savedJobIds.length})
              </button>

              <div className="sort-wrap">
                <Sparkles size={15} />
                <select
                  value={sortBy}
                  onChange={(e) => setSortBy(e.target.value)}
                  className="form-select sort-select"
                  aria-label="Sort jobs"
                >
                  <option value="latest">Sort: Latest Jobs</option>
                  <option value="salary_desc">Sort: Highest Salary</option>
                  <option value="relevant">Sort: Most Relevant</option>
                </select>
              </div>
            </div>
          </div>

          {displayedJobs.length === 0 ? (
            <div className="empty-state card">
              <h3>No matching jobs found</h3>
              <p>Try clearing one of your filters or choosing another category/company.</p>
              <button type="button" className="btn btn-primary btn-sm" onClick={handleReset}>
                Reset All Filters
              </button>
            </div>
          ) : (
            <div className="grid-3">
              {displayedJobs.map((job) => (
                <JobCard key={job.id} job={job} />
              ))}
            </div>
          )}
        </div>
      </section>
    </div>
  );
}
