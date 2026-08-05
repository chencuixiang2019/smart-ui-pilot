import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { fetchAssertionCenter } from '../src/services/assertionApi.js';
import { fetchDataCenter } from '../src/services/dataApi.js';
import { fetchDslDesigner } from '../src/services/dslApi.js';
import { fetchExecutionCenter } from '../src/services/executionApi.js';
import { fetchHealingCenter } from '../src/services/healingApi.js';
import { fetchRecordingCenter } from '../src/services/recordingApi.js';
import { fetchReportOverview } from '../src/services/reportApi.js';
import { fetchScenarioDesigner } from '../src/services/scenarioApi.js';
import { fetchWorkbenchSummary } from '../src/services/workbenchApi.js';

const apiClientUrl = new URL('../src/services/apiClient.js', import.meta.url);
const currentDir = dirname(fileURLToPath(import.meta.url));

async function loadApiClient() {
  return import(apiClientUrl.href).catch(() => ({}));
}

test('apiFetch fetches CSRF before an unsafe request and includes credentials', async () => {
  const { apiFetch, setCsrfToken } = await loadApiClient();
  assert.equal(typeof apiFetch, 'function');
  assert.equal(typeof setCsrfToken, 'function');

  setCsrfToken(null);
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, options });
    if (url === '/api/auth/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ success: true, data: { headerName: 'X-CSRF-TOKEN', token: 'test-csrf-token' } })
      };
    }
    return { ok: true, status: 200, json: async () => ({ success: true }) };
  };

  await apiFetch('/api/recordings', { method: 'POST', headers: { Accept: 'application/json' } }, fetcher);

  assert.deepEqual(calls.map((call) => call.url), ['/api/auth/csrf', '/api/recordings']);
  assert.equal(calls[1].options.credentials, 'include');
  assert.equal(calls[1].options.headers['X-CSRF-TOKEN'], 'test-csrf-token');
});

test('apiFetch rejects malformed CSRF payloads without issuing the unsafe request', async () => {
  const { apiFetch, setCsrfToken } = await loadApiClient();
  setCsrfToken(null);

  const malformedPayloads = [
    { headerName: 'X-CSRF-TOKEN' },
    { headerName: 'X-CSRF-TOKEN', token: ' ' },
    { headerName: ' ', token: 'placeholder' }
  ];

  for (const data of malformedPayloads) {
    let targetCallCount = 0;
    const fetcher = async (url) => {
      if (url === '/api/auth/csrf') {
        return {
          ok: true,
          status: 200,
          json: async () => ({ success: true, data })
        };
      }
      targetCallCount += 1;
      return { ok: true, status: 200, json: async () => ({ success: true }) };
    };

    await assert.rejects(
      apiFetch('/api/recordings', { method: 'POST' }, fetcher),
      /CSRF/i
    );
    assert.equal(targetCallCount, 0);
  }
});

test('apiFetch sends each unauthorized response to the unauthorized handler once', async () => {
  const { apiFetch, setCsrfToken, setUnauthorizedHandler, setForbiddenHandler } = await loadApiClient();
  assert.equal(typeof apiFetch, 'function');
  assert.equal(typeof setCsrfToken, 'function');
  assert.equal(typeof setUnauthorizedHandler, 'function');
  assert.equal(typeof setForbiddenHandler, 'function');

  setCsrfToken(null);
  let unauthorizedCount = 0;
  setUnauthorizedHandler(() => { unauthorizedCount += 1; });
  setForbiddenHandler(() => {});

  await apiFetch('/api/auth/me', {}, async () => ({ ok: false, status: 401, json: async () => ({}) }));

  assert.equal(unauthorizedCount, 1);
});

test('apiFetch sends forbidden responses to the forbidden handler without altering the request seam', async () => {
  const { apiFetch, setCsrfToken, setUnauthorizedHandler, setForbiddenHandler } = await loadApiClient();
  assert.equal(typeof apiFetch, 'function');
  assert.equal(typeof setCsrfToken, 'function');
  assert.equal(typeof setUnauthorizedHandler, 'function');
  assert.equal(typeof setForbiddenHandler, 'function');

  setCsrfToken(null);
  let forbiddenCount = 0;
  setUnauthorizedHandler(() => {});
  setForbiddenHandler(() => { forbiddenCount += 1; });
  const fetcher = async () => ({ ok: false, status: 403, json: async () => ({}) });

  await apiFetch('/api/workbench/summary', {}, fetcher);

  assert.equal(forbiddenCount, 1);
});

test('business services default to apiFetch while retaining a fetcher argument', async () => {
  const servicePaths = [
    '../src/services/assertionApi.js',
    '../src/services/dataApi.js',
    '../src/services/dslApi.js',
    '../src/services/executionApi.js',
    '../src/services/healingApi.js',
    '../src/services/recordingApi.js',
    '../src/services/reportApi.js',
    '../src/services/scenarioApi.js',
    '../src/services/scriptVariableApi.js',
    '../src/services/userManagementApi.js',
    '../src/services/workbenchApi.js'
  ];

  for (const servicePath of servicePaths) {
    const source = await readFile(resolve(currentDir, servicePath), 'utf8');
    assert.match(source, /import \{ apiFetch \} from '\.\/apiClient\.js';/);
    assert.doesNotMatch(source, /fetcher = globalThis\.fetch/);
    assert.match(source, /fetcher = apiFetch/);
  }
});

test('fallback loaders rethrow authorization failures instead of exposing demo data', async () => {
  const forbiddenFetcher = async () => ({
    ok: false,
    status: 403,
    json: async () => ({ success: false, message: '无权限执行此操作' })
  });
  const fallbackLoaders = [
    () => fetchAssertionCenter(forbiddenFetcher),
    () => fetchDataCenter(forbiddenFetcher),
    () => fetchDslDesigner(forbiddenFetcher),
    () => fetchExecutionCenter(forbiddenFetcher),
    () => fetchHealingCenter(forbiddenFetcher),
    () => fetchRecordingCenter(forbiddenFetcher),
    () => fetchReportOverview({}, forbiddenFetcher),
    () => fetchScenarioDesigner(forbiddenFetcher),
    () => fetchWorkbenchSummary(forbiddenFetcher)
  ];

  for (const loadFallback of fallbackLoaders) {
    await assert.rejects(loadFallback, /无权限执行此操作|403/);
  }
});
