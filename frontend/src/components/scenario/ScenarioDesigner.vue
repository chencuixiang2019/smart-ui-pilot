<script setup>
import { computed, nextTick, onMounted, ref } from 'vue';
import {
  createScenarioModule,
  copyScenario,
  createScenario,
  deleteScenario,
  fallbackScenarioDesigner,
  fetchScenario,
  fetchScenarioDesigner,
  fetchScenarioRunLogs,
  runScenario,
  saveScenario,
  validateScenario
} from '../../services/scenarioApi.js';
import {
  createNodeDraft,
  getScenarioDisplayStatus,
  spliceNodeIntoDefaultPath,
  toFlowEdges,
  toFlowNodes,
  toScenarioEdges,
  toScenarioNodes
} from '../../services/scenarioGraph.js';
import {
  fallbackDataCenter,
  fetchAuthStates,
  fetchExecutionEnvironments,
  filterUsableAuthProfiles,
  validateAuthState
} from '../../services/dataApi.js';
import {
  buildImportedScenarioPayload,
  buildRecordingScenarioPayload,
  buildScenarioModules
} from '../../services/scenarioModules.js';
import ScenarioModuleCatalog from './ScenarioModuleCatalog.vue';
import ScenarioModuleCreateModal from './ScenarioModuleCreateModal.vue';
import ScenarioModuleDetail from './ScenarioModuleDetail.vue';
import ScenarioNodeLibrary from './ScenarioNodeLibrary.vue';
import ScenarioPropertyPanel from './ScenarioPropertyPanel.vue';
import ScenarioRunLog from './ScenarioRunLog.vue';
import ScenarioVueFlow from './ScenarioVueFlow.vue';

const props = defineProps({
  canManage: { type: Boolean, default: false },
  canRun: { type: Boolean, default: false },
  canReadData: { type: Boolean, default: false },
  canManageData: { type: Boolean, default: false }
});
const emit = defineEmits(['open-recording', 'open-data-management']);

const designer = ref(fallbackScenarioDesigner);
const viewMode = ref('modules');
const selectedModuleId = ref('automation');
const defaultModuleScenarioId = ref('');
const selectedScenario = ref(null);
const nodes = ref([]);
const edges = ref([]);
const selectedNodeId = ref('');
const pathMode = ref('all');
const zoom = ref(1);
const locked = ref(false);
const propertyOpen = ref(true);
const logsOpen = ref(false);
const dirty = ref(false);
const renameDraft = ref('');
const renamingScenario = ref(false);
const scenarioNameInput = ref(null);
const busy = ref(false);
const loading = ref(true);
const error = ref('');
const message = ref('');
const runLogs = ref([]);
const settingsOpen = ref(false);
const deleteOpen = ref(false);
const moduleCreateOpen = ref(false);
const settingsDraft = ref({});
const availableEnvironments = ref(fallbackDataCenter.executionEnvironments);
const availableAuthProfiles = ref([]);
const authValidationBusy = ref(false);
let variableRowCounter = 0;

const scenarioModules = computed(() => buildScenarioModules(
  designer.value.scenarios || [],
  designer.value.modules
));
const selectedModule = computed(() => scenarioModules.value.find((module) => module.id === selectedModuleId.value)
  || scenarioModules.value[0]);
const selectedNode = computed(() => nodes.value.find((node) => node.id === selectedNodeId.value) || null);
const highlightedNodeIds = computed(() => runLogs.value
  .filter((log) => ['passed', 'running', 'failed'].includes(log.status))
  .map((log) => log.nodeId));
const scenarioStatus = computed(() => {
  return getScenarioDisplayStatus(selectedScenario.value || {});
});
const matchingAuthProfiles = computed(() => filterUsableAuthProfiles(
  availableAuthProfiles.value,
  selectedScenario.value?.appId || 'app_001',
  settingsDraft.value.envId || selectedScenario.value?.envId || 'env_test'
));
const selectedAuthProfile = computed(() => availableAuthProfiles.value.find(
  (profile) => profile.id === selectedScenario.value?.authProfileId
) || null);
const settingsAuthProfile = computed(() => matchingAuthProfiles.value.find(
  (profile) => profile.id === settingsDraft.value.authProfileId
) || null);

function requireManagePermission() {
  if (props.canManage) return true;
  error.value = '无权限修改场景。';
  return false;
}

function applyScenario(scenario) {
  renamingScenario.value = false;
  renameDraft.value = '';
  selectedScenario.value = JSON.parse(JSON.stringify(scenario));
  nodes.value = toFlowNodes(scenario?.nodes || []);
  edges.value = toFlowEdges(scenario?.edges || []);
  runLogs.value = scenario?.runLogs || [];
  zoom.value = Number(scenario?.viewportZoom) || 1;
  selectedNodeId.value = nodes.value.find((node) => node.data?.nodeType === 'recording')?.id || nodes.value[0]?.id || '';
  propertyOpen.value = true;
  dirty.value = false;
  syncScenarioList(scenario);
}

function syncScenarioList(scenario) {
  if (!scenario) return;
  const items = designer.value.scenarios || [];
  const index = items.findIndex((item) => item.id === scenario.id);
  if (index >= 0) items.splice(index, 1, JSON.parse(JSON.stringify(scenario)));
  else items.unshift(JSON.parse(JSON.stringify(scenario)));
}

function startScenarioRename() {
  if (!requireManagePermission()) return;
  if (!selectedScenario.value || busy.value) return;
  error.value = '';
  renameDraft.value = selectedScenario.value.name || '';
  renamingScenario.value = true;
  nextTick(() => {
    scenarioNameInput.value?.focus?.();
    scenarioNameInput.value?.select?.();
  });
}

function confirmScenarioRename() {
  if (!renamingScenario.value || !selectedScenario.value) return;
  const nextName = renameDraft.value.trim();
  if (!nextName) {
    error.value = '场景名称不能为空。';
    cancelScenarioRename();
    return;
  }
  if (nextName !== selectedScenario.value.name) {
    selectedScenario.value.name = nextName;
    syncScenarioList(selectedScenario.value);
    dirty.value = true;
    message.value = '场景名称已修改，请保存场景。';
  }
  renamingScenario.value = false;
}

function cancelScenarioRename() {
  renamingScenario.value = false;
  renameDraft.value = selectedScenario.value?.name || '';
}

async function loadDataOptions() {
  if (!props.canReadData) return [[], []];
  try {
    return await Promise.all([
      fetchExecutionEnvironments(),
      fetchAuthStates()
    ]);
  } catch (cause) {
    if (cause?.status === 401 || cause?.status === 403) throw cause;
    return [fallbackDataCenter.executionEnvironments, []];
  }
}

async function loadDesigner() {
  loading.value = true;
  error.value = '';
  try {
    const [scenarioDesigner, [environments, authProfiles]] = await Promise.all([
      fetchScenarioDesigner(),
      loadDataOptions()
    ]);
    designer.value = scenarioDesigner;
    availableEnvironments.value = environments || [];
    availableAuthProfiles.value = authProfiles || [];
  } catch (cause) {
    error.value = cause.message || '加载场景编排失败。';
  } finally {
    loading.value = false;
  }
}

async function selectScenario(item) {
  if (!item || busy.value) return;
  busy.value = true;
  error.value = '';
  try {
    selectedModuleId.value = item.moduleId || selectedModuleId.value || 'automation';
    applyScenario(await fetchScenario(item.id));
    viewMode.value = 'editor';
  } catch (cause) {
    error.value = cause.message || '打开场景失败。';
  } finally {
    busy.value = false;
  }
}

function currentPayload() {
  return {
    name: selectedScenario.value.name,
    description: selectedScenario.value.description || '',
    moduleId: selectedScenario.value.moduleId || 'automation',
    appId: selectedScenario.value.appId || 'app_001',
    envId: selectedScenario.value.envId || 'env_test',
    authProfileId: selectedScenario.value.authProfileId || '',
    viewportX: 0,
    viewportY: 0,
    viewportZoom: zoom.value,
    defaultTimeoutMs: selectedScenario.value.defaultTimeoutMs || 30000,
    failureStrategy: selectedScenario.value.failureStrategy || 'stop',
    retryOnFailure: selectedScenario.value.retryOnFailure === true,
    debugLogging: selectedScenario.value.debugLogging === true,
    initialVariables: selectedScenario.value.initialVariables || {},
    recordVideo: selectedScenario.value.recordVideo !== false,
    captureFinalScreenshot: selectedScenario.value.captureFinalScreenshot !== false,
    nodes: toScenarioNodes(nodes.value),
    edges: toScenarioEdges(edges.value)
  };
}

async function saveCurrent(silent = false) {
  if (!requireManagePermission()) return null;
  if (!selectedScenario.value) return null;
  busy.value = true;
  error.value = '';
  if (!silent) message.value = '';
  try {
    const saved = await saveScenario(selectedScenario.value.id, currentPayload());
    applyScenario(saved);
    if (!silent) message.value = '场景节点、连线和配置已保存。';
    return saved;
  } catch (cause) {
    error.value = cause.message || '保存场景失败，画布内容仍保留在本地。';
    return null;
  } finally {
    busy.value = false;
  }
}

async function validateCurrent() {
  if (!requireManagePermission()) return;
  if (!selectedScenario.value) return;
  if (dirty.value && !await saveCurrent(true)) return;
  busy.value = true;
  error.value = '';
  message.value = '';
  try {
    const result = await validateScenario(selectedScenario.value.id);
    applyScenario(result);
    if (result.validationStatus === 'passed') message.value = '场景校验通过，可以运行。';
    else error.value = result.validationSummary || '场景校验未通过。';
  } catch (cause) {
    error.value = cause.message || '场景校验失败。';
  } finally {
    busy.value = false;
  }
}

async function runCurrent() {
  if (!props.canRun) return;
  if (!selectedScenario.value) return;
  if (dirty.value && !props.canManage) {
    error.value = '当前场景有未保存修改，请由场景管理员保存后再运行。';
    return;
  }
  if (dirty.value && !await saveCurrent(true)) return;
  busy.value = true;
  error.value = '';
  message.value = '';
  try {
    const result = await runScenario(selectedScenario.value.id, { envId: selectedScenario.value.envId, datasetId: 'loginData' });
    applyScenario(result);
    runLogs.value = result.runLogs?.length ? result.runLogs : await fetchScenarioRunLogs(result.id);
    logsOpen.value = true;
    pathMode.value = 'final';
    message.value = result.runStatus === 'failed'
      ? `执行任务 ${result.executionTaskId} 执行失败，请查看节点日志。`
      : `执行任务 ${result.executionTaskId} 执行完成，结果已同步到执行中心。`;
  } catch (cause) {
    let runError = cause.message || '运行场景失败，请先处理校验问题。';
    try {
      const refreshed = await fetchScenario(selectedScenario.value.id);
      applyScenario(refreshed);
      logsOpen.value = true;
      if (refreshed.validationErrors?.length) {
        runError = `场景校验未通过：${refreshed.validationErrors.join('；')}`;
      }
    } catch (refreshError) {
      // Preserve the original run error when the follow-up refresh also fails.
    }
    error.value = runError;
  } finally {
    busy.value = false;
  }
}

async function createDraft(sourceRecording = null) {
  if (!requireManagePermission()) return;
  busy.value = true;
  error.value = '';
  try {
    const moduleScenarioCount = selectedModule.value?.scenarioCount || 0;
    const payload = sourceRecording
      ? buildRecordingScenarioPayload(sourceRecording, selectedModuleId.value)
      : {
          name: `新建场景 ${moduleScenarioCount + 1}`,
          description: '新的录制任务编排场景',
          moduleId: selectedModuleId.value || 'automation',
          appId: 'app_001',
          envId: 'env_test'
        };
    const scenario = await createScenario(payload);
    applyScenario(scenario);
    if (sourceRecording) selectedNodeId.value = 'node_recording';
    viewMode.value = 'editor';
    message.value = sourceRecording
      ? `已基于录制脚本“${sourceRecording.name || sourceRecording.recordingName}”创建场景。`
      : '新场景草稿已创建。';
  } catch (cause) {
    error.value = cause.message || '创建场景失败。';
  } finally {
    busy.value = false;
  }
}

async function createModule(input) {
  if (!requireManagePermission()) return;
  if (busy.value) return;
  busy.value = true;
  error.value = '';
  message.value = '';
  try {
    const module = await createScenarioModule(input);
    designer.value = {
      ...designer.value,
      modules: [...(designer.value.modules || []), module]
    };
    selectedModuleId.value = module.id;
    moduleCreateOpen.value = false;
    message.value = `模块“${module.label}”已创建。`;
  } catch (cause) {
    error.value = cause.message || '创建模块失败。';
  } finally {
    busy.value = false;
  }
}

async function importScriptCase(file) {
  if (!requireManagePermission()) return;
  if (!file || busy.value) return;
  busy.value = true;
  error.value = '';
  message.value = '';
  try {
    if (file.size > 2 * 1024 * 1024) {
      throw new Error('脚本文件不能超过 2 MB。');
    }
    const payload = buildImportedScenarioPayload({
      fileName: file.name,
      content: await file.text(),
      moduleId: selectedModuleId.value || 'automation'
    });
    const scenario = await createScenario(payload);
    applyScenario(scenario);
    selectedNodeId.value = 'node_imported_script';
    viewMode.value = 'editor';
    message.value = `脚本用例 ${file.name} 已导入。`;
  } catch (cause) {
    error.value = cause.message || '导入脚本用例失败。';
  } finally {
    busy.value = false;
  }
}

async function copyCurrent() {
  if (!requireManagePermission()) return;
  if (!selectedScenario.value) return;
  busy.value = true;
  error.value = '';
  try {
    applyScenario(await copyScenario(selectedScenario.value.id));
    message.value = '场景副本已创建，请修改后保存。';
  } catch (cause) {
    error.value = cause.message || '复制场景失败。';
  } finally {
    busy.value = false;
  }
}

async function confirmDelete() {
  if (!requireManagePermission()) return;
  if (!selectedScenario.value) return;
  busy.value = true;
  try {
    const summary = await deleteScenario(selectedScenario.value.id);
    designer.value = { ...designer.value, ...summary };
    deleteOpen.value = false;
    clearEditor();
    viewMode.value = 'module-detail';
    message.value = '场景已删除。';
  } catch (cause) {
    error.value = cause.message || '删除场景失败。';
  } finally {
    busy.value = false;
  }
}

async function deleteScenarioFromModule(scenario) {
  if (!requireManagePermission()) return;
  if (!scenario?.id || busy.value) return;
  busy.value = true;
  error.value = '';
  message.value = '';
  try {
    const summary = await deleteScenario(scenario.id);
    designer.value = { ...designer.value, ...summary };
    if (selectedScenario.value?.id === scenario.id) clearEditor();
    if (defaultModuleScenarioId.value === scenario.id) defaultModuleScenarioId.value = '';
    message.value = `场景“${scenario.name || scenario.id}”已删除。`;
  } catch (cause) {
    error.value = cause.message || '删除场景失败。';
  } finally {
    busy.value = false;
  }
}

function openModule(moduleId, scenarioId = '') {
  selectedModuleId.value = moduleId;
  const module = scenarioModules.value.find((item) => item.id === moduleId);
  defaultModuleScenarioId.value = scenarioId || module?.scenarios?.[0]?.id || '';
  message.value = '';
  error.value = '';
  viewMode.value = 'module-detail';
}

function openCreateEntry() {
  if (!requireManagePermission()) return;
  error.value = '';
  message.value = '';
  moduleCreateOpen.value = true;
}

function returnToModules() {
  message.value = '';
  error.value = '';
  defaultModuleScenarioId.value = '';
  viewMode.value = 'modules';
}

async function returnToModuleDetail() {
  if (busy.value) return;
  if (dirty.value && !await saveCurrent(true)) return;
  selectedModuleId.value = selectedScenario.value?.moduleId || selectedModuleId.value || 'automation';
  const module = scenarioModules.value.find((item) => item.id === selectedModuleId.value);
  defaultModuleScenarioId.value = module?.scenarios?.[0]?.id || '';
  clearEditor();
  message.value = '';
  viewMode.value = 'module-detail';
}

function clearEditor() {
  renamingScenario.value = false;
  renameDraft.value = '';
  selectedScenario.value = null;
  nodes.value = [];
  edges.value = [];
  runLogs.value = [];
  selectedNodeId.value = '';
  dirty.value = false;
}

function updateNodes(value) {
  if (!requireManagePermission()) return;
  nodes.value = value;
  dirty.value = true;
}

function updateNode(value) {
  if (!requireManagePermission()) return;
  nodes.value = nodes.value.map((node) => node.id === value.id ? value : node);
  dirty.value = true;
}

function selectNode(id) {
  selectedNodeId.value = id;
  if (id) propertyOpen.value = true;
}

function addNode(type, position) {
  if (!requireManagePermission()) return;
  const draft = createNodeDraft(type, position, nodes.value.filter((node) => node.data?.nodeType === type).length + 1);
  const flowNode = toFlowNodes([draft])[0];
  if (type !== 'end' && selectedNode.value) {
    const inserted = spliceNodeIntoDefaultPath(
      edges.value,
      selectedNode.value.id,
      flowNode.id,
      `edge_${flowNode.id}_${Date.now()}`
    );
    if (inserted.spliced) edges.value = inserted.edges;
  }
  nodes.value = [...nodes.value, flowNode];
  selectedNodeId.value = flowNode.id;
  propertyOpen.value = true;
  dirty.value = true;
}

function addLibraryNode(type) {
  if (!requireManagePermission()) return;
  const anchor = selectedNode.value || nodes.value[nodes.value.length - 1];
  addNode(type, {
    x: Math.max(40, Number(anchor?.position?.x || 80) + 300),
    y: Math.max(40, Number(anchor?.position?.y || 80))
  });
}

function addConnection(connection) {
  if (!requireManagePermission()) return;
  const source = nodes.value.find((node) => node.id === connection.source);
  const expression = source?.data?.config?.expression || '';
  const labels = { true: '满足', false: '不满足', loop: '循环', done: '结束', default: '继续' };
  const newEdge = {
    id: `edge_${Date.now()}`,
    source: connection.source,
    sourceHandle: connection.sourceHandle || 'default',
    target: connection.target,
    targetHandle: connection.targetHandle || 'input',
    label: labels[connection.sourceHandle] || '继续',
    type: 'smoothstep',
    data: {
      conditionExpression: connection.sourceHandle === 'false' && expression ? `!(${expression})` : expression,
      status: 'idle'
    }
  };
  edges.value = [
    ...edges.value.filter((edge) => !(edge.source === newEdge.source && edge.sourceHandle === newEdge.sourceHandle)),
    newEdge
  ];
  dirty.value = true;
}

function deleteNode(id) {
  if (!requireManagePermission()) return;
  const node = nodes.value.find((item) => item.id === id);
  if (!node || node.data?.nodeType === 'start') return;
  nodes.value = nodes.value.filter((item) => item.id !== id);
  edges.value = edges.value.filter((edge) => edge.source !== id && edge.target !== id);
  selectedNodeId.value = '';
  dirty.value = true;
}

function openSettings() {
  if (!requireManagePermission()) return;
  settingsDraft.value = {
    moduleId: selectedScenario.value?.moduleId || 'automation',
    description: selectedScenario.value?.description || '',
    envId: selectedScenario.value?.envId || 'env_test',
    authProfileId: selectedScenario.value?.authProfileId || '',
    defaultTimeoutMs: selectedScenario.value?.defaultTimeoutMs || 30000,
    failureStrategy: selectedScenario.value?.failureStrategy || 'stop',
    retryOnFailure: selectedScenario.value?.retryOnFailure === true,
    debugLogging: selectedScenario.value?.debugLogging === true,
    initialVariables: Object.entries(selectedScenario.value?.initialVariables || {}).map(([name, value]) => ({
      id: `variable_${++variableRowCounter}`,
      name,
      value
    }))
  };
  settingsOpen.value = true;
}

function syncAuthProfileForEnvironment() {
  if (!settingsDraft.value.authProfileId) return;
  const remainsUsable = filterUsableAuthProfiles(
    availableAuthProfiles.value,
    selectedScenario.value?.appId || 'app_001',
    settingsDraft.value.envId || ''
  ).some((profile) => profile.id === settingsDraft.value.authProfileId);
  if (!remainsUsable) settingsDraft.value.authProfileId = '';
}

async function validateSelectedAuthProfile() {
  if (!props.canManageData) return;
  const profileId = settingsDraft.value.authProfileId;
  if (!profileId || authValidationBusy.value) return;
  authValidationBusy.value = true;
  error.value = '';
  message.value = '';
  try {
    const validated = await validateAuthState(profileId);
    const index = availableAuthProfiles.value.findIndex((profile) => profile.id === validated.id);
    if (index >= 0) availableAuthProfiles.value.splice(index, 1, validated);
    else availableAuthProfiles.value.unshift(validated);
    syncAuthProfileForEnvironment();
    if (validated.status !== 'valid' || validated.stateAvailable !== true) {
      error.value = validated.captureMessage || '登录态验证未通过。';
      return;
    }
    message.value = `登录态“${validated.name}”验证通过。`;
  } catch (cause) {
    error.value = cause.message || '登录态验证失败。';
  } finally {
    authValidationBusy.value = false;
  }
}

function openAuthStateManagement() {
  settingsOpen.value = false;
  emit('open-data-management');
}

function applySettings() {
  if (!requireManagePermission()) return;
  const initialVariables = Object.fromEntries(settingsDraft.value.initialVariables
    .filter((item) => item.name.trim())
    .map((item) => [item.name.trim(), item.value]));
  selectedScenario.value = {
    ...selectedScenario.value,
    ...settingsDraft.value,
    defaultTimeoutMs: Math.max(1000, Number(settingsDraft.value.defaultTimeoutMs) || 30000),
    initialVariables
  };
  settingsOpen.value = false;
  dirty.value = true;
}

function addInitialVariable() {
  if (!requireManagePermission()) return;
  settingsDraft.value.initialVariables.push({
    id: `variable_${++variableRowCounter}`,
    name: '',
    value: ''
  });
}

function removeInitialVariable(index) {
  if (!requireManagePermission()) return;
  settingsDraft.value.initialVariables.splice(index, 1);
}

onMounted(loadDesigner);
</script>

<template>
  <section v-if="viewMode === 'modules'" class="scenario-directory-page">
    <div v-if="loading" class="scenario-v2-notice">正在加载场景模块...</div>
    <div v-if="error" class="scenario-v2-notice bad">{{ error }}</div>
    <div v-if="message" class="scenario-v2-notice ok">{{ message }}</div>
    <ScenarioModuleCatalog
      :can-manage="canManage"
      :modules="scenarioModules"
      @delete-scenario="deleteScenarioFromModule"
      @open-create="openCreateEntry"
      @open-module="openModule"
    />
  </section>

  <section v-else-if="viewMode === 'module-detail'" class="scenario-directory-page">
    <div v-if="error" class="scenario-v2-notice bad">{{ error }}</div>
    <div v-if="message" class="scenario-v2-notice ok">{{ message }}</div>
    <ScenarioModuleDetail
      v-if="selectedModule"
      :available-recordings="designer.availableRecordings"
      :busy="busy"
      :can-manage="canManage"
      :initial-scenario-id="defaultModuleScenarioId"
      :module="selectedModule"
      @back="returnToModules"
      @create-scenario="createDraft"
      @delete-scenario="deleteScenarioFromModule"
      @import-script="importScriptCase"
      @open-recording="emit('open-recording')"
      @open-scenario="selectScenario"
    />
  </section>

  <section v-else-if="viewMode === 'editor'" class="scenario-designer-v2">
    <div class="scenario-v2-tabs">
      <button class="scenario-v2-back-tab" type="button" title="返回资源目录" :disabled="busy" @click="returnToModuleDetail">‹ 返回资源目录</button>
      <div
        v-if="selectedScenario"
        class="active scenario-v2-tab-name"
        role="button"
        tabindex="0"
        title="重命名场景"
        @click="startScenarioRename"
        @keydown.enter.prevent="startScenarioRename"
      >
        <span>⌘</span>
        <input
          v-if="renamingScenario"
          ref="scenarioNameInput"
          v-model.trim="renameDraft"
          class="scenario-v2-name-editor"
          type="text"
          @blur="confirmScenarioRename"
          @click.stop
          @keydown.enter.prevent="confirmScenarioRename"
          @keydown.esc.prevent="cancelScenarioRename"
        >
        <strong v-else>{{ selectedScenario.name }}</strong>
        <i v-if="dirty"></i>
      </div>
      <button class="scenario-v2-add-tab" type="button" title="新建场景" :disabled="busy || !canManage" @click="createDraft">+</button>
    </div>

    <header class="scenario-v2-toolbar">
      <div class="scenario-v2-title">
        <span class="scenario-v2-title-icon">⌘</span>
        <strong title="重命名场景" @click="startScenarioRename">{{ selectedScenario?.name || '场景编排' }}</strong>
        <span class="scenario-v2-status">{{ scenarioStatus }}</span>
        <small>{{ nodes.length }} 节点</small>
        <span
          v-if="selectedScenario?.authProfileId"
          class="scenario-v2-auth-badge"
          :title="selectedScenario?.authPreconditionMessage || '运行前验证登录态'"
        >
          登录态 {{ selectedScenario?.authProfileName || selectedAuthProfile?.name || selectedScenario.authProfileId }}
          · v{{ selectedScenario?.authProfileVersion || selectedAuthProfile?.version || '-' }}
        </span>
      </div>
      <div class="scenario-v2-path-switch">
        <button :class="{ active: pathMode === 'final' }" type="button" @click="pathMode = 'final'">最终路径</button>
        <button :class="{ active: pathMode === 'all' }" type="button" @click="pathMode = 'all'">全轨迹</button>
      </div>
      <div class="scenario-v2-actions">
        <button class="danger" type="button" :disabled="busy || !selectedScenario || !canManage" @click="deleteOpen = true">× 删除场景</button>
        <button type="button" :disabled="busy || !selectedScenario || !canManage" @click="copyCurrent">▣ 复制场景</button>
        <button type="button" :disabled="busy || !selectedScenario || !canManage" @click="openSettings">⚙ 场景配置</button>
        <button type="button" :disabled="busy || !selectedScenario || !canManage" @click="validateCurrent">✓ 校验</button>
        <button type="button" :disabled="busy || !selectedScenario || !canManage" @click="saveCurrent(false)">▤ 保存场景</button>
        <button class="primary" type="button" :disabled="busy || !selectedScenario || !canRun" @click="runCurrent">▶ 运行场景</button>
      </div>
    </header>

    <div v-if="loading" class="scenario-v2-notice">正在加载场景编排...</div>
    <div v-if="error" class="scenario-v2-notice bad">{{ error }}</div>
    <div v-if="message" class="scenario-v2-notice ok">{{ message }}</div>

    <div class="scenario-v2-workspace" :class="{ 'property-closed': !propertyOpen }">
      <ScenarioNodeLibrary v-if="canManage" :items="designer.nodeLibrary" @add-node="addLibraryNode" />
      <main class="scenario-v2-canvas-shell">
        <ScenarioVueFlow
          :key="selectedScenario?.id || 'scenario-empty'"
          :edges="edges"
          :highlighted-node-ids="highlightedNodeIds"
          :locked="locked || !canManage"
          :nodes="nodes"
          :path-mode="pathMode"
          :selected-node-id="selectedNodeId"
          :zoom="zoom"
          @connect="addConnection"
          @drop-node="addNode"
          @select-node="selectNode"
          @toggle-lock="locked = !locked"
          @update:nodes="updateNodes"
          @update:zoom="zoom = $event"
        />
      </main>
      <ScenarioPropertyPanel
        v-if="propertyOpen"
        :available-recordings="designer.availableRecordings"
        :can-manage="canManage"
        :node="selectedNode"
        :run-logs="runLogs"
        @close="propertyOpen = false"
        @delete-node="deleteNode"
        @open-recording="emit('open-recording')"
        @update-node="updateNode"
      />
    </div>

    <ScenarioRunLog
      :logs="runLogs"
      :open="logsOpen"
      @select-node="selectNode"
      @toggle="logsOpen = !logsOpen"
    />

    <div v-if="settingsOpen && canManage" class="scenario-v2-modal-backdrop" @click.self="settingsOpen = false">
      <form class="scenario-v2-modal scenario-v2-settings-modal" @submit.prevent="applySettings">
        <header>
          <div class="scenario-v2-settings-title"><span aria-hidden="true">⚙</span><strong>场景配置</strong></div>
          <button type="button" aria-label="关闭场景配置" title="关闭" @click="settingsOpen = false">×</button>
        </header>
        <div class="scenario-v2-modal-body scenario-v2-settings-body">
          <label class="scenario-v2-settings-field">
            <span class="scenario-v2-settings-label"><i aria-hidden="true">□</i>场景模块</span>
            <select v-model="settingsDraft.moduleId">
              <option v-for="module in scenarioModules" :key="module.value" :value="module.value">{{ module.label }}</option>
            </select>
            <small>选择该场景归属的模块，树形展示模块及文件夹结构</small>
          </label>

          <label class="scenario-v2-settings-field">
            <span class="scenario-v2-settings-label"><i aria-hidden="true">▤</i>场景描述</span>
            <textarea v-model="settingsDraft.description" placeholder="描述该场景的测试目标和覆盖范围..."></textarea>
          </label>

          <label class="scenario-v2-settings-field">
            <span class="scenario-v2-settings-label"><i aria-hidden="true">◎</i>执行环境</span>
            <select v-model="settingsDraft.envId" @change="syncAuthProfileForEnvironment">
              <option value="">选择执行环境（可选）</option>
              <option v-for="environment in availableEnvironments" :key="environment.id" :value="environment.id">
                {{ environment.label }} · {{ environment.baseUrl }}
              </option>
            </select>
            <small>选择环境后，场景中的接口请求将使用该环境的 Base URL 和环境变量</small>
          </label>

          <section class="scenario-v2-settings-section scenario-v2-auth-section">
            <h3><i aria-hidden="true">◇</i>登录态前置器 <small>运行前验证一次，并由整个场景统一使用</small></h3>
            <select v-model="settingsDraft.authProfileId" aria-label="登录态前置器">
              <option value="">不使用登录态</option>
              <option v-for="profile in matchingAuthProfiles" :key="profile.id" :value="profile.id">
                {{ profile.name }} · {{ profile.role || '未设置角色' }} · v{{ profile.version }}
              </option>
            </select>
            <div v-if="settingsAuthProfile" class="scenario-v2-auth-profile">
              <div><span>状态</span><strong>有效</strong></div>
              <div><span>角色</span><strong>{{ settingsAuthProfile.role || '-' }}</strong></div>
              <div><span>版本</span><strong>v{{ settingsAuthProfile.version }}</strong></div>
              <div><span>最近验证</span><strong>{{ settingsAuthProfile.lastValidatedAt || '尚未验证' }}</strong></div>
            </div>
            <p v-else-if="!matchingAuthProfiles.length" class="scenario-v2-auth-empty">
              当前应用和执行环境下没有可用登录态。
            </p>
            <div class="scenario-v2-auth-actions">
              <button
                type="button"
                :disabled="!settingsDraft.authProfileId || authValidationBusy || !canManageData"
                @click="validateSelectedAuthProfile"
              >{{ authValidationBusy ? '验证中...' : '验证登录态' }}</button>
              <button type="button" @click="openAuthStateManagement">前往数据管理</button>
            </div>
          </section>

          <label class="scenario-v2-settings-field">
            <span class="scenario-v2-settings-label"><i aria-hidden="true">◷</i>超时设置</span>
            <span class="scenario-v2-timeout-input">
              <input v-model.number="settingsDraft.defaultTimeoutMs" min="1000" step="1000" type="number">
              <em>ms</em>
            </span>
            <small>单个节点的最大执行时间，超时将标记为失败</small>
          </label>

          <section class="scenario-v2-settings-section">
            <h3><i aria-hidden="true">↕</i>执行选项</h3>
            <div class="scenario-v2-execution-options">
              <label>
                <span><strong>失败时停止</strong><small>某个节点执行失败后立即终止场景</small></span>
                <input v-model="settingsDraft.failureStrategy" false-value="continue" true-value="stop" type="checkbox">
                <i class="scenario-v2-toggle-control" aria-hidden="true"></i>
              </label>
              <label>
                <span><strong>失败自动重试</strong><small>节点执行失败后自动重试指定次数</small></span>
                <input v-model="settingsDraft.retryOnFailure" type="checkbox">
                <i class="scenario-v2-toggle-control" aria-hidden="true"></i>
              </label>
              <label>
                <span><strong>详细 Debug 日志</strong><small>执行日志中显示请求/响应等详细调试信息</small></span>
                <input v-model="settingsDraft.debugLogging" type="checkbox">
                <i class="scenario-v2-toggle-control" aria-hidden="true"></i>
              </label>
            </div>
          </section>

          <section class="scenario-v2-settings-section scenario-v2-variable-section">
            <h3><i aria-hidden="true">⌘</i>初始变量 <small>场景执行前预设的变量，节点中可通过 ${变量名} 引用</small></h3>
            <div v-if="settingsDraft.initialVariables.length" class="scenario-v2-variable-list">
              <div v-for="(variable, index) in settingsDraft.initialVariables" :key="variable.id" class="scenario-v2-variable-row">
                <input v-model="variable.name" aria-label="变量名称" placeholder="变量名称">
                <input v-model="variable.value" aria-label="变量值" placeholder="变量值">
                <button type="button" aria-label="删除变量" title="删除变量" @click="removeInitialVariable(index)">×</button>
              </div>
            </div>
            <button class="scenario-v2-add-variable" type="button" @click="addInitialVariable"><span aria-hidden="true">＋</span>添加变量</button>
          </section>
        </div>
        <footer><button type="button" @click="settingsOpen = false">取消</button><button class="primary" type="submit">确认</button></footer>
      </form>
    </div>

    <div v-if="deleteOpen && canManage" class="scenario-v2-modal-backdrop" @click.self="deleteOpen = false">
      <section class="scenario-v2-modal compact">
        <header><div><strong>删除场景</strong><span>该操作不会删除录制中心的原始任务</span></div><button type="button" @click="deleteOpen = false">×</button></header>
        <div class="scenario-v2-delete-confirm"><strong>{{ selectedScenario?.name }}</strong><span>删除后场景节点、连线和版本引用将不可恢复。</span></div>
        <footer><button type="button" @click="deleteOpen = false">取消</button><button class="danger" type="button" :disabled="busy" @click="confirmDelete">确认删除</button></footer>
      </section>
    </div>
  </section>

  <ScenarioModuleCreateModal
    :busy="busy"
    :open="moduleCreateOpen && canManage"
    @close="moduleCreateOpen = false"
    @submit="createModule"
  />
</template>
