<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import {
  createScriptVariable,
  deleteScriptVariable,
  fetchScriptVariables,
  preflightScriptVariables,
  updateScriptVariable
} from '../../services/scriptVariableApi.js';
import { buildPaginationPages, paginateItems } from '../../services/recordingPresentation.js';

const props = defineProps({
  recordings: { type: Array, default: () => [] },
  environments: { type: Array, default: () => [] },
  accounts: { type: Array, default: () => [] },
  datasets: { type: Array, default: () => [] },
  environmentVariables: { type: Array, default: () => [] },
  canManage: { type: Boolean, default: false },
  canExecute: { type: Boolean, default: false }
});
const emit = defineEmits(['open-recording', 'execute-recording']);

const activeView = ref('variables');
const variables = ref([]);
const selectedScriptId = ref('');
const selectedEnvironmentId = ref('');
const statusFilter = ref('all');
const keyword = ref('');
const variablePage = ref(1);
const variablePageSize = ref(10);
const busy = ref(false);
const error = ref('');
const message = ref('');
const drawerOpen = ref(false);
const drawerMode = ref('create');
const deleteDialog = ref({ open: false, variable: null });
const preflight = ref(null);
const runtimeValues = ref({});
const draft = ref(emptyDraft());

const selectedRecording = computed(() => (
  props.recordings.find((item) => item.id === selectedScriptId.value) || props.recordings[0] || null
));
const selectedEnvironment = computed(() => (
  props.environments.find((item) => item.value === selectedEnvironmentId.value) || props.environments[0] || null
));
const filteredVariables = computed(() => {
  const query = keyword.value.trim().toLowerCase();
  return variables.value.filter((variable) => {
    const binding = bindingFor(variable, selectedEnvironmentId.value);
    const statusMatched = statusFilter.value === 'all'
      || (statusFilter.value === 'ready' && binding)
      || (statusFilter.value === 'missing' && !binding);
    if (!statusMatched) return false;
    if (!query) return true;
    return [variable.key, variable.displayName, variable.scriptName]
      .some((value) => String(value || '').toLowerCase().includes(query));
  });
});
const variablePagination = computed(() => paginateItems(
  filteredVariables.value,
  variablePage.value,
  variablePageSize.value
));
const paginatedVariables = computed(() => variablePagination.value.items);
const variablePaginationPages = computed(() => buildPaginationPages(
  variablePagination.value.currentPage,
  variablePagination.value.totalPages
));
const requiredCount = computed(() => variables.value.filter((item) => item.required).length);
const matrixCompletion = computed(() => {
  const total = variables.value.length * props.environments.length;
  const completed = variables.value.reduce((sum, variable) => (
    sum + props.environments.filter((environment) => bindingFor(variable, environment.value)).length
  ), 0);
  return { total, completed };
});
const currentBinding = computed(() => bindingFor(
  variables.value.find((item) => item.id === draft.value.id),
  draft.value.environmentId
));
const keyValid = computed(() => /^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$/.test(draft.value.key));

watch(() => props.recordings, initializeSelections, { immediate: true, deep: true });
watch(() => props.environments, initializeSelections, { immediate: true, deep: true });
watch(selectedScriptId, async () => {
  resetExecutionContext();
  resetVariablePage();
  const recording = selectedRecording.value;
  if (recording?.envId && props.environments.some((item) => item.value === recording.envId)) {
    selectedEnvironmentId.value = recording.envId;
  }
  await loadVariables();
});
watch(selectedEnvironmentId, resetExecutionContext);
watch(selectedEnvironmentId, resetVariablePage);
watch([keyword, statusFilter], resetVariablePage);
watch(filteredVariables, () => {
  variablePage.value = variablePagination.value.currentPage;
});

onMounted(loadVariables);

function emptyDraft() {
  return {
    id: '',
    scriptId: '',
    scriptName: '',
    scriptVersion: 'v1',
    key: '',
    displayName: '',
    variableType: 'string',
    required: true,
    sensitive: false,
    status: 'enabled',
    environmentId: '',
    sourceType: 'fixed',
    sourceRef: '',
    sourceField: '',
    sourceValue: ''
  };
}

function initializeSelections() {
  if (!selectedScriptId.value && props.recordings.length) {
    selectedScriptId.value = props.recordings[0].id;
  }
  if (!selectedEnvironmentId.value && props.environments.length) {
    selectedEnvironmentId.value = props.recordings[0]?.envId || props.environments[0].value;
  }
}

function resetExecutionContext() {
  runtimeValues.value = {};
  preflight.value = null;
}

function resetVariablePage() {
  variablePage.value = 1;
}

function setVariablePage(page) {
  variablePage.value = paginateItems(
    filteredVariables.value,
    page,
    variablePageSize.value
  ).currentPage;
}

function bindingFor(variable, environmentId) {
  if (!variable) return null;
  return variable.bindings?.find((item) => item.environmentId === environmentId)
    || variable.bindings?.find((item) => item.environmentId === 'all')
    || null;
}

function sourceLabel(sourceType) {
  return {
    fixed: '固定值',
    environment: '环境变量',
    account: '账号池',
    dataset: '数据集',
    runtime: '执行时输入',
    unbound: '未绑定'
  }[sourceType] || sourceType || '未绑定';
}

function typeLabel(type) {
  return { string: '字符串', number: '数字', boolean: '布尔', secret: '密钥' }[type] || type;
}

async function loadVariables() {
  if (!selectedScriptId.value) {
    variables.value = [];
    return;
  }
  busy.value = true;
  error.value = '';
  try {
    variables.value = await fetchScriptVariables({ scriptId: selectedScriptId.value });
  } catch (loadError) {
    error.value = loadError.message || '加载脚本变量失败。';
  } finally {
    busy.value = false;
  }
}

function switchView(view) {
  if (view === 'preflight' && !props.canManage) return;
  activeView.value = view;
  error.value = '';
  message.value = '';
  if (view === 'preflight') runPreflight();
}

function openCreateDrawer() {
  if (!props.canManage) return;
  const recording = selectedRecording.value;
  drawerMode.value = 'create';
  draft.value = {
    ...emptyDraft(),
    scriptId: recording?.id || '',
    scriptName: recording?.recordingName || '',
    scriptVersion: recording?.scriptVersion || 'v1',
    environmentId: selectedEnvironmentId.value || props.environments[0]?.value || ''
  };
  drawerOpen.value = true;
  error.value = '';
}

function openEditDrawer(variable, environmentId = selectedEnvironmentId.value) {
  if (!props.canManage) return;
  const binding = bindingFor(variable, environmentId) || variable.bindings?.[0] || {};
  drawerMode.value = 'edit';
  draft.value = {
    id: variable.id,
    scriptId: variable.scriptId,
    scriptName: variable.scriptName,
    scriptVersion: variable.scriptVersion,
    key: variable.key,
    displayName: variable.displayName,
    variableType: variable.variableType,
    required: variable.required,
    sensitive: variable.sensitive,
    status: variable.status,
    environmentId: binding.environmentId || environmentId,
    sourceType: binding.sourceType || 'fixed',
    sourceRef: binding.sourceRef || '',
    sourceField: binding.sourceField || '',
    sourceValue: variable.sensitive ? '' : binding.displayValue || ''
  };
  drawerOpen.value = true;
  error.value = '';
}

function closeDrawer() {
  if (!busy.value) drawerOpen.value = false;
}

function resetSourceFields() {
  draft.value.sourceRef = '';
  draft.value.sourceField = '';
  draft.value.sourceValue = '';
  if (draft.value.sourceType === 'runtime') {
    draft.value.sourceRef = draft.value.key;
  }
}

async function saveVariable() {
  if (!props.canManage) return;
  if (!draft.value.scriptId || !draft.value.environmentId) {
    error.value = '请选择关联脚本和作用环境。';
    return;
  }
  if (!keyValid.value) {
    error.value = '变量键只能使用小写字母、数字、下划线和英文句点，并以小写字母开头。';
    return;
  }
  busy.value = true;
  error.value = '';
  try {
    const payload = { ...draft.value };
    if (drawerMode.value === 'edit') {
      await updateScriptVariable(draft.value.id, payload);
    } else {
      await createScriptVariable(payload);
    }
    drawerOpen.value = false;
    message.value = `脚本变量 ${draft.value.key} 已保存。`;
    await loadVariables();
  } catch (saveError) {
    error.value = saveError.message || '保存脚本变量失败。';
  } finally {
    busy.value = false;
  }
}

function askDelete(variable) {
  if (!props.canManage) return;
  deleteDialog.value = { open: true, variable };
}

async function removeVariable() {
  if (!props.canManage) return;
  const variable = deleteDialog.value.variable;
  if (!variable) return;
  busy.value = true;
  error.value = '';
  try {
    await deleteScriptVariable(variable.id);
    deleteDialog.value = { open: false, variable: null };
    message.value = `脚本变量 ${variable.key} 已删除。`;
    await loadVariables();
  } catch (deleteError) {
    error.value = deleteError.message || '删除脚本变量失败。';
  } finally {
    busy.value = false;
  }
}

async function runPreflight() {
  if (!props.canManage) return null;
  if (!selectedScriptId.value || !selectedEnvironmentId.value) return null;
  busy.value = true;
  error.value = '';
  try {
    preflight.value = await preflightScriptVariables({
      scriptId: selectedScriptId.value,
      environmentId: selectedEnvironmentId.value,
      runtimeValues: runtimeValues.value
    });
    message.value = preflight.value.executable
      ? '变量预检通过，可以执行脚本。'
      : `预检发现 ${preflight.value.missingCount} 个必填变量缺失。`;
    return preflight.value;
  } catch (preflightError) {
    error.value = preflightError.message || '执行预检失败。';
    return null;
  } finally {
    busy.value = false;
  }
}

async function executeRecording() {
  if (!props.canExecute) return;
  const result = await runPreflight();
  if (!result?.executable) return;
  emit('execute-recording', {
    recordingId: selectedScriptId.value,
    runtimeValues: { ...runtimeValues.value }
  });
}

function exportVariables() {
  const payload = JSON.stringify({
    scriptId: selectedScriptId.value,
    environmentId: selectedEnvironmentId.value,
    variables: variables.value
  }, null, 2);
  const url = URL.createObjectURL(new Blob([payload], { type: 'application/json;charset=utf-8' }));
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `script-variables-${selectedScriptId.value || 'export'}.json`;
  anchor.click();
  URL.revokeObjectURL(url);
  message.value = '脚本变量配置已导出。';
}

function openRecordingDetail() {
  if (selectedScriptId.value) emit('open-recording', selectedScriptId.value);
}
</script>

<template>
  <div class="script-variables-workspace">
    <div v-if="error" class="notice bad">{{ error }}</div>
    <div v-if="message" class="notice">{{ message }}</div>

    <div class="sv-heading">
      <div>
        <h2>脚本变量</h2>
        <p>统一维护脚本变量定义、环境绑定和执行时取值。</p>
      </div>
      <div class="sv-actions">
        <button class="btn" type="button" :disabled="busy" @click="exportVariables">导出</button>
        <button v-if="canManage" class="btn primary" type="button" :disabled="busy || !selectedRecording" @click="openCreateDrawer">新增变量</button>
      </div>
    </div>

    <div class="sv-context">
      <div>
        <strong>当前关联：{{ selectedRecording?.recordingName || '请选择录制脚本' }} · v1</strong>
        <span>{{ selectedRecording?.appName || '-' }} / {{ selectedEnvironment?.label || '-' }} · {{ variables.length }} 个变量 · 必填 {{ requiredCount }} 个</span>
      </div>
      <button class="btn" type="button" :disabled="!selectedRecording" @click="openRecordingDetail">打开录制详情</button>
    </div>

    <div class="sv-tabs" role="tablist" aria-label="脚本变量视图">
      <button :class="{ active: activeView === 'variables' }" type="button" @click="switchView('variables')">变量管理</button>
      <button :class="{ active: activeView === 'bindings' }" type="button" @click="switchView('bindings')">环境绑定</button>
      <button v-if="canManage" :class="{ active: activeView === 'preflight' }" type="button" @click="switchView('preflight')">执行预检</button>
    </div>

    <div class="sv-filters">
      <label class="search"><span aria-hidden="true">⌕</span><input v-model="keyword" placeholder="搜索变量键、名称或脚本"></label>
      <select v-model="selectedScriptId" aria-label="筛选脚本">
        <option v-for="recording in recordings" :key="recording.id" :value="recording.id">{{ recording.recordingName }} · v1</option>
      </select>
      <select v-model="selectedEnvironmentId" aria-label="筛选环境">
        <option v-for="environment in environments" :key="environment.value" :value="environment.value">{{ environment.label }}</option>
      </select>
      <select v-model="statusFilter" aria-label="筛选状态">
        <option value="all">全部状态</option><option value="ready">可用</option><option value="missing">缺失</option>
      </select>
    </div>

    <div v-if="busy" class="notice">正在处理脚本变量...</div>

    <div v-if="activeView === 'variables'" class="sv-table-wrap">
      <div class="sv-table-caption"><strong>变量列表</strong><span>{{ filteredVariables.length }} 项 · 必填 {{ requiredCount }} 项</span></div>
      <table class="data-table">
        <thead><tr><th>变量</th><th>类型</th><th>数据来源</th><th>环境值</th><th>状态</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="variable in paginatedVariables" :key="variable.id">
            <td><code>{{ variable.key }}</code><small class="sv-subtext">{{ variable.displayName }}</small></td>
            <td>{{ typeLabel(variable.variableType) }}</td>
            <td>{{ sourceLabel(bindingFor(variable, selectedEnvironmentId)?.sourceType) }}</td>
            <td><code>{{ bindingFor(variable, selectedEnvironmentId)?.displayValue || '-' }}</code></td>
            <td><span class="status" :class="bindingFor(variable, selectedEnvironmentId) ? variable.sensitive ? 'warn' : 'ok' : 'bad'">{{ bindingFor(variable, selectedEnvironmentId) ? variable.sensitive ? '敏感' : '可用' : '缺失' }}</span></td>
            <td><div class="row-actions"><button v-if="canManage" class="link" type="button" @click="openEditDrawer(variable)">编辑</button><button v-if="canManage" class="link danger" type="button" @click="askDelete(variable)">删除</button></div></td>
          </tr>
        </tbody>
      </table>
      <div v-if="filteredVariables.length" class="pagination-bar sv-pagination-bar">
        <div class="pagination-meta">
          <strong>共 {{ variablePagination.total }} 条</strong>
          <span>第 {{ variablePagination.startIndex + 1 }}-{{ variablePagination.endIndex }} 条</span>
        </div>
        <label class="page-size">
          <span>每页</span>
          <select v-model.number="variablePageSize" @change="resetVariablePage">
            <option :value="10">10 条</option>
            <option :value="20">20 条</option>
            <option :value="50">50 条</option>
          </select>
        </label>
        <div class="pagination-controls">
          <button class="page-btn" type="button" :disabled="variablePagination.currentPage <= 1" @click="setVariablePage(variablePagination.currentPage - 1)">上一页</button>
          <button v-for="page in variablePaginationPages" :key="page" class="page-btn" :class="{ active: page === variablePagination.currentPage }" type="button" @click="setVariablePage(page)">{{ page }}</button>
          <button class="page-btn" type="button" :disabled="variablePagination.currentPage >= variablePagination.totalPages" @click="setVariablePage(variablePagination.currentPage + 1)">下一页</button>
        </div>
      </div>
      <div v-if="!filteredVariables.length" class="empty-state">当前脚本还没有变量，点击“新增变量”开始配置。</div>
    </div>

    <div v-else-if="activeView === 'bindings'" class="sv-table-wrap">
      <div class="sv-table-caption"><div><strong>环境绑定矩阵</strong><span>同一变量在不同执行环境使用不同数据来源。</span></div><span>绑定完成 {{ matrixCompletion.completed }} / {{ matrixCompletion.total }}</span></div>
      <table class="data-table">
        <thead><tr><th>变量键</th><th v-for="environment in environments" :key="environment.value">{{ environment.label }}</th></tr></thead>
        <tbody>
          <tr v-for="variable in variables" :key="variable.id">
            <td><code>{{ variable.key }}</code></td>
            <td v-for="environment in environments" :key="environment.value">
              <button v-if="canManage && bindingFor(variable, environment.value)" class="sv-binding-button" type="button" @click="openEditDrawer(variable, environment.value)">{{ sourceLabel(bindingFor(variable, environment.value).sourceType) }} / {{ bindingFor(variable, environment.value).displayValue }}</button>
              <button v-else-if="canManage" class="sv-binding-button missing" type="button" @click="openEditDrawer(variable, environment.value)">+ 配置</button>
              <span v-else>{{ bindingFor(variable, environment.value)?.displayValue || '-' }}</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="!variables.length" class="empty-state">暂无变量可绑定。</div>
    </div>

    <div v-else class="sv-preflight">
      <div class="sv-preflight-head">
        <div><strong>执行变量预检</strong><span>{{ selectedRecording?.recordingName || '-' }} / {{ selectedEnvironment?.label || '-' }}</span></div>
        <div class="sv-actions">
          <button v-if="canManage" class="btn" type="button" :disabled="busy" @click="runPreflight">重新预检</button>
          <button v-if="canExecute" class="btn primary" type="button" :disabled="busy || !selectedRecording" @click="executeRecording">执行验证</button>
        </div>
      </div>
      <div class="sv-flow">
        <div :class="{ active: preflight }"><strong>1. 读取定义</strong><span>{{ preflight?.totalCount ?? variables.length }} 个变量</span></div>
        <div :class="{ active: preflight }"><strong>2. 解析绑定</strong><span>环境 {{ selectedEnvironment?.label || '-' }}</span></div>
        <div :class="{ active: preflight?.executable }"><strong>3. 校验必填</strong><span>{{ preflight?.missingCount ? `${preflight.missingCount} 项缺失` : '无缺失项' }}</span></div>
        <div :class="{ active: preflight?.executable }"><strong>4. 生成快照</strong><span>{{ preflight?.executable ? '可执行' : '待处理' }}</span></div>
      </div>
      <table class="data-table">
        <thead><tr><th>变量</th><th>最终来源</th><th>运行值</th><th>结果</th></tr></thead>
        <tbody>
          <tr v-for="item in preflight?.items || []" :key="item.key">
            <td><code>{{ item.key }}</code></td><td>{{ sourceLabel(item.sourceType) }}</td>
            <td><input v-if="item.sourceType === 'runtime'" v-model="runtimeValues[item.key]" class="sv-runtime-input" :type="item.sensitive ? 'password' : 'text'" :autocomplete="item.sensitive ? 'new-password' : 'off'" placeholder="执行时输入"><code v-else>{{ item.resolvedValue || '-' }}</code></td>
            <td><span class="status" :class="item.status === 'resolved' ? 'ok' : 'bad'">{{ item.status === 'resolved' ? '通过' : '缺失' }}</span></td>
          </tr>
        </tbody>
      </table>
      <div v-if="!preflight?.items?.length" class="empty-state">点击“重新预检”检查当前脚本和环境。</div>
    </div>

    <div v-if="drawerOpen && canManage" class="data-form-drawer sv-drawer-shell">
      <form class="data-drawer-panel sv-drawer" @submit.prevent="saveVariable">
        <div class="panel-head compact"><div><h2>{{ drawerMode === 'edit' ? '编辑' : '新增' }}脚本变量</h2><p>变量创建后绑定到指定脚本版本。</p></div><button class="icon-btn" title="关闭" type="button" @click="closeDrawer">×</button></div>
        <div class="data-drawer-body">
          <label class="field span-2"><span>关联脚本</span><select v-model="draft.scriptId" required><option v-for="recording in recordings" :key="recording.id" :value="recording.id">{{ recording.recordingName }} · v1</option></select></label>
          <label class="field"><span>变量键</span><input v-model.trim="draft.key" placeholder="login.username" required><small :class="keyValid ? 'sv-valid' : 'sv-invalid'">小写字母、数字、下划线和英文句点</small></label>
          <label class="field"><span>显示名称</span><input v-model.trim="draft.displayName" placeholder="登录用户名" required></label>
          <label class="field"><span>变量类型</span><select v-model="draft.variableType"><option value="string">字符串</option><option value="number">数字</option><option value="boolean">布尔</option><option value="secret">密钥</option></select></label>
          <label class="field"><span>作用环境</span><select v-model="draft.environmentId"><option v-for="environment in environments" :key="environment.value" :value="environment.value">{{ environment.label }}</option><option value="all">全部环境</option></select></label>
          <label class="check-row"><input v-model="draft.required" type="checkbox">必填变量</label>
          <label class="check-row"><input v-model="draft.sensitive" type="checkbox">敏感值</label>
          <label class="field span-2"><span>数据来源</span><select v-model="draft.sourceType" @change="resetSourceFields"><option value="fixed">固定值</option><option value="environment">环境变量</option><option value="account">账号池</option><option value="dataset">数据集</option><option value="runtime">执行时输入</option></select></label>
          <label v-if="draft.sourceType === 'fixed'" class="field span-2"><span>环境值</span><input v-model="draft.sourceValue" :type="draft.sensitive ? 'password' : 'text'" :placeholder="drawerMode === 'edit' && draft.sensitive ? '留空则保持原值' : '请输入变量值'"></label>
          <label v-else-if="draft.sourceType === 'environment'" class="field span-2"><span>环境变量键</span><select v-model="draft.sourceRef"><option value="">请选择</option><option v-for="item in environmentVariables" :key="item.id" :value="item.key">{{ item.key }}</option></select></label>
          <template v-else-if="draft.sourceType === 'account'">
            <label class="field"><span>账号</span><select v-model="draft.sourceRef"><option value="">请选择</option><option v-for="account in accounts" :key="account.id" :value="account.id">{{ account.username }} / {{ account.role }}</option></select></label>
            <label class="field"><span>账号字段</span><select v-model="draft.sourceField"><option value="username">用户名</option><option value="password">密码</option><option value="role">角色</option><option value="tags">标签</option></select></label>
          </template>
          <template v-else-if="draft.sourceType === 'dataset'">
            <label class="field"><span>数据集</span><select v-model="draft.sourceRef"><option value="">请选择</option><option v-for="dataset in datasets" :key="dataset.id" :value="dataset.id">{{ dataset.name }}</option></select></label>
            <label class="field"><span>数据集字段</span><input v-model.trim="draft.sourceField" placeholder="username"></label>
          </template>
          <div v-else class="notice span-2">执行任务发起时输入 `${{ draft.key }}`，值不会写入脚本原稿。</div>
          <div class="notice span-2">执行时通过运行时上下文注入，不会改写录制中心保存的原始脚本。</div>
        </div>
        <div class="modal-actions"><button class="btn" type="button" @click="closeDrawer">取消</button><button class="btn primary" type="submit" :disabled="busy || !keyValid">保存变量</button></div>
      </form>
    </div>

    <div v-if="deleteDialog.open && canManage" class="modal-backdrop">
      <section class="modal sv-delete-modal" role="dialog" aria-modal="true"><div class="modal-head compact"><div><h2>删除脚本变量</h2><p>删除后，脚本中的同名占位符将无法通过预检。</p></div><button class="icon-btn" title="关闭" type="button" @click="deleteDialog = { open: false, variable: null }">×</button></div><div class="modal-body"><code>{{ deleteDialog.variable?.key }}</code></div><div class="modal-actions"><button class="btn" type="button" @click="deleteDialog = { open: false, variable: null }">取消</button><button v-if="canManage" class="btn danger" type="button" :disabled="busy" @click="removeVariable">确认删除</button></div></section>
    </div>
  </div>
</template>

<style scoped>
.script-variables-workspace { padding: 22px; display: grid; gap: 18px; color: #172033; }
.sv-heading, .sv-context, .sv-table-caption, .sv-preflight-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.sv-heading h2 { margin: 0; font-size: 20px; }
.sv-heading p, .sv-context span, .sv-table-caption span, .sv-preflight-head span { display: block; margin: 5px 0 0; color: #667085; font-size: 13px; }
.sv-actions, .row-actions { display: flex; align-items: center; gap: 8px; }
.sv-context { padding: 14px 16px; border: 1px solid #dce3ee; background: #f8fafc; border-radius: 6px; }
.sv-tabs { display: flex; gap: 24px; border-bottom: 1px solid #dce3ee; }
.sv-tabs button { border: 0; border-bottom: 2px solid transparent; padding: 10px 2px; background: transparent; color: #667085; cursor: pointer; }
.sv-tabs button.active { border-color: #2563eb; color: #1d4ed8; font-weight: 700; }
.sv-filters { display: grid; grid-template-columns: minmax(220px, 1.5fr) repeat(3, minmax(140px, .7fr)); gap: 10px; }
.sv-filters select, .sv-runtime-input { width: 100%; min-width: 0; border: 1px solid #d0d7e2; border-radius: 5px; padding: 9px 10px; background: #fff; color: #172033; }
.sv-table-wrap, .sv-preflight { overflow-x: auto; border: 1px solid #dce3ee; border-radius: 6px; background: #fff; }
.sv-table-caption, .sv-preflight-head { padding: 14px 16px; border-bottom: 1px solid #e7ebf1; }
.sv-pagination-bar { min-width: 0; }
.sv-subtext { display: block; margin-top: 4px; color: #7a8597; }
.sv-binding-button { width: 100%; border: 0; background: transparent; color: #2459b8; text-align: left; cursor: pointer; }
.sv-binding-button.missing { color: #d14343; }
.sv-flow { display: grid; grid-template-columns: repeat(4, 1fr); gap: 1px; background: #e6eaf0; border-bottom: 1px solid #e6eaf0; }
.sv-flow > div { padding: 14px; background: #f7f8fa; color: #8a94a4; }
.sv-flow > div.active { background: #eef7f1; color: #1d6b3d; }
.sv-flow span { display: block; margin-top: 5px; font-size: 12px; }
.sv-drawer { width: min(680px, 92vw); }
.sv-valid { color: #1e7b45; }
.sv-invalid { color: #c63f3f; }
.sv-delete-modal { width: min(480px, 92vw); }
@media (max-width: 900px) {
  .sv-filters { grid-template-columns: 1fr 1fr; }
  .sv-flow { grid-template-columns: 1fr 1fr; }
  .sv-heading, .sv-context { align-items: flex-start; flex-direction: column; }
}
</style>
