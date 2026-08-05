import { apiFetch, fetchCsrfToken } from './apiClient.js';

async function unwrap(response) {
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    payload = null;
  }

  if (!response.ok) {
    const requestError = new Error(payload?.message || `authentication request failed: ${response.status}`);
    requestError.status = response.status;
    throw requestError;
  }

  return payload?.success ? payload.data : payload;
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
  return unwrap(await requestWithClient('/api/auth/me', {
    headers: { Accept: 'application/json' }
  }, fetcher));
}

export async function bootstrapAuthentication(fetcher = apiFetch) {
  await fetchCsrfWithClient(fetcher);
  return getCurrentUser(fetcher);
}

export async function login(credentials, fetcher = apiFetch) {
  await fetchCsrfWithClient(fetcher);
  return unwrap(await requestWithClient('/api/auth/login', jsonOptions('POST', credentials), fetcher));
}

export async function logout(fetcher = apiFetch) {
  return unwrap(await requestWithClient('/api/auth/logout', jsonOptions('POST'), fetcher));
}
