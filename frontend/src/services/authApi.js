import { apiFetch, fetchCsrfToken } from './apiClient.js';

const DEFAULT_AUTHENTICATION_ERROR = '认证请求失败，请稍后重试';
const PROTOCOL_AUTHENTICATION_ERROR = '认证服务返回异常，请稍后重试';
const CHINESE_TEXT = /[\u3400-\u9fff]/;

export function authenticationErrorMessage(error, fallback = DEFAULT_AUTHENTICATION_ERROR) {
  const message = typeof error === 'string' ? error : error?.message;
  return typeof message === 'string' && CHINESE_TEXT.test(message)
    ? message.trim()
    : fallback;
}

function authenticationError(error, fallback = DEFAULT_AUTHENTICATION_ERROR, status = error?.status) {
  const message = authenticationErrorMessage(error, fallback);
  if (error instanceof Error && error.message === message) {
    return error;
  }
  const normalizedError = new Error(message);
  normalizedError.status = status;
  return normalizedError;
}

async function unwrap(response) {
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    throw authenticationError(error, PROTOCOL_AUTHENTICATION_ERROR, response.status);
  }

  if (!payload || typeof payload !== 'object') {
    throw authenticationError(null, PROTOCOL_AUTHENTICATION_ERROR, response.status);
  }

  if (!response.ok) {
    throw authenticationError(payload?.message, DEFAULT_AUTHENTICATION_ERROR, response.status);
  }

  if (payload.success === false) {
    throw authenticationError(payload.message, DEFAULT_AUTHENTICATION_ERROR, response.status);
  }

  return payload?.success ? payload.data : payload;
}

async function withAuthenticationError(operation) {
  try {
    return await operation();
  } catch (error) {
    throw authenticationError(error);
  }
}

function jsonOptions(method, body) {
  return {
    method,
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json'
    },
    body: body === undefined ? undefined : JSON.stringify(body)
  };
}

function requestWithClient(url, options, fetcher) {
  return fetcher === apiFetch
    ? apiFetch(url, options)
    : apiFetch(url, options, fetcher);
}

function fetchCsrfWithClient(fetcher) {
  return fetcher === apiFetch
    ? fetchCsrfToken()
    : fetchCsrfToken(fetcher);
}

export async function getCurrentUser(fetcher = apiFetch) {
  return withAuthenticationError(async () => {
    return unwrap(await requestWithClient('/api/auth/me', {
      headers: { Accept: 'application/json' }
    }, fetcher));
  });
}

export async function bootstrapAuthentication(fetcher = apiFetch) {
  return withAuthenticationError(async () => {
    await fetchCsrfWithClient(fetcher);
    return getCurrentUser(fetcher);
  });
}

export async function login(credentials, fetcher = apiFetch) {
  return withAuthenticationError(async () => {
    await fetchCsrfWithClient(fetcher);
    return unwrap(await requestWithClient('/api/auth/login', jsonOptions('POST', credentials), fetcher));
  });
}

export async function logout(fetcher = apiFetch) {
  return withAuthenticationError(async () => {
    return unwrap(await requestWithClient('/api/auth/logout', jsonOptions('POST'), fetcher));
  });
}
