<script setup>
import { computed } from 'vue';

const props = defineProps({
  items: { type: Array, default: () => [] }
});
const emit = defineEmits(['add-node']);

const defaults = [
  { type: 'recording', label: '录制脚本', description: '引用完整录制任务', icon: 'R' },
  { type: 'condition', label: '条件判断', description: '按表达式选择分支', icon: '?' },
  { type: 'wait', label: '等待延迟', description: '等待页面状态或时长', icon: 'T' },
  { type: 'loop', label: '循环执行', description: '按次数或数据集循环', icon: 'C' },
  { type: 'script', label: '自定义脚本', description: '运行辅助脚本', icon: '>_' },
  { type: 'end', label: '结束节点', description: '结束当前路径', icon: 'F' }
];

const visibleItems = computed(() => {
  const accepted = new Set(defaults.map((item) => item.type));
  const supplied = props.items.filter((item) => accepted.has(item.type));
  return supplied.length === defaults.length ? supplied : defaults;
});

function startDrag(event, item) {
  event.dataTransfer.effectAllowed = 'copy';
  event.dataTransfer.setData('application/x-scenario-node', item.type);
  event.dataTransfer.setData('text/plain', item.type);
}
</script>

<template>
  <aside class="scenario-v2-library" aria-label="场景组件库">
    <div class="scenario-v2-library-title">组件</div>
    <button
      v-for="item in visibleItems"
      :key="item.type"
      class="scenario-v2-library-item"
      draggable="true"
      type="button"
      :title="item.description"
      @click="emit('add-node', item.type)"
      @dragstart="startDrag($event, item)"
    >
      <span class="scenario-v2-library-icon" :data-type="item.type">{{ item.icon }}</span>
      <strong>{{ item.label }}</strong>
    </button>
    <div class="scenario-v2-library-hint">拖拽节点添加</div>
  </aside>
</template>
