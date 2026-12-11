// Client-side Resume Analyzer & Job Match Engine
// Performs real deterministic keyword, skill-overlap, and ATS structure checks
// in the browser until the Phase 4 AI Microservice (Spring AI / LLM) is wired in.

const SKILL_ALIASES = {
  'Java 21': ['java 21', 'java 17', 'java'],
  'Spring Boot': ['spring boot', 'springboot'],
  'Spring Security': ['spring security', 'jwt', 'oauth'],
  'Spring Data JPA': ['spring data jpa', 'jpa', 'hibernate'],
  'Spring Cloud': ['spring cloud', 'eureka', 'api gateway'],
  'Apache Kafka': ['kafka', 'apache kafka'],
  'React.js': ['react.js', 'reactjs', 'react'],
  JavaScript: ['javascript', 'es6', 'js'],
  HTML5: ['html5', 'html'],
  CSS3: ['css3', 'css'],
  PostgreSQL: ['postgresql', 'postgres', 'sql'],
  Docker: ['docker', 'container'],
  'REST APIs': ['rest api', 'rest apis', 'restful'],
  'Responsive Design': ['responsive', 'mobile-first', 'media queries'],
  'AI Integration': ['ai', 'llm', 'openai', 'gemini', 'spring ai'],
  Microservices: ['microservice', 'microservices'],
  Python: ['python'],
  Git: ['git', 'github'],
  'CI/CD': ['ci/cd', 'github actions', 'jenkins'],
};

export function calculateSkillMatch(userSkills = [], requiredSkills = []) {
  if (!requiredSkills.length) return 75;
  const normalizedUser = userSkills.map((s) => s.toLowerCase().trim());

  let matches = 0;
  requiredSkills.forEach((req) => {
    const reqLower = req.toLowerCase();
    const aliases = SKILL_ALIASES[req] || [reqLower];
    const found = normalizedUser.some(
      (u) => u === reqLower || aliases.some((a) => u.includes(a) || a.includes(u))
    );
    if (found) matches += 1;
  });

  return Math.min(98, Math.max(25, Math.round((matches / requiredSkills.length) * 100)));
}

export function analyzeResumeText(resumeText, targetSkills = []) {
  const text = (resumeText || '').trim();
  const lower = text.toLowerCase();

  // Detect all known skills present in resume text
  const detectedSkills = Object.keys(SKILL_ALIASES).filter((skill) =>
    SKILL_ALIASES[skill].some((alias) => {
      const escaped = alias.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
      return new RegExp(`(^|[^a-z0-9])${escaped}([^a-z0-9]|$)`, 'i').test(lower);
    })
  );

  const matchedTargetSkills = targetSkills.filter((skill) => {
    const aliases = SKILL_ALIASES[skill] || [skill.toLowerCase()];
    return aliases.some((alias) => lower.includes(alias));
  });

  const missingTargetSkills = targetSkills.filter(
    (skill) => !matchedTargetSkills.includes(skill)
  );

  // Structural ATS checks
  const checks = [
    {
      label: 'Contact & Portfolio Info',
      passed: /@/.test(text) || /github|linkedin/i.test(text),
      tip: 'Include a professional email and GitHub/LinkedIn link.',
    },
    {
      label: 'Professional Summary Section',
      passed: /summary|objective|profile/i.test(text),
      tip: 'Add a 2–3 line Summary highlighting your core tech stack.',
    },
    {
      label: 'Measurable Impact / Metrics',
      passed: /\d+%|\d+\+|improved|reduced|built|designed/i.test(text),
      tip: 'Quantify achievements (e.g., "reduced API latency by 25%").',
    },
    {
      label: 'Projects or Experience Details',
      passed: /experience|project/i.test(text) && text.length > 220,
      tip: 'Describe at least 2 real projects or work experiences.',
    },
    {
      label: 'Education Section',
      passed: /education|b\.tech|bachelor|master|degree|university/i.test(text),
      tip: 'Include your degree, university, and graduation year.',
    },
  ];

  const skillRatio = targetSkills.length
    ? matchedTargetSkills.length / targetSkills.length
    : Math.min(1, detectedSkills.length / 6);
  const structureRatio = checks.filter((c) => c.passed).length / checks.length;

  const overallScore = text
    ? Math.min(99, Math.max(18, Math.round(skillRatio * 68 + structureRatio * 32)))
    : 0;

  const suggestions = [];
  if (missingTargetSkills.length > 0) {
    suggestions.push(
      `Add projects or hands-on bullet points demonstrating: ${missingTargetSkills.slice(0, 4).join(', ')}.`
    );
  }
  checks
    .filter((c) => !c.passed)
    .forEach((c) => suggestions.push(c.tip));

  if (text.split(/\s+/).length < 90) {
    suggestions.push(
      'Your resume text looks brief. Expand project bullets with architecture choices and outcomes.'
    );
  }
  if (suggestions.length === 0) {
    suggestions.push(
      'Strong alignment! Tailor your top summary line to mirror the exact job title before submitting.'
    );
  }

  return {
    overallScore,
    wordCount: text ? text.split(/\s+/).length : 0,
    detectedSkills,
    matchedTargetSkills,
    missingTargetSkills,
    checks,
    suggestions,
  };
}
