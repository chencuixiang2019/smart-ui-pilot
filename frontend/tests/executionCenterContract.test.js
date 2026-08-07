import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');

test('execution center hides the summary metric cards', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.doesNotMatch(source, /v-for="metric in executionCenter\.metrics"/);
});

test('execution center page exposes task creation monitoring and failure workflows', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /activePage === 'execution'/);
  assert.match(source, /const executionCenter = ref/);
  assert.match(source, /const activeExecutionTab = ref/);
  assert.match(source, /const executionBusy = ref/);
  assert.match(source, /const executionError = ref/);
  assert.match(source, /const executionSearch = ref/);
  assert.match(source, /const executionFilters = ref/);
  assert.match(source, /const executionDrawerOpen = ref/);
  assert.match(source, /const executionTaskDraft = ref/);
  assert.match(source, /const executionLogs = ref/);
  assert.match(source, /const healingAnalysis = ref/);
  assert.match(source, /async function loadExecutionCenter/);
  assert.match(source, /function switchExecutionTab/);
  assert.match(source, /function openExecutionCreateDrawer/);
  assert.match(source, /async function createExecutionTaskFromDrawer/);
  assert.match(source, /async function selectExecutionTask/);
  assert.match(source, /async function refreshExecutionLogs/);
  assert.match(source, /async function cancelSelectedExecutionTask/);
  assert.match(source, /async function rerunSelectedExecutionTask/);
  assert.match(source, /async function analyzeSelectedExecutionFailure/);
  assert.match(source, /fetchExecutionCenter/);
  assert.match(source, /createExecutionTask/);
  assert.match(source, /fetchExecutionTask/);
  assert.match(source, /fetchExecutionLogs/);
  assert.match(source, /cancelExecutionTask/);
  assert.match(source, /rerunExecutionTask/);
  assert.match(source, /analyzeExecutionFailure/);
  assert.match(source, /class="execution-center-page"/);
  assert.match(source, /class="execution-tabs"/);
  assert.match(source, /class="execution-filter-bar"/);
  assert.match(source, /class="execution-task-table"/);
  assert.match(source, /class="execution-detail-panel"/);
  assert.match(source, /class="execution-log-box"/);
  assert.match(source, /class="execution-screenshot"/);
  assert.match(source, /class="execution-step-list"/);
  assert.match(source, /class="execution-task-drawer"/);
  assert.match(source, /@click="openExecutionCreateDrawer"/);
  assert.match(source, /@click="createExecutionTaskFromDrawer"/);
  assert.match(source, /@click="refreshExecutionLogs"/);
  assert.match(source, /@click="cancelSelectedExecutionTask"/);
  assert.match(source, /@click="rerunSelectedExecutionTask"/);
  assert.match(source, /@click="analyzeSelectedExecutionFailure"/);
});

test('execution center guards create cancel rerun and failure actions', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const canRunExecution = computed\(\(\) => hasPermission\('action\.execution\.run'\)\)/);
  assert.match(source, /if \(!canRunExecution\.value\) return denyUnauthorizedAction\(\);/);
  assert.match(source, /executionBusy \|\| !canRunExecution/);
});
