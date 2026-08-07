<script setup>
import { computed } from 'vue';

const props = defineProps({
  node: { type: Object, required: true },
  selected: { type: Boolean, default: false },
  locked: { type: Boolean, default: false }
});

const emit = defineEmits(['select', 'drag-start', 'connect-start', 'connect-end']);

const nodeType = computed(() => props.node.data?.nodeType || 'recording');
const status = computed(() => props.node.data?.status || 'idle');
const subtitle = computed(() => {
  const config = props.node.data?.config || {};
  if (nodeType.value === 'recording') return config.recordingName || props.node.data?.description || '请选择录制任务';
  if (nodeType.value === 'condition') return config.expression || '请配置条件表达式';
  if (nodeType.value === 'wait') return config.waitMode === 'fixed' ? `${config.delayMs || 0}ms` : config.conditionValue || '条件等待';
  if (nodeType.value === 'loop') return config.loopMode === 'dataset' ? config.datasetId || '数据集循环' : `${config.count || 1} 次`;
  if (nodeType.value === 'script') return `${config.language || 'python'} · ${config.outputVariable || '无输出变量'}`;
  if (nodeType.value === 'end') return config.resultType === 'failure' ? '失败结束' : config.resultType === 'neutral' ? '中性结束' : '成功结束';
  return props.node.data?.description || '场景入口';
});

const icon = computed(() => ({
  start: 'S', recording: 'R', condition: '?', wait: 'T', loop: 'C', script: '>_', end: 'F'
}[nodeType.value] || 'N'));

function outputHandles() {
  if (nodeType.value === 'condition') return [{ id: 'true', label: '满足' }, { id: 'false', label: '不满足' }];
  if (nodeType.value === 'loop') return [{ id: 'loop', label: '循环' }, { id: 'done', label: '结束' }];
  if (nodeType.value === 'end') return [];
  return [{ id: 'default', label: '' }];
}
</script>

<template>
  <article
    class="scenario-flow-node"
    :class="[`type-${nodeType}`, `status-${status}`, { selected }]"
    @click.stop="emit('select', node.id)"
    @pointerdown="!locked && emit('drag-start', $event, node)"
  >
    <button
      v-if="nodeType !== 'start'"
      class="scenario-node-handle input"
      title="连接到此节点"
      type="button"
      @pointerdown.stop
      @click.stop="emit('connect-end', node.id, 'input')"
    ></button>
    <div class="scenario-flow-node-main">
      <span class="scenario-flow-node-icon">{{ icon }}</span>
      <div>
        <strong>{{ node.data?.name || '未命名节点' }}</strong>
        <small>{{ subtitle }}</small>
      </div>
      <span v-if="status !== 'idle' && status !== 'ok'" class="scenario-flow-node-status">{{ status }}</span>
    </div>
    <div v-if="outputHandles().length" class="scenario-node-outputs" :class="{ split: outputHandles().length > 1 }">
      <button
        v-for="handle in outputHandles()"
        :key="handle.id"
        class="scenario-node-handle output"
        type="button"
        :title="handle.label || '创建连线'"
        @pointerdown.stop
        @click.stop="emit('connect-start', node.id, handle.id)"
      >
        <span v-if="handle.label">{{ handle.label }}</span>
      </button>
    </div>
  </article>
</template>
