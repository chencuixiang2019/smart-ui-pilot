<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { groupConfirmedRecordings } from '../../services/scenarioModules.js';

const props = defineProps({
  module: {
    type: Object,
    required: true
  },
  availableRecordings: {
    type: Array,
    default: () => []
  },
  busy: Boolean,
  canManage: { type: Boolean, default: false },
  initialScenarioId: { type: String, default: '' }
});

const emit = defineEmits(['back', 'create-scenario', 'delete-scenario', 'import-script', 'open-scenario', 'open-recording']);
const activeTab = ref('resources');
const searchText = ref('');
const selectedScenarioId = ref('');
const selectedRecordingId = ref('');
const collapsedSystems = ref({});
const addMenuOpen = ref(false);
const addMenuRoot = ref(null);
const scriptInput = ref(null);

const recordingGroups = computed(() => groupConfirmedRecordings(props.availableRecordings, searchText.value));
const confirmedRecordingCount = computed(() => groupConfirmedRecordings(props.availableRecordings)
  .reduce((total, group) => total + group.recordings.length, 0));
const selectedRecording = computed(() => props.availableRecordings.find((recording) => {
  return recording.id === selectedRecordingId.value && recording.scriptConfirmed;
}) || null);
const selectedScenario = computed(() => {
  return (props.module.scenarios || []).find((scenario) => scenario.id === selectedScenarioId.value)
    || props.module.scenarios?.[0]
    || null;
});

const executionRecords = computed(() => {
  const keyword = searchText.value.trim().toLowerCase();
  return (props.module.scenarios || []).filter((scenario) => {
    if (!scenario.executionTaskId && !scenario.runStatus) return false;
    return !keyword || `${scenario.name || ''} ${scenario.executionTaskId || ''}`.toLowerCase().includes(keyword);
  });
});

function closeAddMenu(event) {
  if (!addMenuRoot.value?.contains(event.target)) addMenuOpen.value = false;
}

function createScenario(recording = null) {
  if (!props.canManage) return;
  addMenuOpen.value = false;
  emit('create-scenario', recording);
}

function syncDefaultScenarioSelection() {
  selectedScenarioId.value = props.initialScenarioId || props.module.scenarios?.[0]?.id || '';
  selectedRecordingId.value = '';
}

function selectModuleScenario(scenario) {
  selectedScenarioId.value = scenario.id;
  selectedRecordingId.value = '';
}

function chooseScriptFile() {
  if (!props.canManage) return;
  scriptInput.value?.click();
}

function handleScriptFile(event) {
  if (!props.canManage) return;
  const file = event.target.files?.[0];
  addMenuOpen.value = false;
  if (file) emit('import-script', file);
  event.target.value = '';
}

function toggleSystem(systemName) {
  collapsedSystems.value[systemName] = !collapsedSystems.value[systemName];
}

function recordingName(recording) {
  return recording.name || recording.recordingName || '未命名录制任务';
}

function recordingModeLabel(mode) {
  return mode === 'ai' ? 'AI 录制' : mode === 'import' ? '导入录制' : '手动录制';
}

onMounted(() => document.addEventListener('click', closeAddMenu));
onBeforeUnmount(() => document.removeEventListener('click', closeAddMenu));
watch(() => [props.module.id, props.initialScenarioId, props.module.scenarios?.length], syncDefaultScenarioSelection, { immediate: true });
</script>

<template>
  <section class="scenario-module-detail">
    <aside class="scenario-module-sidebar">
      <header class="scenario-module-sidebar-head">
        <button type="button" @click="emit('back')"><span aria-hidden="true">‹</span> 返回列表</button>
        <div v-if="canManage" ref="addMenuRoot" class="scenario-module-add-menu-wrap">
          <button
            class="scenario-module-create-button"
            type="button"
            title="新增"
            aria-label="新增"
            :aria-expanded="addMenuOpen"
            :disabled="busy"
            @click.stop="addMenuOpen = !addMenuOpen"
          >+</button>
          <div v-if="addMenuOpen" class="scenario-module-add-menu" role="menu">
            <button type="button" role="menuitem" @click="createScenario()"><span aria-hidden="true">+</span>新建场景</button>
            <button type="button" role="menuitem" @click="chooseScriptFile"><span aria-hidden="true">↑</span>导入脚本用例</button>
          </div>
          <input
            ref="scriptInput"
            class="scenario-module-script-input"
            type="file"
            accept=".py,.js,.ts,.json,.yaml,.yml"
            @change="handleScriptFile"
          >
        </div>
      </header>

      <div class="scenario-module-summary">
        <span class="scenario-module-icon" :data-tone="module.tone" aria-hidden="true">⌘</span>
        <div>
          <strong>{{ module.label }}</strong>
          <small>{{ module.description }}</small>
        </div>
      </div>

      <div v-if="module.scenarios?.length" class="scenario-module-scene-list">
        <button
          v-for="scenario in module.scenarios"
          :key="scenario.id"
          type="button"
          :class="{ active: selectedScenario?.id === scenario.id }"
          @click="selectModuleScenario(scenario)"
        >
          <span>{{ scenario.name }}</span>
          <small>{{ scenario.status === 'published' ? '已发布' : '草稿' }}</small>
        </button>
      </div>

      <div class="scenario-module-tabs" role="tablist" aria-label="模块内容">
        <button type="button" role="tab" :aria-selected="activeTab === 'resources'" :class="{ active: activeTab === 'resources' }" @click="activeTab = 'resources'">资源目录</button>
        <button type="button" role="tab" :aria-selected="activeTab === 'executions'" :class="{ active: activeTab === 'executions' }" @click="activeTab = 'executions'">执行记录</button>
      </div>

      <label class="scenario-module-search">
        <span aria-hidden="true">⌕</span>
        <input v-model="searchText" :placeholder="activeTab === 'resources' ? '搜索系统、脚本任务或环境...' : '搜索执行记录...'">
      </label>

      <div v-if="activeTab === 'resources'" class="scenario-module-resource-list scenario-recording-directory">
        <section v-for="group in recordingGroups" :key="group.name" class="scenario-recording-system">
          <button
            class="scenario-recording-system-head"
            type="button"
            :aria-expanded="!collapsedSystems[group.name]"
            @click="toggleSystem(group.name)"
          >
            <span class="scenario-system-folder" aria-hidden="true">▰</span>
            <strong>{{ group.name }}</strong>
            <small>{{ group.recordings.length }}</small>
            <i aria-hidden="true">{{ collapsedSystems[group.name] ? '›' : '⌄' }}</i>
          </button>
          <div v-if="!collapsedSystems[group.name]" class="scenario-recording-system-items">
            <button
              v-for="recording in group.recordings"
              :key="recording.id"
              type="button"
              :class="{ active: selectedRecordingId === recording.id }"
              @click="selectedRecordingId = recording.id"
            >
              <span class="scenario-resource-status" data-status="passed" aria-hidden="true"></span>
              <span>
                <strong>{{ recordingName(recording) }}</strong>
                <small>{{ recordingModeLabel(recording.recordingMode) }} · {{ recording.envName || '未指定环境' }} · {{ recording.stepCount || 0 }} 步</small>
              </span>
              <i aria-hidden="true">›</i>
            </button>
          </div>
        </section>
        <div v-if="!recordingGroups.length" class="scenario-module-empty-small">
          <span aria-hidden="true">□</span>
          <strong>{{ searchText ? '未找到匹配的已确认脚本' : '录制中心暂无已确认脚本' }}</strong>
        </div>
      </div>

      <div v-else class="scenario-module-resource-list">
        <button v-for="scenario in executionRecords" :key="scenario.id" type="button" @click="emit('open-scenario', scenario)">
          <span class="scenario-resource-status" :data-status="scenario.runStatus" aria-hidden="true"></span>
          <span><strong>{{ scenario.name }}</strong><small>{{ scenario.executionTaskId || '最近一次执行' }}</small></span>
          <i :data-status="scenario.runStatus">{{ scenario.runStatus || '已完成' }}</i>
        </button>
        <div v-if="!executionRecords.length" class="scenario-module-empty-small">
          <span aria-hidden="true">□</span>
          <strong>{{ searchText ? '未找到匹配的执行记录' : '暂无执行记录' }}</strong>
        </div>
      </div>
    </aside>

    <main class="scenario-module-empty-stage" :class="{ 'has-selection': selectedRecording || selectedScenario }">
      <article v-if="selectedRecording" class="scenario-recording-preview">
        <header>
          <span class="scenario-recording-preview-icon" aria-hidden="true">R</span>
          <div>
            <small>已确认录制脚本</small>
            <h2>{{ recordingName(selectedRecording) }}</h2>
            <p>{{ selectedRecording.appName || '未分类系统' }} · {{ selectedRecording.envName || '未指定环境' }}</p>
          </div>
          <span class="scenario-recording-validation" data-status="passed">
            脚本已确认
          </span>
        </header>
        <dl>
          <div><dt>录制方式</dt><dd>{{ recordingModeLabel(selectedRecording.recordingMode) }}</dd></div>
          <div><dt>脚本步骤</dt><dd>{{ selectedRecording.stepCount || 0 }} 步</dd></div>
          <div><dt>脚本版本</dt><dd>{{ selectedRecording.version || selectedRecording.updatedAt || '-' }}</dd></div>
          <div><dt>确认状态</dt><dd>已确认</dd></div>
        </dl>
        <p class="scenario-recording-preview-note">
          该任务来自录制中心。创建场景后会自动生成“开始 → 录制脚本 → 结束”的基础流程。
        </p>
        <footer>
          <button type="button" @click="emit('open-recording', selectedRecording)">查看录制任务</button>
          <button
            v-if="canManage"
            class="primary"
            type="button"
            :disabled="busy"
            title="基于当前已确认脚本创建场景"
            @click="createScenario(selectedRecording)"
          >基于此脚本新建场景</button>
        </footer>
      </article>
      <article v-else-if="selectedScenario" class="scenario-module-scenario-preview">
        <header>
          <span class="scenario-recording-preview-icon" aria-hidden="true">S</span>
          <div>
            <small>当前模块场景</small>
            <h2>{{ selectedScenario.name }}</h2>
            <p>{{ selectedScenario.description || selectedScenario.validationSummary || '暂无场景说明' }}</p>
          </div>
          <span class="scenario-recording-validation" :data-status="selectedScenario.status">
            {{ selectedScenario.status === 'published' ? '已发布' : '草稿' }}
          </span>
        </header>
        <dl>
          <div><dt>节点数量</dt><dd>{{ selectedScenario.nodes?.length || 0 }} 个</dd></div>
          <div><dt>连线数量</dt><dd>{{ selectedScenario.edges?.length || 0 }} 条</dd></div>
          <div><dt>执行环境</dt><dd>{{ selectedScenario.envId || '-' }}</dd></div>
          <div><dt>最近运行</dt><dd>{{ selectedScenario.executionTaskId || selectedScenario.updatedAt || '-' }}</dd></div>
        </dl>
        <div class="scenario-module-scenario-steps">
          <strong>流程节点</strong>
          <span v-for="node in (selectedScenario.nodes || []).slice(0, 6)" :key="node.id">
            {{ node.name || node.type }}
          </span>
          <em v-if="!(selectedScenario.nodes || []).length">暂无节点</em>
        </div>
        <footer>
          <button type="button" @click="emit('open-scenario', selectedScenario)">打开编辑</button>
          <button
            v-if="canManage"
            class="danger"
            type="button"
            :disabled="busy"
            title="删除场景"
            @click="emit('delete-scenario', selectedScenario)"
          >删除场景</button>
        </footer>
      </article>
      <button v-else type="button" :disabled="busy || !canManage" @click="createScenario()">
        <span aria-hidden="true">+</span>
        <strong>从左侧选择已确认的录制脚本，或点击加号创建新场景</strong>
        <small>共 {{ confirmedRecordingCount }} 个可用脚本任务</small>
      </button>
    </main>
  </section>
</template>
