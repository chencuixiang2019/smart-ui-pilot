import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const sourcePath = (path) => resolve(currentDir, `../src/${path}`);

test('app renders the modular Vue Flow scenario designer', async () => {
  const source = await readFile(sourcePath('App.vue'), 'utf8');

  assert.match(source, /import ScenarioDesigner from '.\/components\/scenario\/ScenarioDesigner.vue'/);
  assert.match(source, /<ScenarioDesigner/);
  assert.match(source, /@open-recording="switchPage\('recording'\)"/);
  assert.match(source, /@open-data-management="openScenarioAuthManagement"/);
  assert.match(source, /function openScenarioAuthManagement\(\)/);
  assert.match(source, /activeDataTab\.value = 'authStates'/);
});

test('scenario designer exposes canvas, toolbar, scene actions and run logs', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioDesigner.vue'), 'utf8');
  const canvas = await readFile(sourcePath('components/scenario/ScenarioVueFlow.vue'), 'utf8');

  assert.match(source, /import ScenarioVueFlow from '.\/ScenarioVueFlow.vue'/);
  assert.match(source, /<ScenarioVueFlow/);
  assert.match(canvas, /scenario-flow-minimap/);
  assert.match(canvas, /scenario-flow-controls/);
  assert.match(source, /最终路径/);
  assert.match(source, /全轨迹/);
  assert.match(source, /删除场景/);
  assert.match(source, /复制场景/);
  assert.match(source, /场景配置/);
  assert.match(source, /保存场景/);
  assert.match(source, /运行场景/);
  assert.match(source, /ScenarioNodeLibrary/);
  assert.match(source, /ScenarioPropertyPanel/);
  assert.match(source, /ScenarioRunLog/);
  assert.match(source, /copyScenario/);
  assert.match(source, /deleteScenario/);
  assert.match(source, /fetchScenarioRunLogs/);
  assert.match(source, /fetchExecutionEnvironments/);
  assert.match(source, /场景模块/);
  assert.match(source, /执行环境/);
  assert.match(source, /失败时停止/);
  assert.match(source, /失败自动重试/);
  assert.match(source, /详细 Debug 日志/);
  assert.match(source, /初始变量/);
  assert.match(source, /添加变量/);
  assert.match(source, /addInitialVariable/);
  assert.match(source, /removeInitialVariable/);
});

test('scenario designer allows inline renaming from the active scenario tab and title', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioDesigner.vue'), 'utf8');

  assert.match(source, /const renameDraft = ref\(''\)/);
  assert.match(source, /const renamingScenario = ref\(false\)/);
  assert.match(source, /function startScenarioRename\(\)/);
  assert.match(source, /function confirmScenarioRename\(\)/);
  assert.match(source, /function cancelScenarioRename\(\)/);
  assert.match(source, /selectedScenario\.value\.name = nextName/);
  assert.match(source, /syncScenarioList\(selectedScenario\.value\)/);
  assert.match(source, /class="scenario-v2-name-editor"/);
  assert.match(source, /v-model\.trim="renameDraft"/);
  assert.match(source, /@keydown\.enter\.prevent="confirmScenarioRename"/);
  assert.match(source, /@keydown\.esc\.prevent="cancelScenarioRename"/);
  assert.match(source, /@click="startScenarioRename"/);
  assert.match(source, /title="重命名场景"/);
});

test('scenario settings bind one usable authentication state to the whole scenario', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioDesigner.vue'), 'utf8');

  assert.match(source, /fetchAuthStates/);
  assert.match(source, /validateAuthState/);
  assert.match(source, /filterUsableAuthProfiles/);
  assert.match(source, /const matchingAuthProfiles = computed/);
  assert.match(source, /filterUsableAuthProfiles\(/);
  assert.match(source, /authProfileId: selectedScenario\.value\?\.authProfileId \|\| ''/);
  assert.match(source, /v-model="settingsDraft\.authProfileId"/);
  assert.match(source, /登录态前置器/);
  assert.match(source, /角色/);
  assert.match(source, /最近验证/);
  assert.match(source, /验证登录态/);
  assert.match(source, /validated\.status !== 'valid' \|\| validated\.stateAvailable !== true/);
  assert.match(source, /validated\.captureMessage \|\| '登录态验证未通过。'/);
  assert.match(source, /前往数据管理/);
  assert.match(source, /syncAuthProfileForEnvironment/);
  assert.match(source, /settingsDraft\.value\.authProfileId = ''/);
  assert.match(source, /selectedScenario\?\.authProfileName/);
  assert.match(source, /authProfileVersion/);
  assert.match(source, /emit\('open-data-management'\)/);
});

test('scenario run refreshes precondition failure state and logs from the backend', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioDesigner.vue'), 'utf8');

  assert.match(source, /const refreshed = await fetchScenario\(selectedScenario\.value\.id\)/);
  assert.match(source, /applyScenario\(refreshed\)/);
  assert.match(source, /logsOpen\.value = true/);
  assert.match(source, /result\.runStatus === 'failed'/);
  assert.doesNotMatch(source, /等待执行中心调度/);
});

test('scenario center enters the editor through module catalog and module detail', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioDesigner.vue'), 'utf8');
  const catalog = await readFile(sourcePath('components/scenario/ScenarioModuleCatalog.vue'), 'utf8');
  const detail = await readFile(sourcePath('components/scenario/ScenarioModuleDetail.vue'), 'utf8');
  const createModal = await readFile(sourcePath('components/scenario/ScenarioModuleCreateModal.vue'), 'utf8');

  assert.match(source, /import ScenarioModuleCatalog from '.\/ScenarioModuleCatalog.vue'/);
  assert.match(source, /import ScenarioModuleDetail from '.\/ScenarioModuleDetail.vue'/);
  assert.match(source, /viewMode === 'modules'/);
  assert.match(source, /viewMode === 'module-detail'/);
  assert.match(source, /viewMode === 'editor'/);
  assert.match(source, /openModule/);
  assert.match(source, /returnToModules/);
  assert.match(source, /returnToModuleDetail/);
  assert.match(catalog, /查看详情/);
  assert.match(catalog, /添加新模块/);
  assert.match(createModal, /新建模块/);
  assert.match(createModal, /模块名称/);
  assert.match(createModal, /模块描述/);
  assert.match(createModal, /模块颜色/);
  assert.match(detail, /返回列表/);
  assert.match(detail, /资源目录/);
  assert.match(detail, /执行记录/);
  assert.match(detail, /从左侧选择已确认的录制脚本/);
  assert.match(detail, /groupConfirmedRecordings/);
  assert.match(detail, /基于此脚本新建场景/);
  assert.match(detail, /已确认录制脚本/);
  assert.match(source, /:available-recordings="designer\.availableRecordings"/);
  assert.match(source, /buildRecordingScenarioPayload/);
  assert.match(detail, /新建场景/);
  assert.match(detail, /导入脚本用例/);
  assert.match(detail, /\.py,\.js,\.ts,\.json,\.yaml,\.yml/);
  assert.match(detail, /emit\('create-scenario', recording\)/);
  assert.match(detail, /emit\('import-script'/);
  assert.match(detail, /function chooseScriptFile\(\) \{\s*if \(!props\.canManage\) return;\s*scriptInput\.value\?\.click\(\);\s*\}/);
  assert.match(source, /createScenarioModule/);
  assert.match(source, /buildImportedScenarioPayload/);
});

test('scenario module cards delete rows and module detail defaults to the first scenario', async () => {
  const designer = await readFile(sourcePath('components/scenario/ScenarioDesigner.vue'), 'utf8');
  const catalog = await readFile(sourcePath('components/scenario/ScenarioModuleCatalog.vue'), 'utf8');
  const detail = await readFile(sourcePath('components/scenario/ScenarioModuleDetail.vue'), 'utf8');
  const styles = await readFile(sourcePath('assets/main.css'), 'utf8');

  assert.match(catalog, /defineEmits\(\['open-module', 'open-create', 'delete-scenario'\]\)/);
  assert.match(catalog, /class="scenario-module-preview-delete"/);
  assert.match(catalog, /@click\.stop="emit\('delete-scenario', scenario\)"/);
  assert.match(catalog, /删除场景/);
  assert.match(designer, /const defaultModuleScenarioId = ref\(''\)/);
  assert.match(designer, /async function deleteScenarioFromModule\(scenario\)/);
  assert.match(designer, /@delete-scenario="deleteScenarioFromModule"/);
  assert.match(designer, /:initial-scenario-id="defaultModuleScenarioId"/);
  assert.match(detail, /initialScenarioId: \{ type: String, default: '' \}/);
  assert.match(detail, /const selectedScenarioId = ref\(''\)/);
  assert.match(detail, /function syncDefaultScenarioSelection\(\)/);
  assert.match(detail, /selectedScenarioId\.value = props\.initialScenarioId \|\| props\.module\.scenarios\?\.\[0\]\?\.id \|\| ''/);
  assert.match(detail, /const selectedScenario = computed/);
  assert.match(detail, /class="scenario-module-scenario-preview"/);
  assert.match(detail, /@click="emit\('open-scenario', selectedScenario\)"/);
  assert.match(styles, /\.scenario-module-preview-delete/);
  assert.match(styles, /\.scenario-module-scenario-preview/);
});

test('scenario node library contains the six approved draggable node types', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioNodeLibrary.vue'), 'utf8');

  for (const label of ['录制脚本', '条件判断', '等待延迟', '循环执行', '自定义脚本', '结束节点']) {
    assert.match(source, new RegExp(label));
  }
  assert.match(source, /draggable="true"/);
  assert.match(source, /emit\('add-node', item\.type\)/);
  assert.doesNotMatch(source, /defaultName: '开始'/);
});

test('scenario property panel selects eligible recordings and edits every node type', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioPropertyPanel.vue'), 'utf8');
  const moduleDetail = await readFile(sourcePath('components/scenario/ScenarioModuleDetail.vue'), 'utf8');

  assert.match(source, /选择录制脚本/);
  assert.match(source, /availableRecordings/);
  assert.match(source, /recording\.scriptConfirmed/);
  assert.doesNotMatch(source, /recording\.validationStatus === 'passed'/);
  assert.doesNotMatch(moduleDetail, /selectedRecording\.validationStatus !== 'passed'/);
  assert.match(source, /新建录制/);
  assert.match(source, /condition/);
  assert.match(source, /wait/);
  assert.match(source, /loop/);
  assert.match(source, /script/);
  assert.match(source, /end/);
});

test('scenario property panel keeps recording candidates visible and switches nodes to another script', async () => {
  const source = await readFile(sourcePath('components/scenario/ScenarioPropertyPanel.vue'), 'utf8');
  const styles = await readFile(sourcePath('assets/main.css'), 'utf8');

  assert.match(source, /const currentRecordingId = computed/);
  assert.match(source, /const switchableRecordingCount = computed/);
  assert.match(source, /function isCurrentRecording\(recording\)/);
  assert.match(source, /if \(isCurrentRecording\(recording\)\) return;/);
  assert.match(source, /recordingSearch\.value = '';/);
  assert.match(source, /:disabled="isCurrentRecording\(recording\)"/);
  assert.match(source, /:aria-current="isCurrentRecording\(recording\) \? 'true' : undefined"/);
  assert.match(source, /可切换脚本/);
  assert.match(styles, /\.scenario-v2-recording-list\s*\{[\s\S]*min-height:\s*160px;[\s\S]*overflow-x:\s*hidden;/);
  assert.match(styles, /\.scenario-v2-recording-list > button:disabled/);
});

test('scenario workspace boundary separates manage and run permissions for child commands', async () => {
  const source = await readFile(sourcePath('App.vue'), 'utf8');
  const designer = await readFile(sourcePath('components/scenario/ScenarioDesigner.vue'), 'utf8');
  const propertyPanel = await readFile(sourcePath('components/scenario/ScenarioPropertyPanel.vue'), 'utf8');
  const moduleCatalog = await readFile(sourcePath('components/scenario/ScenarioModuleCatalog.vue'), 'utf8');
  const moduleDetail = await readFile(sourcePath('components/scenario/ScenarioModuleDetail.vue'), 'utf8');

  assert.match(source, /const canManageScenario = computed\(\(\) => hasPermission\('action\.scenario\.manage'\)\)/);
  assert.match(source, /const canRunScenario = computed\(\(\) => hasPermission\('action\.execution\.run'\)\)/);
  assert.match(source, /:can-manage="canManageScenario"/);
  assert.match(source, /:can-run="canRunScenario"/);
  assert.match(source, /:can-manage-data="canManageData"/);
  assert.match(source, /:can-read-data="canReadData"/);
  assert.match(source, /function guardScenarioWorkspaceCommand/);
  assert.match(source, /SCENARIO_RUN_COMMAND/);
  assert.match(source, /SCENARIO_MANAGE_COMMAND/);
  assert.match(source, /function syncScenarioCommandPermissions/);
  assert.match(source, /command\.disabled = true/);
  assert.match(source, /@click\.capture="guardScenarioWorkspaceCommand"/);
  assert.match(source, /@submit\.capture="guardScenarioWorkspaceCommand"/);
  assert.match(source, /command\.closest\?\.\('\.scenario-module-add-card, \.scenario-module-create-button, \.scenario-node-handle'\)/);
  assert.match(source, /function guardScenarioWorkspacePointerMutation/);
  assert.match(source, /@pointerdown\.capture="guardScenarioWorkspacePointerMutation"/);
  assert.match(source, /@drop\.capture="guardScenarioWorkspaceMutation"/);

  assert.match(designer, /canManage: \{ type: Boolean, default: false \}/);
  assert.match(designer, /canRun: \{ type: Boolean, default: false \}/);
  assert.match(designer, /canManageData: \{ type: Boolean, default: false \}/);
  assert.match(designer, /canReadData: \{ type: Boolean, default: false \}/);
  assert.match(designer, /if \(!props\.canReadData\) return \[\[\], \[\]\];/);
  assert.doesNotMatch(designer, /fetchExecutionEnvironments\(\)\.catch\(\(\) => fallbackDataCenter\.executionEnvironments\)/);
  assert.doesNotMatch(designer, /fetchAuthStates\(\)\.catch\(\(\) => \[\]\)/);
  assert.match(designer, /function requireManagePermission\(\)/);
  assert.match(designer, /if \(!props\.canRun\) return;/);
  assert.match(designer, /if \(!props\.canManageData\) return;/);
  assert.match(designer, /:disabled="busy \|\| !selectedScenario \|\| !canManage"/);
  assert.match(designer, /:disabled="busy \|\| !selectedScenario \|\| !canRun"/);
  assert.match(designer, /:disabled="!settingsDraft\.authProfileId \|\| authValidationBusy \|\| !canManageData"/);
  assert.match(designer, /<ScenarioNodeLibrary\s+v-if="canManage"/s);
  assert.match(propertyPanel, /canManage: \{ type: Boolean, default: false \}/);
  assert.match(propertyPanel, /if \(!props\.canManage\) return;/);
  assert.match(propertyPanel, /:disabled="!canManage"/);
  assert.match(moduleCatalog, /canManage: \{ type: Boolean, default: false \}/);
  assert.match(moduleCatalog, /v-if="canManage" class="scenario-module-add-card"/);
  assert.match(moduleDetail, /canManage: \{ type: Boolean, default: false \}/);
  assert.match(moduleDetail, /if \(!props\.canManage\) return;/);
});
