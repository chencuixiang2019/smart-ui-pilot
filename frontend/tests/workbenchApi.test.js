import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';
import { fetchWorkbenchSummary } from '../src/services/workbenchApi.js';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');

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

test('workbench hides the top process navigation strip', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.doesNotMatch(source, /class="quick-flow"/);
  assert.doesNotMatch(source, /v-for="step in summary\.processFlow"/);
});
