<script setup>
import { computed, ref, watch } from 'vue';

const props = defineProps({
  node: { type: Object, default: null },
  availableRecordings: { type: Array, default: () => [] },
  runLogs: { type: Array, default: () => [] },
  canManage: { type: Boolean, default: false }
});

const emit = defineEmits(['update-node', 'delete-node', 'close', 'open-recording']);
const activeTab = ref('config');
const recordingSearch = ref('');

watch(() => props.node?.id, () => {
  activeTab.value = 'config';
  recordingSearch.value = '';
});

const nodeType = computed(() => props.node?.data?.nodeType || '');
const config = computed(() => props.node?.data?.config || {});
const currentRecordingId = computed(() => String(config.value.recordingId || ''));
const eligibleRecordings = computed(() => props.availableRecordings.filter((recording) => {
  const eligible = recording.scriptConfirmed && !recording.demoData;
  const keyword = recordingSearch.value.trim().toLowerCase();
  if (!eligible) return false;
  if (!keyword) return true;
  return [recording.name, recording.appName, recording.envName, recording.id]
    .filter(Boolean)
    .some((value) => String(value).toLowerCase().includes(keyword));
}));
const selectedRecording = computed(() => props.availableRecordings.find((item) => item.id === config.value.recordingId));
const switchableRecordingCount = computed(() => eligibleRecordings.value
  .filter((recording) => !isCurrentRecording(recording)).length);
const nodeLogs = computed(() => props.runLogs.filter((log) => log.nodeId === props.node?.id));

function updateData(changes) {
  if (!props.canManage) return;
  if (!props.node) return;
  emit('update-node', {
    ...props.node,
    data: { ...props.node.data, ...changes }
  });
}

function updateConfig(key, value) {
  updateData({ config: { ...config.value, [key]: value } });
}

function isCurrentRecording(recording) {
  return String(recording?.id || '') === currentRecordingId.value;
}

function selectRecording(recording) {
  if (isCurrentRecording(recording)) return;
  updateData({
    name: recording.name,
    description: `${recording.appName || '-'} · ${recording.envName || '-'}`,
    config: {
      ...config.value,
      recordingId: recording.id,
      recordingVersion: recording.version,
      recordingName: recording.name,
      stepCount: recording.stepCount
    }
  });
  recordingSearch.value = '';
}
</script>

<template>
  <aside class="scenario-v2-property">
    <header class="scenario-v2-property-head">
      <div>
        <strong>{{ node?.data?.name || '节点配置' }}</strong>
        <span>{{ nodeType || '未选择节点' }}</span>
      </div>
      <button class="scenario-v2-icon-button" type="button" title="关闭配置面板" @click="emit('close')">×</button>
    </header>

    <nav class="scenario-v2-property-tabs">
      <button :class="{ active: activeTab === 'config' }" type="button" @click="activeTab = 'config'">节点配置</button>
      <button :class="{ active: activeTab === 'result' }" type="button" @click="activeTab = 'result'">执行结果</button>
      <button :class="{ active: activeTab === 'variables' }" type="button" @click="activeTab = 'variables'">变量</button>
    </nav>

    <div v-if="!node" class="scenario-v2-property-empty">在画布中选择一个节点进行配置。</div>

    <div
      v-else-if="activeTab === 'config'"
      class="scenario-v2-property-body"
      :aria-disabled="!canManage"
      :inert="!canManage"
    >
      <label class="scenario-v2-field">
        <span>节点名称</span>
        <input :value="node.data?.name" maxlength="80" @input="updateData({ name: $event.target.value })">
      </label>

      <template v-if="nodeType === 'recording'">
        <div class="scenario-v2-mode-switch">
          <button class="active" type="button">选择录制脚本</button>
          <button type="button" @click="emit('open-recording')">新建录制</button>
        </div>
        <label class="scenario-v2-field">
          <span>选择录制脚本</span>
          <input v-model.trim="recordingSearch" placeholder="搜索任务名称、应用或环境">
        </label>
        <div class="scenario-v2-recording-list-head">
          <span>候选录制脚本</span>
          <small>可切换脚本 {{ switchableRecordingCount }} 个</small>
        </div>
        <div class="scenario-v2-recording-list">
          <button
            v-for="recording in eligibleRecordings"
            :key="recording.id"
            type="button"
            :aria-current="isCurrentRecording(recording) ? 'true' : undefined"
            :class="{ active: isCurrentRecording(recording) }"
            :disabled="isCurrentRecording(recording)"
            @click="selectRecording(recording)"
          >
            <span>
              <strong>{{ recording.name }}</strong>
              <small>{{ recording.appName }} · {{ recording.envName }}</small>
            </span>
            <span>
              <em>{{ recording.recordingMode === 'ai' ? 'AI' : '手动' }}</em>
              <small>{{ isCurrentRecording(recording) ? '当前使用' : '点击切换' }} · {{ recording.stepCount }} 步</small>
            </span>
          </button>
          <div v-if="!eligibleRecordings.length" class="scenario-v2-recording-empty">没有符合条件的录制任务</div>
          <div v-else-if="!switchableRecordingCount" class="scenario-v2-recording-empty compact">当前筛选下没有其他可切换脚本</div>
        </div>
        <div v-if="selectedRecording" class="scenario-v2-selected-recording">
          <strong>{{ selectedRecording.name }}</strong>
          <span>版本 {{ selectedRecording.version }} · 脚本已确认</span>
        </div>
        <label class="scenario-v2-field">
          <span>节点超时（毫秒）</span>
          <input :value="config.timeoutMs" min="1000" step="1000" type="number" @input="updateConfig('timeoutMs', Number($event.target.value))">
        </label>
        <label class="scenario-v2-check">
          <input :checked="config.continueOnFailure" type="checkbox" @change="updateConfig('continueOnFailure', $event.target.checked)">
          <span>失败后继续执行后续节点</span>
        </label>
      </template>

      <template v-else-if="nodeType === 'condition'">
        <label class="scenario-v2-field">
          <span>条件表达式</span>
          <textarea :value="config.expression" spellcheck="false" @input="updateConfig('expression', $event.target.value)"></textarea>
        </label>
        <div class="scenario-v2-branch-note"><span>满足</span><span>不满足</span></div>
      </template>

      <template v-else-if="nodeType === 'wait'">
        <label class="scenario-v2-field">
          <span>等待方式</span>
          <select :value="config.waitMode" @change="updateConfig('waitMode', $event.target.value)">
            <option value="fixed">固定延迟</option>
            <option value="condition">页面条件</option>
          </select>
        </label>
        <label v-if="config.waitMode === 'fixed'" class="scenario-v2-field">
          <span>延迟毫秒数</span>
          <input :value="config.delayMs" min="0" step="100" type="number" @input="updateConfig('delayMs', Number($event.target.value))">
        </label>
        <template v-else>
          <label class="scenario-v2-field">
            <span>条件类型</span>
            <select :value="config.conditionType" @change="updateConfig('conditionType', $event.target.value)">
              <option value="element-visible">元素出现</option>
              <option value="element-hidden">元素消失</option>
              <option value="url-contains">URL 包含</option>
              <option value="text-visible">文本出现</option>
            </select>
          </label>
          <label class="scenario-v2-field"><span>条件值</span><input :value="config.conditionValue" @input="updateConfig('conditionValue', $event.target.value)"></label>
        </template>
      </template>

      <template v-else-if="nodeType === 'loop'">
        <label class="scenario-v2-field">
          <span>循环方式</span>
          <select :value="config.loopMode" @change="updateConfig('loopMode', $event.target.value)">
            <option value="count">固定次数</option>
            <option value="dataset">数据集合</option>
          </select>
        </label>
        <label v-if="config.loopMode === 'count'" class="scenario-v2-field"><span>循环次数</span><input :value="config.count" min="1" max="100" type="number" @input="updateConfig('count', Number($event.target.value))"></label>
        <label v-else class="scenario-v2-field"><span>数据集 ID</span><input :value="config.datasetId" @input="updateConfig('datasetId', $event.target.value)"></label>
        <label class="scenario-v2-field"><span>最大循环次数</span><input :value="config.maxIterations" min="1" max="100" type="number" @input="updateConfig('maxIterations', Number($event.target.value))"></label>
      </template>

      <template v-else-if="nodeType === 'script'">
        <label class="scenario-v2-field"><span>脚本语言</span><select :value="config.language" @change="updateConfig('language', $event.target.value)"><option value="python">Python</option><option value="javascript">JavaScript</option><option value="json">JSON</option><option value="yaml">YAML</option></select></label>
        <label class="scenario-v2-field"><span>脚本内容</span><textarea class="code" :value="config.script" spellcheck="false" @input="updateConfig('script', $event.target.value)"></textarea></label>
        <label class="scenario-v2-field"><span>输出变量</span><input :value="config.outputVariable" placeholder="例如 result" @input="updateConfig('outputVariable', $event.target.value)"></label>
      </template>

      <template v-else-if="nodeType === 'end'">
        <label class="scenario-v2-field"><span>结束类型</span><select :value="config.resultType" @change="updateConfig('resultType', $event.target.value)"><option value="success">成功</option><option value="failure">失败</option><option value="neutral">中性</option></select></label>
        <label class="scenario-v2-field"><span>结束说明</span><textarea :value="config.message" @input="updateConfig('message', $event.target.value)"></textarea></label>
      </template>

      <button v-if="nodeType !== 'start'" class="scenario-v2-delete-node" type="button" :disabled="!canManage" @click="emit('delete-node', node.id)">删除节点</button>
    </div>

    <div v-else-if="activeTab === 'result'" class="scenario-v2-property-body">
      <div v-for="(log, index) in nodeLogs" :key="index" class="scenario-v2-node-result">
        <strong>{{ log.status }}</strong><span>{{ log.message }}</span><small>{{ log.startedAt || '-' }}</small>
      </div>
      <div v-if="!nodeLogs.length" class="scenario-v2-property-empty">暂无该节点的执行结果。</div>
    </div>

    <div v-else class="scenario-v2-property-body">
      <div class="scenario-v2-variable"><code>${previous.status}</code><span>前置节点状态</span></div>
      <div class="scenario-v2-variable"><code>${loop.index}</code><span>当前循环序号</span></div>
      <div class="scenario-v2-variable"><code>${loop.item}</code><span>当前数据项</span></div>
      <div class="scenario-v2-variable"><code>${dataset.*}</code><span>数据集字段</span></div>
    </div>
  </aside>
</template>
