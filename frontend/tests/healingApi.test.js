import test from 'node:test';
import assert from 'node:assert/strict';
import {
  analyzeFailure,
  applyHealingSuggestion,
  autoRepairHealingRecord,
  fallbackHealingCenter,
  fetchHealingCenter,
  fetchHealingRecord,
  verifyHealingRecord
} from '../src/services/healingApi.js';

test('fetchHealingCenter unwraps AI healing summary', async () => {
  const result = await fetchHealingCenter(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        tabs: [{ key: 'analysis', label: '失败分析' }],
        metrics: [{ label: '待处理', value: '1', tone: 'red' }],
        records: [{ id: 'heal_login', taskName: 'Login failed' }],
        selectedRecord: {
          id: 'heal_login',
          taskName: 'Login failed',
          failureType: 'selector_missing',
          confidence: 90,
          suggestions: [{ id: 'sug_1', title: 'Fix selector' }]
        }
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.selectedRecord.id, 'heal_login');
  assert.equal(result.selectedRecord.confidence, 90);
});

test('fetchHealingCenter returns seeded fallback when API fails', async () => {
  const result = await fetchHealingCenter(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.equal(result.selectedRecord.id, fallbackHealingCenter.selectedRecord.id);
  assert.ok(result.selectedRecord.suggestions.length >= 2);
});

test('healing API actions call detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'heal_login',
          healingRecordId: 'heal_login',
          status: 'verified',
          verifyStatus: 'passed',
          suggestions: [{ id: 'sug_1' }]
        }
      })
    };
  };

  await fetchHealingRecord('heal_login', fetcher);
  await analyzeFailure({ executionTaskId: 'exec_login', failedStepId: 'step_user' }, fetcher);
  await applyHealingSuggestion('heal_login', { suggestionId: 'sug_1' }, fetcher);
  await autoRepairHealingRecord('heal_login', { minConfidence: 85 }, fetcher);
  await verifyHealingRecord('heal_login', { envId: 'env_test' }, fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/healing-records/heal_login',
    'POST /api/healing/analyze',
    'POST /api/healing-records/heal_login/apply',
    'POST /api/healing-records/heal_login/auto-repair',
    'POST /api/healing-records/heal_login/verify'
  ]);
});
