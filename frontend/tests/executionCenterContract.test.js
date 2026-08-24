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

test('execution center page exposes task list creation and hides the right detail workspace', async () => {
  const source = await readFile(appVuePath, 'utf8');
  const styles = await readFile(resolve(currentDir, '../src/assets/main.css'), 'utf8');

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
  assert.match(source, /class="execution-task-drawer"/);
  assert.match(source, /@click="openExecutionCreateDrawer"/);
  assert.match(source, /@click="createExecutionTaskFromDrawer"/);
  assert.match(source, /class="execution-detail-panel"/);
  assert.match(styles, /\.execution-layout\s*\{[^}]*grid-template-columns:\s*minmax\(0,\s*1fr\);/);
  assert.match(styles, /\.execution-detail-panel\s*\{[^}]*display:\s*none;/);
});

test('execution center guards create cancel rerun and failure actions', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const canRunExecution = computed\(\(\) => hasPermission\('action\.execution\.run'\)\)/);
  assert.match(source, /if \(!canRunExecution\.value\) return denyUnauthorizedAction\(\);/);
  assert.match(source, /executionBusy \|\| !canRunExecution/);
});

test('execution center shows the logged-in username as executor', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const executionCurrentExecutor = computed/);
  assert.match(source, /function executionExecutorName\(task\)/);
  assert.match(source, /currentUser\.value\?\.username/);
  assert.match(source, /<td>\{\{ executionExecutorName\(task\) \}\}<\/td>/);
  assert.match(source, /selectedExecutionTask\.environmentName \}\} \/ \{\{ executionExecutorName\(selectedExecutionTask\) \}\}/);
  assert.match(source, /<b>\{\{ executionExecutorName\(selectedExecutionTask\) \}\}<\/b>/);
  assert.doesNotMatch(source, /<td>\{\{ task\.executor \}\}<\/td>/);
  assert.doesNotMatch(source, /selectedExecutionTask\.executor \|\| '-'/);
  assert.doesNotMatch(source, /executor:\s*executionCenter\.value\.executorOptions\?\.\[0\]\?\.value \|\| '张三'/);
});

test('execution center opens a task detail drawer from the view action', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const executionDetailDrawerOpen = ref\(false\)/);
  assert.match(source, /function closeExecutionDetailDrawer\(\)/);
  assert.match(source, /executionDetailDrawerOpen\.value = true/);
  assert.match(source, /v-if="executionDetailDrawerOpen && selectedExecutionTask"/);
  assert.match(source, /class="execution-detail-drawer"/);
  assert.match(source, /class="execution-detail-drawer-panel"/);
  assert.match(source, /@click="closeExecutionDetailDrawer"/);
  assert.match(source, /执行任务详情/);
  assert.match(source, /基础信息/);
  assert.match(source, /执行进度/);
  assert.match(source, /节点执行明细/);
  assert.match(source, /执行产物/);
  assert.match(source, /@click="selectExecutionTask\(task\)">查看<\/button>/);
});

test('execution center renders scenario orchestration rows with view execute and pause actions', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /buildScenarioExecutionTasks/);
  assert.match(source, /async function applyScenarioRowsToExecutionCenter/);
  assert.match(source, /const scenarioCenter = await fetchScenarioDesigner\(\)/);
  assert.match(source, /async function runExecutionScenario/);
  assert.match(source, /await runScenario\(task\.scenarioId/);
  assert.match(source, /async function pauseExecutionScenario/);
  assert.match(source, /人工暂停场景执行/);
  assert.match(source, />执行场景</);
  assert.match(source, />场景名称</);
  assert.match(source, />流程说明</);
  assert.match(source, /@click="runExecutionScenario\(task\)"/);
  assert.match(source, /@click="pauseExecutionScenario\(task\)"/);
  assert.match(source, /!task\.canPauseScenario/);
});

test('execution center keeps a scenario row running immediately after execute is accepted', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /function markScenarioTaskAsRunning\(task, executionTaskId = ''\)/);
  assert.match(source, /status:\s*'running'/);
  assert.match(source, /statusLabel:\s*'运行中'/);
  assert.match(source, /statusTone:\s*'run'/);
  assert.match(source, /canPauseScenario:\s*Boolean\(executionTaskId\)/);
  assert.match(source, /updatedTask = markScenarioTaskAsRunning\(updatedTask, executionTaskId\)/);
  assert.doesNotMatch(source, /terminalStatuses\.includes\(task\?\.status\)/);
});

test('execution center preserves scenario detail steps and artifacts when backend returns a generic execution task', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /function mergeScenarioRowWithExecutionTask\(row, detail\)/);
  assert.match(source, /steps:\s*row\.steps\?\.length\s*\?\s*row\.steps\s*:\s*\(detail\.steps\s*\|\|\s*\[\]\)/);
  assert.match(source, /logs:\s*row\.logs\?\.length\s*\?\s*row\.logs\s*:\s*\(detail\.logs\s*\|\|\s*\[\]\)/);
  assert.match(source, /screenshot:\s*row\.screenshot\s*\|\|\s*detail\.screenshot\s*\|\|\s*''/);
  assert.match(source, /videoPath:\s*row\.videoPath\s*\|\|\s*detail\.videoPath\s*\|\|\s*detail\.video\s*\|\|\s*''/);
  assert.match(source, /reportId:\s*row\.reportId\s*\|\|\s*detail\.reportId\s*\|\|\s*''/);
});
