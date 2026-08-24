import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');
const mainCssPath = resolve(currentDir, '../src/assets/main.css');

test('recording center hides the summary metric cards', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.doesNotMatch(source, /v-for="metric in recordingCenter\.metrics"/);
});

test('recording list renders paginated rows with pagination controls', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const recordingPage = ref\(1\);/);
  assert.match(source, /const recordingPageSize = ref\(5\);/);
  assert.match(source, /const recordingPagination = computed/);
  assert.match(source, /const paginatedRecordings = computed/);
  assert.match(source, /v-for="recording in paginatedRecordings"/);
  assert.match(source, /class="pagination-bar"/);
  assert.match(source, /class="pagination-controls"/);
  assert.match(source, /@click="setRecordingPage\(recordingPagination\.currentPage - 1\)"/);
  assert.match(source, /@click="setRecordingPage\(recordingPagination\.currentPage \+ 1\)"/);
});

test('recording list keeps secondary asset actions behind more', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /availableRecordingMoreActions/);
  assert.match(source, /const expandedRecordingActionId = ref\(''\);/);
  assert.match(source, /class="more-actions"/);
  assert.match(source, /v-for="moreAction in availableRecordingMoreActions\(recording\)"/);
  assert.match(source, /expandedRecordingActionId === recording\.id/);
});

test('recording list keeps search and recording entry actions on one desktop row', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(
    source,
    /<div class="toolbar recording-toolbar">[\s\S]*<label class="search recording-search"[\s\S]*@click="openImportModal"[\s\S]*@click="openAiModal"[\s\S]*@click="openManualModal"[\s\S]*<\/div>/
  );
  assert.match(styles, /\.recording-toolbar\s*\{[\s\S]*flex-wrap:\s*nowrap;[\s\S]*\}/);
  assert.match(styles, /\.recording-search\s*\{[\s\S]*flex:[^;]+;[\s\S]*min-width:[^;]+;[\s\S]*\}/);
  assert.match(styles, /\.recording-toolbar\s+\.btn\s*\{[\s\S]*white-space:\s*nowrap;[\s\S]*\}/);
});

test('recording center exposes import and AI recording workflows', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const showImportModal = ref\(false\);/);
  assert.match(source, /const showAiModal = ref\(false\);/);
  assert.match(source, /const importFileInput = ref\(null\);/);
  assert.match(source, /const selectedImportFile = ref\(null\);/);
  assert.match(source, /const aiNaturalLanguageFileInput = ref\(null\);/);
  assert.match(source, /const selectedAiNaturalLanguageFile = ref\(null\);/);
  assert.match(source, /function openImportModal\(\)/);
  assert.match(source, /function openAiModal\(\)/);
  assert.match(source, /function triggerImportFilePicker\(\)/);
  assert.match(source, /async function handleImportScriptFile/);
  assert.match(source, /function triggerAiNaturalLanguageFilePicker\(\)/);
  assert.match(source, /async function handleAiNaturalLanguageScriptFile/);
  assert.match(source, /function applyAiNaturalLanguageYaml/);
  assert.match(source, /async function submitImportRecording\(\)/);
  assert.match(source, /async function submitAiRecording\(\)/);
  assert.match(source, /importRecordingDraft/);
  assert.match(source, /runAiRecordingMvpFlow/);
  assert.match(source, /@click="openImportModal"/);
  assert.match(source, /@click="openAiModal"/);
  assert.match(source, /ref="importFileInput"/);
  assert.match(source, /accept="\.py,\.json,\.yaml,\.yml"/);
  assert.match(source, /@click="triggerImportFilePicker"/);
  assert.match(source, /@change="handleImportScriptFile"/);
  assert.match(source, /ref="aiNaturalLanguageFileInput"/);
  assert.match(source, /accept="\.yaml,\.yml"/);
  assert.match(source, /@click="downloadAiNaturalLanguageTemplate"/);
  assert.match(source, /@click="triggerAiNaturalLanguageFilePicker"/);
  assert.match(source, /@change="handleAiNaturalLanguageScriptFile"/);
  assert.match(source, /v-model="aiForm\.naturalLanguageScriptYaml"/);
  assert.match(source, /executionMode:\s*'ai'/);
  assert.match(source, /aiApiEndpoint:/);
  assert.match(source, /aiApiToken:/);
  assert.match(source, /v-model="aiForm\.executionMode"/);
  assert.match(source, /v-if="aiForm\.executionMode === 'ai'"/);
  assert.match(source, /v-model\.trim="aiForm\.aiApiEndpoint"/);
  assert.match(source, /v-model\.trim="aiForm\.aiApiToken"/);
  assert.match(source, /class="[^"]*ai-provider-config[^"]*"/);
  assert.match(source, /执行 AI 录制/);
  assert.match(source, /class="[^"]*import-file-picker[^"]*"/);
  assert.match(source, /class="[^"]*ai-natural-language-import[^"]*"/);
  assert.match(source, /class="import-file-meta"/);
  assert.match(source, /class="ai-natural-language-preview"/);
  assert.match(source, /<h2>导入录制<\/h2>/);
  assert.match(source, /<h2>AI 录制<\/h2>/);
  assert.match(source, /latestAiTask/);
  assert.doesNotMatch(source, /<button class="btn" type="button" disabled>导入录制<\/button>/);
  assert.doesNotMatch(source, /<button class="btn" type="button" disabled>AI 录制<\/button>/);
});

test('recording list shows imported script filename as the artifact when no DSL exists', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /function recordingArtifactLabel\(recording\)/);
  assert.match(source, /recording\.sourceFileName/);
  assert.match(source, /recordingArtifactLabel\(recording\)/);
});

test('global modal backdrops do not close when users click outside the dialog', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /class="modal-backdrop"/);
  assert.doesNotMatch(source, /class="modal-backdrop"[^>]*@click\.self/);
});

test('manual recording can select a reusable authentication precondition', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /authProfileId:\s*''/);
  assert.match(source, /filterUsableAuthProfiles/);
  assert.match(source, /const recordingAuthProfileOptions = computed/);
  assert.match(source, /v-model="manualForm\.authProfileId"/);
  assert.match(source, /不使用登录态/);
  assert.match(source, /v-for="profile in recordingAuthProfileOptions"/);
});

test('AI recording can select a reusable authentication precondition', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const aiRecordingAuthProfileOptions = computed/);
  assert.match(source, /v-model="aiForm\.authProfileId"/);
  assert.match(source, /v-for="profile in aiRecordingAuthProfileOptions"/);
  assert.match(source, /resetAiAuthProfileSelection/);
});

test('selected navigation items and recording conversion controls stay hidden', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const HIDDEN_NAV_KEYS = new Set\(\['dsl', 'assertion', 'healing'\]\);/);
  assert.match(source, /const visibleNavItems = computed/);
  assert.match(source, /!HIDDEN_NAV_KEYS\.has\(item\.key\)/);
  assert.match(source, /v-for="item in visibleNavItems"/);
  assert.doesNotMatch(source, /v-for="item in summary\.navItems"/);
  assert.doesNotMatch(source, /class="nav-count"/);
  assert.doesNotMatch(source, /@click="convertSelectedRecording\(selectedRecording\)"/);
  assert.doesNotMatch(source, />\s*转为 DSL\s*<\/button>/);
});

test('recording list guards entry points and row mutations with recording manage permission', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const canManageRecording = computed\(\(\) => hasPermission\('action\.recording\.manage'\)\)/);
  assert.match(source, /function canRunRecordingAction\(action\)/);
  assert.match(source, /:disabled="!canManageRecording" @click="openImportModal"/);
  assert.match(source, /:disabled="!canManageRecording" @click="openAiModal"/);
  assert.match(source, /:disabled="!canManageRecording" @click="openManualModal"/);
  assert.match(source, /recordingBusy \|\| !canRunRecordingAction\(action\)/);
  assert.match(source, /recordingBusy \|\| !canRunRecordingAction\(moreAction\)/);
  assert.match(source, /if \(!canRunRecordingAction\(action\)\) return denyUnauthorizedAction\(\);/);
});
