import test from 'node:test';
import assert from 'node:assert/strict';
import {
  createDslScript,
  debugDslScript,
  fetchDslDesigner,
  fetchDslScript,
  fetchDslVersions,
  formatDslScript,
  publishDslScript,
  saveDslScript,
  validateDslScript
} from '../src/services/dslApi.js';

test('fetchDslDesigner unwraps DSL designer summary', async () => {
  const result = await fetchDslDesigner(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        scripts: [{ id: 'dsl_login', name: 'Login DSL' }],
        selectedScript: { id: 'dsl_login', name: 'Login DSL', content: '{"steps":[]}' },
        componentLibrary: [{ group: 'basic', items: [{ action: 'click' }] }],
        variables: [{ name: 'baseUrl', value: 'https://test.shop.com' }],
        datasets: [{ name: 'loginData', rowCount: 8 }],
        assertions: [{ name: 'page_title', type: 'title' }]
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.selectedScript.id, 'dsl_login');
  assert.equal(result.componentLibrary[0].items[0].action, 'click');
});

test('fetchDslDesigner returns seeded fallback when API fails', async () => {
  const result = await fetchDslDesigner(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.ok(result.scripts.length >= 1);
  assert.equal(result.selectedScript.format, 'json');
  assert.match(result.selectedScript.content, /"steps"/);
});

test('DSL API actions call the detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'dsl_login',
          format: 'json',
          content: '{"steps":[]}',
          validationStatus: 'passed',
          debugStatus: 'passed',
          publishStatus: 'published',
          versions: [{ versionNo: 'v4' }]
        }
      })
    };
  };

  await fetchDslScript('dsl_login', fetcher);
  await createDslScript({ name: 'New DSL', format: 'json', content: '{"steps":[]}' }, fetcher);
  await saveDslScript('dsl_login', { format: 'yaml', content: 'steps: []' }, fetcher);
  await formatDslScript('dsl_login', { format: 'json', content: '{"steps":[]}' }, fetcher);
  await validateDslScript('dsl_login', { format: 'json', content: '{"steps":[]}' }, fetcher);
  await debugDslScript('dsl_login', { environment: 'test' }, fetcher);
  await publishDslScript('dsl_login', { comment: 'ready' }, fetcher);
  await fetchDslVersions('dsl_login', fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/dsl-scripts/dsl_login',
    'POST /api/dsl-scripts',
    'PUT /api/dsl-scripts/dsl_login',
    'POST /api/dsl-scripts/dsl_login/format',
    'POST /api/dsl-scripts/dsl_login/validate',
    'POST /api/dsl-scripts/dsl_login/debug',
    'POST /api/dsl-scripts/dsl_login/publish',
    'GET /api/dsl-scripts/dsl_login/versions'
  ]);
});
