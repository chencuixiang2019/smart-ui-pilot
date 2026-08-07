<script setup>
defineProps({
  logs: { type: Array, default: () => [] },
  open: { type: Boolean, default: false }
});

const emit = defineEmits(['toggle', 'select-node']);

const statusText = {
  passed: '通过', failed: '失败', running: '执行中', queued: '排队中', skipped: '已跳过'
};
</script>

<template>
  <section class="scenario-v2-runlog" :class="{ open }">
    <button class="scenario-v2-runlog-toggle" type="button" @click="emit('toggle')">
      <span>执行日志</span>
      <small>{{ logs.length ? `${logs.length} 条节点记录` : '暂无运行记录' }}</small>
      <strong>{{ open ? '收起' : '展开' }}</strong>
    </button>
    <div v-if="open" class="scenario-v2-runlog-body">
      <button
        v-for="(log, index) in logs"
        :key="`${log.nodeId}-${index}`"
        class="scenario-v2-log-row"
        type="button"
        @click="emit('select-node', log.nodeId)"
      >
        <span class="scenario-v2-log-index">{{ String(index + 1).padStart(2, '0') }}</span>
        <span class="scenario-v2-log-status" :data-status="log.status">{{ statusText[log.status] || log.status }}</span>
        <strong>{{ log.nodeName }}</strong>
        <span>{{ log.message }}</span>
        <time>{{ log.startedAt || '-' }}</time>
      </button>
      <div v-if="!logs.length" class="scenario-v2-log-empty">运行场景后将在这里展示节点级状态。</div>
    </div>
  </section>
</template>
