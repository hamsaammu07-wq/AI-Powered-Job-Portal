const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function validateEmail(email) {
  const trimmed = String(email || '').trim();
  if (!trimmed) {
    return 'Email address is required.';
  }
  if (!EMAIL_REGEX.test(trimmed)) {
    return 'Please enter a valid email address (e.g. name@example.com).';
  }
  return '';
}

export function validateLoginForm({ email, password }) {
  const errors = {};
  const emailError = validateEmail(email);
  if (emailError) {
    errors.email = emailError;
  }
  if (!password) {
    errors.password = 'Password is required.';
  }
  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
}

export function validateRegisterForm(form) {
  const errors = {};
  const name = String(form.name || '').trim();
  if (!name) {
    errors.name = 'Full name is required.';
  } else if (name.length < 2 || name.length > 120) {
    errors.name = 'Full name must be between 2 and 120 characters.';
  }

  const emailError = validateEmail(form.email);
  if (emailError) {
    errors.email = emailError;
  }

  if (form.role === 'RECRUITER' && !String(form.company || '').trim()) {
    errors.company = 'Company name is required for Recruiter accounts.';
  }

  const password = String(form.password || '');
  if (!password) {
    errors.password = 'Password is required.';
  } else if (password.length < 6) {
    errors.password = 'Password must be at least 6 characters.';
  } else if (password.length > 100) {
    errors.password = 'Password must not exceed 100 characters.';
  }

  const confirmPassword = String(form.confirmPassword || '');
  if (!confirmPassword) {
    errors.confirmPassword = 'Please confirm your password.';
  } else if (password !== confirmPassword) {
    errors.confirmPassword = 'Passwords do not match.';
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
}

export function getPasswordStrength(password) {
  const value = String(password || '');
  const checks = {
    minLength: value.length >= 6,
    hasUpperOrLower: /[a-z]/.test(value) && /[A-Z]/.test(value),
    hasNumber: /\d/.test(value),
    hasSpecial: /[^A-Za-z0-9]/.test(value),
  };
  const score = Object.values(checks).filter(Boolean).length;
  let label = 'Too short';
  if (checks.minLength) {
    if (score >= 4) label = 'Strong';
    else if (score >= 2) label = 'Good';
    else label = 'Fair';
  }
  return { score, label, checks };
}
