import test from 'node:test';
import assert from 'node:assert/strict';
import {
  analyzeExecutionFailure,
  cancelExecutionTask,
  createExecutionTask,
  fallbackExecutionCenter,
  fetchExecutionCenter,
  fetchExecutionLogs,
  fetchExecutionTask,
  rerunExecutionTask
} from '../src/services/executionApi.js';

test('fetchExecutionCenter unwraps execution center summary', async () => {
  const result = await fetchExecutionCenter(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        tabs: [{ key: 'immediate', label: '即时任务' }],
        metrics: [{ label: '运行中', value: '1', tone: 'blue' }],
        tasks: [{ id: 'exec_login', name: 'Login regression', status: 'running' }],
        selectedTask: {
          id: 'exec_login',
          name: 'Login regression',
          progress: 42,
          steps: [{ id: 'step_open', name: 'Open page' }],
          logs: [{ timestamp: '10:30:15', level: 'info', message: 'start' }]
        },
        appOptions: [{ value: 'app_shop', label: 'Shop' }],
        environmentOptions: [{ value: 'env_test', label: 'test' }]
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.selectedTask.id, 'exec_login');
  assert.equal(result.selectedTask.progress, 42);
  assert.equal(result.tasks[0].status, 'running');
  assert.equal(result.appOptions[0].value, 'app_shop');
});

test('fetchExecutionCenter returns seeded fallback when API fails', async () => {
  const result = await fetchExecutionCenter(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.equal(result.selectedTask.id, fallbackExecutionCenter.selectedTask.id);
  assert.ok(result.tabs.length >= 3);
  assert.ok(result.selectedTask.steps.length >= 3);
});

test('execution API actions call detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'exec_login',
          taskId: 'exec_login',
          status: 'running',
          logs: [{ message: 'start' }],
          healingRecordId: 'heal_1'
        }
      })
    };
  };

  await fetchExecutionTask('exec_login', fetcher);
  await createExecutionTask({ name: 'New execution' }, fetcher);
  await cancelExecutionTask('exec_login', { reason: 'manual' }, fetcher);
  await rerunExecutionTask('exec_login', { envId: 'env_test' }, fetcher);
  await fetchExecutionLogs('exec_login', fetcher);
  await analyzeExecutionFailure({ executionTaskId: 'exec_login', failedStepId: 'step_assert' }, fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/execution-tasks/exec_login',
    'POST /api/execution-tasks',
    'POST /api/execution-tasks/exec_login/cancel',
    'POST /api/execution-tasks/exec_login/rerun',
    'GET /api/execution-tasks/exec_login/logs',
    'POST /api/healing/analyze'
  ]);
});
