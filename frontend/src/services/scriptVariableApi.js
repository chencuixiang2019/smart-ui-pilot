import { apiFetch } from './apiClient.js';

async function unwrap(response) {
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    payload = null;
  }
  if (!response.ok) {
    throw new Error(payload?.message || `script variable api failed: ${response.status}`);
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

export async function fetchScriptVariables(filters = {}, fetcher = apiFetch) {
  const search = new URLSearchParams();
  if (filters.scriptId) search.set('scriptId', filters.scriptId);
  if (filters.environmentId) search.set('environmentId', filters.environmentId);
  const suffix = search.toString() ? `?${search}` : '';
  return unwrap(await fetcher(`/api/script-variables${suffix}`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function createScriptVariable(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/script-variables', jsonOptions('POST', input)));
}

export async function updateScriptVariable(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/script-variables/${encodeURIComponent(id)}`, jsonOptions('PUT', input)));
}

export async function deleteScriptVariable(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/script-variables/${encodeURIComponent(id)}`, jsonOptions('DELETE')));
}

export async function preflightScriptVariables(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/script-variables/preflight', jsonOptions('POST', input)));
}
