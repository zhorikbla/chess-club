const API_ROOT = import.meta.env.VITE_API_ROOT || '/api';
const SESSION_KEY = 'chess-club-session';

function readSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null');
  } catch {
    return null;
  }
}

export function saveSession(session) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  window.dispatchEvent(new Event('chess-session-updated'));
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY);
  window.dispatchEvent(new Event('chess-session-expired'));
}

export function currentSession() {
  return readSession();
}

async function rawRequest(path, options = {}, token = null) {
  const headers = new Headers(options.headers || {});
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(`${API_ROOT}${path}`, { ...options, headers });
  if (response.status === 204) return null;
  const contentType = response.headers.get('content-type') || '';
  const body = contentType.includes('application/json')
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const error = new Error(body?.message || body || `Ошибка ${response.status}`);
    error.status = response.status;
    error.payload = body;
    throw error;
  }
  return body;
}

let refreshPromise = null;

export async function apiRequest(path, options = {}) {
  const session = readSession();
  try {
    return await rawRequest(path, options, session?.accessToken);
  } catch (error) {
    const isAuthCall = path.startsWith('/auth/login') || path.startsWith('/auth/refresh');
    if (error.status !== 401 || isAuthCall || !session?.refreshToken) throw error;

    if (!refreshPromise) {
      refreshPromise = rawRequest('/auth/refresh', {
        method: 'POST',
        body: JSON.stringify({ refreshToken: session.refreshToken }),
      }).then((tokens) => {
        saveSession({ ...session, ...tokens });
        return tokens;
      }).catch((refreshError) => {
        clearSession();
        throw refreshError;
      }).finally(() => {
        refreshPromise = null;
      });
    }
    const tokens = await refreshPromise;
    let retryOptions = options;
    if (path === '/auth/logout' && options.body) {
      const body = JSON.parse(options.body);
      retryOptions = { ...options, body: JSON.stringify({ ...body, refreshToken: tokens.refreshToken }) };
    }
    return rawRequest(path, retryOptions, tokens.accessToken);
  }
}

export function queryString(values) {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params.set(key, String(value));
    }
  });
  return params.toString();
}

export function jsonRequest(method, value) {
  return { method, body: JSON.stringify(value) };
}

export function formatApiError(error) {
  if (error?.payload?.message) return error.payload.message;
  return error?.message || 'Что-то пошло не так. Попробуйте ещё раз.';
}

export { SESSION_KEY };
