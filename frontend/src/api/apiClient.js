const RAW_API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').trim();

export const IS_DEV_MODE = import.meta.env.DEV;
export const API_BASE_URL = RAW_API_BASE_URL
  ? RAW_API_BASE_URL.replace(/\/+$/, '')
  : IS_DEV_MODE
    ? 'http://localhost:8080/api'
    : '';
export const IS_API_CONFIGURED = Boolean(API_BASE_URL);

export class ApiError extends Error {
  constructor(message, status, validationErrors = null) {
    super(message);
    this.status = status;
    this.validationErrors = validationErrors;
  }
}

export async function apiRequest(
  path,
  { method = 'GET', body, token, isFormData = false } = {}
) {
  if (!IS_API_CONFIGURED) {
    throw new TypeError(
      'Production backend API URL is not configured (VITE_API_BASE_URL is unset).'
    );
  }

  const headers = {};
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  if (!isFormData && body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : isFormData ? body : JSON.stringify(body),
  });

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!response.ok) {
    const valMsg = data?.validationErrors
      ? Object.values(data.validationErrors).join(' | ')
      : '';
    const msg =
      valMsg ||
      data?.message ||
      data?.error ||
      `Request failed with HTTP ${response.status}`;
    throw new ApiError(msg, response.status, data?.validationErrors || null);
  }

  return data;
}
