import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');

test('AI healing page exposes failure analysis suggestions auto repair and verification workflows', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /activePage === 'healing'/);
  assert.match(source, /const healingCenter = ref/);
  assert.match(source, /const activeHealingTab = ref/);
  assert.match(source, /const healingBusy = ref/);
  assert.match(source, /const healingError = ref/);
  assert.match(source, /const healingSearch = ref/);
  assert.match(source, /const selectedHealingRecord = ref/);
  assert.match(source, /const selectedHealingSuggestionId = ref/);
  assert.match(source, /const healingAutoRepairEnabled = ref/);
  assert.match(source, /async function loadHealingCenter/);
  assert.match(source, /function switchHealingTab/);
  assert.match(source, /async function selectHealingRecord/);
  assert.match(source, /async function analyzeHealingFailure/);
  assert.match(source, /async function applySelectedHealingSuggestion/);
  assert.match(source, /async function autoRepairSelectedHealingRecord/);
  assert.match(source, /async function verifySelectedHealingRecord/);
  assert.match(source, /fetchHealingCenter/);
  assert.match(source, /fetchHealingRecord/);
  assert.match(source, /analyzeFailure/);
  assert.match(source, /applyHealingSuggestion/);
  assert.match(source, /autoRepairHealingRecord/);
  assert.match(source, /verifyHealingRecord/);
  assert.match(source, /class="healing-center-page"/);
  assert.match(source, /class="healing-tabs"/);
  assert.match(source, /class="healing-failure-summary"/);
  assert.match(source, /class="healing-screenshot-panel"/);
  assert.match(source, /class="healing-dom-diff-panel"/);
  assert.match(source, /class="healing-ai-reason-panel"/);
  assert.match(source, /class="healing-suggestion-list"/);
  assert.match(source, /class="healing-verify-result-panel"/);
  assert.match(source, /@click="analyzeHealingFailure"/);
  assert.match(source, /@click="applySelectedHealingSuggestion"/);
  assert.match(source, /@click="autoRepairSelectedHealingRecord"/);
  assert.match(source, /@click="verifySelectedHealingRecord"/);
});
