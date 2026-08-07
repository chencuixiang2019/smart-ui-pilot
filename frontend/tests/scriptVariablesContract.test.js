import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const currentDir = dirname(fileURLToPath(import.meta.url));
const componentPath = resolve(currentDir, '../src/components/data/ScriptVariablesWorkspace.vue');
const appPath = resolve(currentDir, '../src/App.vue');

test('script variables workspace implements the approved prototype actions', async () => {
  const source = await readFile(componentPath, 'utf8');

  assert.match(source, /变量管理/);
  assert.match(source, /环境绑定/);
  assert.match(source, /执行预检/);
  assert.match(source, /新增变量/);
  assert.match(source, /打开录制详情/);
  assert.match(source, /function openCreateDrawer/);
  assert.match(source, /function openEditDrawer/);
  assert.match(source, /async function saveVariable/);
  assert.match(source, /async function removeVariable/);
  assert.match(source, /async function runPreflight/);
  assert.match(source, /async function executeRecording/);
  assert.match(source, /function exportVariables/);
  assert.match(source, /emit\('open-recording'/);
  assert.match(source, /emit\('execute-recording'/);
  assert.match(source, /sourceType === 'fixed'/);
  assert.match(source, /sourceType === 'environment'/);
  assert.match(source, /sourceType === 'account'/);
  assert.match(source, /sourceType === 'dataset'/);
  assert.match(source, /sourceType === 'runtime'/);
  assert.match(source, /\$\{\{ draft\.key \}\}/);
  assert.doesNotMatch(source, /globalThis\.alert/);
  assert.doesNotMatch(source, /globalThis\.confirm/);
});

test('data management mounts script variables without replacing existing tabs', async () => {
  const source = await readFile(appPath, 'utf8');

  assert.match(source, /import ScriptVariablesWorkspace/);
  assert.match(source, /activeDataTab === 'scriptVariables'/);
  assert.match(source, /<ScriptVariablesWorkspace/);
  assert.match(source, /@open-recording="openScriptVariableRecording"/);
  assert.match(source, /@execute-recording="executeScriptVariableRecording"/);
  assert.match(source, /function openScriptVariableRecording/);
  assert.match(source, /function executeScriptVariableRecording/);
  assert.match(source, /activeDataTab === 'applications'/);
  assert.match(source, /activeDataTab === 'authStates'/);
  assert.match(source, /activeDataTab === 'accounts'/);
  assert.match(source, /activeDataTab === 'variables'/);
  assert.match(source, /activeDataTab === 'datasets'/);
});

test('script variable execution context is isolated and sensitive runtime values are masked', async () => {
  const source = await readFile(componentPath, 'utf8');

  assert.match(source, /function resetExecutionContext\(\)/);
  assert.match(source, /runtimeValues\.value = \{\}/);
  assert.match(source, /preflight\.value = null/);
  assert.match(source, /watch\(selectedEnvironmentId, resetExecutionContext\)/);
  assert.match(source, /watch\(selectedScriptId, async \(\) => \{\s*resetExecutionContext\(\)/);
  assert.match(source, /:type="item\.sensitive \? 'password' : 'text'"/);
});

test('script variables use independent pagination for the variable list', async () => {
  const source = await readFile(componentPath, 'utf8');

  assert.match(source, /const variablePage = ref\(1\)/);
  assert.match(source, /const variablePageSize = ref\(10\)/);
  assert.match(source, /const variablePagination = computed\(\(\) => paginateItems/);
  assert.match(source, /const paginatedVariables = computed/);
  assert.match(source, /const variablePaginationPages = computed/);
  assert.match(source, /function resetVariablePage\(\)/);
  assert.match(source, /function setVariablePage\(page\)/);
  assert.match(source, /watch\(\[keyword, statusFilter\], resetVariablePage\)/);
  assert.match(source, /v-for="variable in paginatedVariables"/);
  assert.match(source, /v-if="filteredVariables\.length" class="pagination-bar sv-pagination-bar"/);
  assert.match(source, /<option :value="10">10/);
  assert.match(source, /<option :value="20">20/);
  assert.match(source, /<option :value="50">50/);
});

test('script variable mutation and execution commands require canManage', async () => {
  const source = await readFile(componentPath, 'utf8');
  const appSource = await readFile(appPath, 'utf8');

  assert.match(source, /canManage: \{ type: Boolean, default: false \}/);
  assert.match(source, /canExecute: \{ type: Boolean, default: false \}/);
  assert.match(source, /if \(!props\.canManage\) return;/);
  assert.match(source, /if \(!props\.canExecute\) return;/);
  assert.match(source, /v-if="canManage" class="btn primary"/);
  assert.match(source, /v-if="canManage" class="link" type="button" @click="openEditDrawer\(variable\)"/);
  assert.match(source, /v-if="canManage" class="link danger" type="button" @click="askDelete\(variable\)"/);
  assert.match(source, /v-if="canManage && bindingFor\(variable, environment\.value\)" class="sv-binding-button"/);
  assert.match(source, /v-if="canManage" :class="\{ active: activeView === 'preflight' \}"/);
  assert.match(source, /v-if="canManage" class="btn" type="button" :disabled="busy" @click="runPreflight"/);
  assert.match(source, /v-if="canExecute" class="btn primary" type="button" :disabled="busy \|\| !selectedRecording" @click="executeRecording"/);
  assert.match(source, /v-if="canManage" class="btn danger"/);
  assert.match(appSource, /:can-execute="canManageData && canManageRecording"/);
});
