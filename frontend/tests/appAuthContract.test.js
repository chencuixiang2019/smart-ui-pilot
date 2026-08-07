import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appPath = resolve(currentDir, '../src/App.vue');

async function appSource() {
  return readFile(appPath, 'utf8');
}

test('app bootstraps the memory-only server session before loading business data', async () => {
  const source = await appSource();

  assert.match(source, /import LoginPage from '.\/components\/auth\/LoginPage\.vue'/);
  assert.match(source, /bootstrapAuthentication/);
  assert.match(source, /logout as logoutAuthentication/);
  assert.match(source, /setUnauthorizedHandler/);
  assert.match(source, /setForbiddenHandler/);
  assert.match(source, /const authenticationState = ref\('checking'\)/);
  assert.match(source, /const currentUser = ref\(null\)/);
  assert.match(source, /await bootstrapAuthentication\(\)/);
  assert.match(source, /await loadAuthorizedBusinessData\(\)/);
  assert.doesNotMatch(source, /localStorage|sessionStorage/);
});

test('checking and anonymous states do not mount the authenticated app shell', async () => {
  const source = await appSource();

  assert.match(source, /v-if="authenticationState === 'checking'"/);
  assert.match(source, /<div v-else-if="authenticationState === 'anonymous'" class="anonymous-shell">/);
  assert.match(source, /<LoginPage\s+@authenticated="handleAuthenticated"/s);
  assert.match(source, /<div v-else class="app-shell">/);
  assert.match(source, /登录状态已失效，请重新登录/);
  assert.match(source, /无权限执行此操作/);
});

test('bootstrap owns the checking-state 401 transition without invalidating its response', async () => {
  const source = await appSource();

  assert.match(
    source,
    /function handleUnauthorized\(\) \{\s*if \(authenticationState\.value === 'checking' \|\| authenticationState\.value === 'anonymous'\) return;/
  );
});

test('navigation uses the exact menu permissions and always keeps legacy modules hidden', async () => {
  const source = await appSource();
  const expectedEntries = [
    ['dashboard', 'menu.dashboard.view'],
    ['recording', 'menu.recording.view'],
    ['scenario', 'menu.scenario.view'],
    ['data', 'menu.data.view'],
    ['execution', 'menu.execution.view'],
    ['report', 'menu.report.view'],
    ['users', 'menu.users.view'],
    ['settings', 'menu.settings.view']
  ];

  for (const [page, permission] of expectedEntries) {
    assert.match(source, new RegExp(`${page}: '${permission.replaceAll('.', '\\.')}'`));
  }
  assert.match(source, /function hasPermission\(key\)/);
  assert.match(source, /!HIDDEN_NAV_KEYS\.has\(item\.key\)/);
  assert.match(source, /hasPermission\(MENU_PERMISSION_MAP\[item\.key\]\)/);
  assert.match(source, /visibleNavItems\.value\[0\]\?\.key/);
  assert.match(source, /new Set\(\['dsl', 'assertion', 'healing'\]\)/);
});

test('authenticated shell renders the real user identity and logs out through the API', async () => {
  const source = await appSource();
  const userChipStart = source.indexOf('<div class="user-chip">');
  const userChipBlock = source.slice(userChipStart, source.indexOf('</div>', userChipStart) + 6);

  assert.match(userChipBlock, /currentUser\?\.username/);
  assert.match(source, /const currentUserInitial = computed/);
  assert.match(userChipBlock, /:title="currentUser\?\.username"/);
  assert.doesNotMatch(userChipBlock, /currentUser\?\.(name|roleName)/);
  assert.match(source, /async function handleLogout/);
  assert.match(source, /await logoutAuthentication\(\)/);
  assert.match(source, /@click="handleLogout"/);
});

test('logout and unauthorized cleanup remove every credential-bearing in-memory draft', async () => {
  const source = await appSource();
  const resetBlock = source.slice(
    source.indexOf('function resetAuthenticatedSelections()'),
    source.indexOf('function enterAnonymousState')
  );

  assert.match(source, /revealedSecrets\.value = \{\}/);
  assert.match(source, /selectedImportFile\.value = null/);
  assert.match(source, /selectedAiNaturalLanguageFile\.value = null/);
  assert.match(source, /selectedAuthStateScript\.value = null/);
  assert.match(source, /dataDrawerDraft\.value = \{\}/);
  assert.match(source, /detailDraft\.value = \{[\s\S]*rawRecordingDraft: ''[\s\S]*\}/);
  assert.match(source, /scriptAssistantDraft\.value = emptyScriptAssistantDraft\(\)/);
  assert.match(source, /systemAiProviderForm\.value\.apiToken = ''/);
  assert.match(source, /aiForm\.value\.aiApiToken = ''/);
  assert.match(source, /aiForm\.value\.naturalLanguageScriptYaml = ''/);
  assert.match(source, /importForm\.value\.rawRecordingDraft = ''/);
  assert.match(source, /datasetImportText\.value = DEFAULT_DATASET_IMPORT_TEXT/);
  assert.match(source, /latestAiTask\.value = null/);
  for (const resetStatement of [
    'recordingLoading.value = false',
    'recordingBusy.value = false',
    'dataBusy.value = false',
    'executionBusy.value = false',
    'reportBusy.value = false',
    'settingsBusy.value = false',
    "recordingError.value = ''",
    "dataError.value = ''",
    "executionError.value = ''",
    "reportError.value = ''",
    'executionLogs.value = []',
    'healingAnalysis.value = null',
    'recordingVideoPlayback.value = {',
    "videoUrl: ''"
  ]) {
    assert.ok(resetBlock.includes(resetStatement), `missing authentication reset: ${resetStatement}`);
  }
  assert.match(source, /manualForm\.value = defaultManualForm\(\)/);
  assert.match(source, /importForm\.value = defaultImportForm\(\)/);
  assert.match(source, /aiForm\.value = defaultAiForm\(\)/);
});

test('authorized pages do not bootstrap data-management APIs without data read permission', async () => {
  const source = await appSource();

  assert.match(source, /const canReadData = computed\(\(\) => hasPermission\('menu\.data\.view'\)\)/);
  assert.match(source, /if \(hasPermission\('menu\.data\.view'\)\) \{\s*recordingRequests\.push\(loadDataCenter\(\)\);\s*\}/s);
  assert.match(source, /async function loadRecordingDataOptions\(\) \{\s*if \(!hasPermission\('menu\.data\.view'\)\) return;\s*await loadDataCenter\(\);\s*\}/s);
  assert.match(source, /if \(page === 'recording' && !selectedRecording\.value\) \{\s*loadRecordingCenter\(\);\s*loadRecordingDataOptions\(\);\s*\}/s);
  assert.match(source, /async function openManualModal\(\)[\s\S]*await loadRecordingDataOptions\(\);[\s\S]*showManualModal\.value = true;/);
  assert.match(source, /async function openImportModal\(\)[\s\S]*await loadRecordingDataOptions\(\);[\s\S]*showImportModal\.value = true;/);
  assert.match(source, /await Promise\.all\(\[loadRecordingDataOptions\(\), loadAiProviderConfig\(\)\]\)/);
  assert.match(source, /:can-read-data="canReadData"/);
});

test('authentication transitions invalidate delayed API and local file responses', async () => {
  const source = await appSource();

  assert.match(source, /invalidateApiSession/);
  assert.match(source, /captureApiSession/);
  assert.match(source, /isApiSessionCurrent/);
  assert.match(source, /function resetAuthenticatedSelections\(\) \{\s*invalidateApiSession\(\);/s);
  assert.match(source, /const sessionGeneration = captureApiSession\(\);[\s\S]*const content = await file\.text\(\);[\s\S]*if \(!isApiSessionCurrent\(sessionGeneration\)\) return;/);
  assert.match(source, /createApiSessionGuard/);
  assert.match(source, /async function loadDataCenter\(\)[\s\S]*const sessionGuard = createApiSessionGuard\(\);[\s\S]*if \(sessionGuard\.shouldIgnore\(error\)\) return;[\s\S]*sessionGuard\.commit\(\(\) => \{\s*dataBusy\.value = false;\s*\}\);/);
  assert.match(source, /async function loadRecordingCenter\(\)[\s\S]*const sessionGuard = createApiSessionGuard\(\);[\s\S]*sessionGuard\.commit\(\(\) => \{[\s\S]*recordingCenter\.value = center;[\s\S]*recordingLoading\.value = false;[\s\S]*\}\);/);
  assert.match(source, /async function submitAiRecording\(\)[\s\S]*const sessionGuard = createApiSessionGuard\(\);[\s\S]*if \(sessionGuard\.shouldIgnore\(error\)\) return;[\s\S]*sessionGuard\.commit\(\(\) => \{\s*recordingBusy\.value = false;\s*\}\);/);
});

test('settings and report actions ignore stale account responses', async () => {
  const source = await appSource();

  for (const functionName of [
    'saveSystemAiProviderConfig',
    'refreshReportCenter',
    'exportSelectedReport'
  ]) {
    assert.match(
      source,
      new RegExp(`async function ${functionName}\\([^)]*\\) \\{\\s*const sessionGuard = createApiSessionGuard\\(\\);`)
    );
  }
  assert.match(source, /async function saveSystemAiProviderConfig\(\)[\s\S]*if \(sessionGuard\.shouldIgnore\(error\)\) return;[\s\S]*sessionGuard\.commit\(\(\) => \{\s*settingsBusy\.value = false;\s*\}\);/);
  assert.match(source, /async function refreshReportCenter\(\)[\s\S]*sessionGuard\.commit\(\(\) => \{[\s\S]*reportMessage\.value =/);
  assert.match(source, /async function exportSelectedReport\(format\)[\s\S]*if \(sessionGuard\.shouldIgnore\(error\)\) return;[\s\S]*sessionGuard\.commit\(\(\) => \{\s*reportBusy\.value = false;\s*\}\);/);
});

test('legacy async editors cannot write results into a later account session', async () => {
  const source = await appSource();
  const guardedFunctions = [
    'openFailureExecutionTask',
    'selectHealingRecord',
    'analyzeHealingFailure',
    'applySelectedHealingSuggestion',
    'autoRepairSelectedHealingRecord',
    'verifySelectedHealingRecord',
    'saveAssertionRule',
    'validateAssertionDraft',
    'selectAssertionRule',
    'inspectAssertionReferences',
    'deleteSelectedAssertion',
    'selectDslScript',
    'formatSelectedDsl',
    'validateSelectedDsl',
    'debugSelectedDsl',
    'saveSelectedDsl',
    'publishSelectedDsl',
    'openDslVersions',
    'selectScenario',
    'createScenarioDraft',
    'saveSelectedScenario',
    'validateSelectedScenario',
    'runSelectedScenario',
    'publishSelectedScenario',
    'openScenarioVersions'
  ];

  for (const functionName of guardedFunctions) {
    assert.match(
      source,
      new RegExp(`async function ${functionName}\\([^)]*\\) \\{\\s*const sessionGuard = createApiSessionGuard\\(\\);`),
      `${functionName} must capture the current API session before awaiting`
    );
  }
});

test('direct data navigation loads authorized recording options for script variables', async () => {
  const source = await appSource();

  assert.match(source, /async function loadDataWorkspace\(\)/);
  assert.match(source, /if \(hasPermission\('menu\.recording\.view'\)\)/);
  assert.match(source, /requests\.push\(loadRecordingCenter\(\)\)/);
  assert.match(source, /await loadDataWorkspace\(\)/);
});

test('all action domains derive authorization through hasPermission', async () => {
  const source = await appSource();
  const actionPermissions = [
    'action.recording.manage',
    'action.scenario.manage',
    'action.data.manage',
    'action.execution.run',
    'action.report.export',
    'action.users.manage',
    'action.settings.manage'
  ];

  for (const permission of actionPermissions) {
    assert.ok(source.includes(`hasPermission('${permission}')`));
  }
  assert.match(source, /function denyUnauthorizedAction/);
  assert.match(source, /function guardScenarioWorkspaceCommand/);
  assert.match(source, /function syncScenarioCommandPermissions/);
  assert.match(source, /command\.disabled = true/);
  assert.match(source, /@click\.capture="guardScenarioWorkspaceCommand"/);
  assert.match(source, /:can-manage="canManageData"/);
  assert.match(source, /:can-manage="canManageUsers"/);
  assert.match(source, /const canRunScenario = computed\(\(\) => hasPermission\('action\.execution\.run'\)\)/);
  assert.match(source, /<button class="btn primary" type="button" :disabled="!canManageRecording" @click="openAiModal">新建 AI 录制<\/button>/);
});
