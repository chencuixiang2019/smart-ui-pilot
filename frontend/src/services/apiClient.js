let csrfToken = null;
let csrfHeaderName = 'X-CSRF-TOKEN';
let unauthorizedHandler = () => {};
let forbiddenHandler = () => {};
let apiSessionGeneration = 0;

function isUnsafeMethod(method) {
  return !['GET', 'HEAD', 'OPTIONS'].includes((method || 'GET').toUpperCase());
}

function responseError(response, message) {
  const error = new Error(message || `api request failed: ${response.status}`);
  error.status = response.status;
  return error;
}

function staleAuthenticationError() {
  const error = new Error('Authentication session changed');
  error.code = 'STALE_AUTHENTICATION';
  return error;
}

function requireCurrentApiSession(generation) {
  if (!isApiSessionCurrent(generation)) {
    throw staleAuthenticationError();
  }
}

function guardResponse(response, generation) {
  const guardedReaders = new Set(['arrayBuffer', 'blob', 'formData', 'json', 'text']);
  return new Proxy(response, {
    get(target, property) {
      requireCurrentApiSession(generation);
      const value = Reflect.get(target, property, target);
      if (typeof value !== 'function') {
        return value;
      }
      if (!guardedReaders.has(property)) {
        return value.bind(target);
      }
      return async (...args) => {
        requireCurrentApiSession(generation);
        try {
          const result = await value.apply(target, args);
          requireCurrentApiSession(generation);
          return result;
        } catch (error) {
          requireCurrentApiSession(generation);
          throw error;
        }
      };
    }
  });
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

export function invalidateApiSession() {
  apiSessionGeneration += 1;
}

export function captureApiSession() {
  return apiSessionGeneration;
}

export function isApiSessionCurrent(generation) {
  return generation === apiSessionGeneration;
}

export function isApiSessionError(error) {
  return error?.code === 'STALE_AUTHENTICATION';
}

export function createApiSessionGuard() {
  const generation = captureApiSession();
  return {
    commit(callback) {
      if (!isApiSessionCurrent(generation)) return false;
      callback();
      return true;
    },
    isCurrent() {
      return isApiSessionCurrent(generation);
    },
    shouldIgnore(error) {
      return isApiSessionError(error) || !isApiSessionCurrent(generation);
    }
  };
}

export async function fetchCsrfToken(fetcher = globalThis.fetch) {
  const requestGeneration = captureApiSession();
  const response = await apiFetch('/api/auth/csrf', {
    headers: { Accept: 'application/json' }
  }, fetcher);
  const payload = await response.json();
  requireCurrentApiSession(requestGeneration);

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

  requireCurrentApiSession(requestGeneration);
  setCsrfToken(token, headerName);
  return { ...data, token, headerName };
}

export async function apiFetch(url, options = {}, fetcher = globalThis.fetch) {
  if (typeof fetcher !== 'function') {
    throw new Error('fetch is unavailable');
  }

  const requestGeneration = captureApiSession();
  const method = (options.method || 'GET').toUpperCase();
  if (isUnsafeMethod(method) && url !== '/api/auth/csrf' && !csrfToken) {
    await fetchCsrfToken(fetcher);
    requireCurrentApiSession(requestGeneration);
  }

  const headers = { ...(options.headers || {}) };
  if (isUnsafeMethod(method) && csrfToken) {
    headers[csrfHeaderName] = csrfToken;
  }

  let response;
  try {
    response = await fetcher(url, {
      ...options,
      method,
      headers,
      credentials: 'include'
    });
    if (typeof response?.clone === 'function') {
      const bodyCopy = response.clone();
      if (typeof bodyCopy?.arrayBuffer === 'function') {
        await bodyCopy.arrayBuffer();
      }
    }
  } catch (error) {
    requireCurrentApiSession(requestGeneration);
    throw error;
  }
  requireCurrentApiSession(requestGeneration);

  if (response.status === 401) {
    unauthorizedHandler(response);
  } else if (response.status === 403) {
    forbiddenHandler(response);
  }

  return guardResponse(response, requestGeneration);
}
