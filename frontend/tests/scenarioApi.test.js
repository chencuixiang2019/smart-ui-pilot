import test from 'node:test';
import assert from 'node:assert/strict';
import {
  createScenarioModule,
  createScenario,
  copyScenario,
  deleteScenario,
  fallbackScenarioDesigner,
  fetchScenario,
  fetchScenarioDesigner,
  fetchScenarioRunLogs,
  fetchScenarioVersions,
  publishScenario,
  runScenario,
  saveScenario,
  validateScenario
} from '../src/services/scenarioApi.js';

test('fetchScenarioDesigner unwraps scenario designer summary', async () => {
  const result = await fetchScenarioDesigner(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        scenarios: [{ id: 'scn_login', name: 'Login scenario' }],
        selectedScenario: {
          id: 'scn_login',
          name: 'Login scenario',
          nodes: [{ id: 'node_start', type: 'start', name: 'Start' }],
          edges: []
        },
        nodeLibrary: [{ type: 'start', label: 'Start' }],
        availableRecordings: [{ id: 'rec_login', name: 'Login recording' }],
        availableDslScripts: [{ id: 'dsl_login', name: 'Login DSL' }],
        modules: [{ id: 'login', value: 'login', label: 'Login', tone: 'green' }]
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.selectedScenario.id, 'scn_login');
  assert.equal(result.nodeLibrary[0].type, 'start');
  assert.equal(result.availableRecordings[0].id, 'rec_login');
  assert.equal(result.availableDslScripts[0].id, 'dsl_login');
  assert.equal(result.modules[0].id, 'login');
});

test('fetchScenarioDesigner returns seeded fallback when API fails', async () => {
  const result = await fetchScenarioDesigner(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.equal(result.selectedScenario.id, fallbackScenarioDesigner.selectedScenario.id);
  assert.ok(result.selectedScenario.nodes.length >= 3);
  assert.equal(result.nodeLibrary[1].type, 'dsl');
  assert.deepEqual(result.availableRecordings, []);
});

test('scenario API actions call the detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'scn_login',
          status: 'draft',
          validationStatus: 'passed',
          runStatus: 'queued',
          publishStatus: 'published',
          currentVersion: 'v2',
          versions: [{ versionNo: 'v2' }]
        }
      })
    };
  };

  await fetchScenario('scn_login', fetcher);
  await createScenarioModule({ name: 'Checkout', tone: 'blue' }, fetcher);
  await createScenario({ name: 'New scenario' }, fetcher);
  await saveScenario('scn_login', { nodes: [], edges: [] }, fetcher);
  await validateScenario('scn_login', fetcher);
  await runScenario('scn_login', { envId: 'env_test' }, fetcher);
  await copyScenario('scn_login', fetcher);
  await fetchScenarioRunLogs('scn_login', fetcher);
  await deleteScenario('scn_login', fetcher);
  await publishScenario('scn_login', { comment: 'ready' }, fetcher);
  await fetchScenarioVersions('scn_login', fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/scenarios/scn_login',
    'POST /api/scenarios/modules',
    'POST /api/scenarios',
    'PUT /api/scenarios/scn_login',
    'POST /api/scenarios/scn_login/validate',
    'POST /api/scenarios/scn_login/run',
    'POST /api/scenarios/scn_login/copy',
    'GET /api/scenarios/scn_login/run-logs',
    'DELETE /api/scenarios/scn_login',
    'POST /api/scenarios/scn_login/publish',
    'GET /api/scenarios/scn_login/versions'
  ]);
});

test('scenario API preserves readable authentication precondition errors', async () => {
  await assert.rejects(
    runScenario('scn_login', { envId: 'env_test' }, async () => ({
      ok: false,
      status: 409,
      json: async () => ({ success: false, message: '登录态已失效，已阻止启动场景' })
    })),
    /登录态已失效，已阻止启动场景/
  );
});
