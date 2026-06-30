import test from 'node:test';
import assert from 'node:assert/strict';
import { fetchWorkbenchSummary } from '../src/services/workbenchApi.js';

test('fetchWorkbenchSummary unwraps successful API responses', async () => {
  const data = {
    metrics: [{ label: '录制资产', value: '89' }],
    processFlow: [],
    executionQueue: [],
    qualityRisk: { resultDistribution: [], failureTop5: [] },
    navItems: []
  };

  const result = await fetchWorkbenchSummary(async () => ({
    ok: true,
    json: async () => ({ success: true, data })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.metrics[0].label, '录制资产');
});

test('fetchWorkbenchSummary returns seeded fallback data when the API fails', async () => {
  const result = await fetchWorkbenchSummary(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.equal(result.metrics.length, 5);
  assert.equal(result.executionQueue[2].status, '失败');
});
