let csrfToken = null;
let csrfHeaderName = 'X-CSRF-TOKEN';
let unauthorizedHandler = () => {};
let forbiddenHandler = () => {};

function isUnsafeMethod(method) {
  return !['GET', 'HEAD', 'OPTIONS'].includes((method || 'GET').toUpperCase());
}

function responseError(response, message) {
  const error = new Error(message || `api request failed: ${response.status}`);
  error.status = response.status;
  return error;
}

export function setCsrfToken(token, headerName = 'X-CSRF-TOKEN') {
  csrfToken = token || null;
  csrfHeaderName = headerName || 'X-CSRF-TOKEN';
}

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = typeof handler === 'function' ? handler : () => {};
}

export function setForbiddenHandler(handler) {
  forbiddenHandler = typeof handler === 'function' ? handler : () => {};
}

export async function fetchCsrfToken(fetcher = globalThis.fetch) {
  const response = await apiFetch('/api/auth/csrf', {
    headers: { Accept: 'application/json' }
  }, fetcher);
  const payload = await response.json();

  if (!response.ok) {
    throw responseError(response, payload?.message);
  }

  const data = payload?.success ? payload.data : payload;
  const token = typeof data?.token === 'string' ? data.token.trim() : '';
  const headerName = typeof data?.headerName === 'string' ? data.headerName.trim() : '';
  if (!token || !headerName) {
    setCsrfToken(null);
    throw new Error('Invalid CSRF response: token and headerName are required');
  }

  setCsrfToken(token, headerName);
  return { ...data, token, headerName };
}

export async function apiFetch(url, options = {}, fetcher = globalThis.fetch) {
  if (typeof fetcher !== 'function') {
    throw new Error('fetch is unavailable');
  }

  const method = (options.method || 'GET').toUpperCase();
  if (isUnsafeMethod(method) && url !== '/api/auth/csrf' && !csrfToken) {
    await fetchCsrfToken(fetcher);
  }

  const headers = { ...(options.headers || {}) };
  if (isUnsafeMethod(method) && csrfToken) {
    headers[csrfHeaderName] = csrfToken;
  }

  const response = await fetcher(url, {
    ...options,
    method,
    headers,
    credentials: 'include'
  });

  if (response.status === 401) {
    unauthorizedHandler(response);
  } else if (response.status === 403) {
    forbiddenHandler(response);
  }

  return response;
}
