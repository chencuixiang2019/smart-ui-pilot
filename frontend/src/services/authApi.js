import { apiFetch, fetchCsrfToken } from './apiClient.js';

const DEFAULT_AUTHENTICATION_ERROR = '认证请求失败，请稍后重试';
const PROTOCOL_AUTHENTICATION_ERROR = '认证服务返回异常，请稍后重试';
const CHINESE_TEXT = /[\u3400-\u9fff]/;
const AUTHENTICATION_ERROR_PROVENANCE = Symbol('authenticationErrorProvenance');
const BACKEND_MESSAGE = 'backend-message';
const CONTROLLED_MESSAGE = 'controlled-message';

function chineseMessage(message) {
  return typeof message === 'string' && CHINESE_TEXT.test(message)
    ? message.trim()
    : null;
}

function createAuthenticationError(message, status, provenance) {
  const error = new Error(message);
  error.status = status;
  error[AUTHENTICATION_ERROR_PROVENANCE] = provenance;
  return error;
}

function isAuthenticationError(error) {
  const provenance = error?.[AUTHENTICATION_ERROR_PROVENANCE];
  return provenance === BACKEND_MESSAGE || provenance === CONTROLLED_MESSAGE;
}

export function authenticationErrorMessage(error, fallback = DEFAULT_AUTHENTICATION_ERROR) {
  if (isAuthenticationError(error)) {
    return error.message;
  }
  return chineseMessage(fallback) ?? DEFAULT_AUTHENTICATION_ERROR;
}

function authenticationError(error, fallback = DEFAULT_AUTHENTICATION_ERROR, status = error?.status) {
  if (isAuthenticationError(error)) {
    return error;
  }
  return createAuthenticationError(
    chineseMessage(fallback) ?? DEFAULT_AUTHENTICATION_ERROR,
    status,
    CONTROLLED_MESSAGE
  );
}

function backendAuthenticationError(message, fallback, status) {
  const trustedMessage = chineseMessage(message);
  return createAuthenticationError(
    trustedMessage ?? fallback,
    status,
    trustedMessage ? BACKEND_MESSAGE : CONTROLLED_MESSAGE
  );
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
    throw backendAuthenticationError(payload.message, DEFAULT_AUTHENTICATION_ERROR, response.status);
  }

  if (payload.success === false) {
    throw backendAuthenticationError(payload.message, DEFAULT_AUTHENTICATION_ERROR, response.status);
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
