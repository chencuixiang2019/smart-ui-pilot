<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { calculateScenarioViewport } from '../../services/scenarioGraph.js';
import ScenarioFlowNode from './ScenarioFlowNode.vue';

const props = defineProps({
  nodes: { type: Array, default: () => [] },
  edges: { type: Array, default: () => [] },
  selectedNodeId: { type: String, default: '' },
  zoom: { type: Number, default: 1 },
  locked: { type: Boolean, default: false },
  pathMode: { type: String, default: 'all' },
  highlightedNodeIds: { type: Array, default: () => [] }
});

const emit = defineEmits(['update:nodes', 'update:zoom', 'select-node', 'connect', 'drop-node', 'toggle-lock']);
const canvas = ref(null);
const pendingConnection = ref(null);
const viewportOffset = ref({ x: 0, y: 0 });
let dragState = null;
let resizeObserver = null;
let viewportReady = false;

const stageStyle = computed(() => ({
  transform: `translate(${viewportOffset.value.x}px, ${viewportOffset.value.y}px) scale(${props.zoom})`
}));
const highlighted = computed(() => new Set(props.highlightedNodeIds));

function nodeById(id) {
  return props.nodes.find((node) => node.id === id);
}

function sourcePoint(edge) {
  const node = nodeById(edge.source);
  if (!node) return { x: 0, y: 0 };
  let x = node.position.x + 114;
  if (edge.sourceHandle === 'true' || edge.sourceHandle === 'loop') x = node.position.x + 62;
  if (edge.sourceHandle === 'false' || edge.sourceHandle === 'done') x = node.position.x + 166;
  return { x, y: node.position.y + 88 };
}

function targetPoint(edge) {
  const node = nodeById(edge.target);
  return node ? { x: node.position.x + 114, y: node.position.y } : { x: 0, y: 0 };
}

function edgePath(edge) {
  const source = sourcePoint(edge);
  const target = targetPoint(edge);
  const middle = source.y + Math.max(36, (target.y - source.y) / 2);
  return `M ${source.x} ${source.y} C ${source.x} ${middle}, ${target.x} ${middle}, ${target.x} ${target.y}`;
}

function edgeLabelPosition(edge) {
  const source = sourcePoint(edge);
  const target = targetPoint(edge);
  return { left: `${(source.x + target.x) / 2}px`, top: `${(source.y + target.y) / 2 - 10}px` };
}

function edgeMuted(edge) {
  if (props.pathMode !== 'final' || !highlighted.value.size) return false;
  return !highlighted.value.has(edge.source) || !highlighted.value.has(edge.target);
}

function nodeMuted(node) {
  return props.pathMode === 'final' && highlighted.value.size && !highlighted.value.has(node.id);
}

function startNodeDrag(event, node) {
  if (props.locked || node.data?.nodeType === 'start') return;
  dragState = {
    id: node.id,
    startX: event.clientX,
    startY: event.clientY,
    originX: node.position.x,
    originY: node.position.y
  };
  window.addEventListener('pointermove', moveNode);
  window.addEventListener('pointerup', stopNodeDrag, { once: true });
}

function moveNode(event) {
  if (!dragState) return;
  const dx = (event.clientX - dragState.startX) / props.zoom;
  const dy = (event.clientY - dragState.startY) / props.zoom;
  emit('update:nodes', props.nodes.map((node) => node.id === dragState.id
    ? { ...node, position: { x: Math.max(20, dragState.originX + dx), y: Math.max(20, dragState.originY + dy) } }
    : node));
}

function stopNodeDrag() {
  dragState = null;
  window.removeEventListener('pointermove', moveNode);
}

function startConnection(nodeId, handleId) {
  pendingConnection.value = { source: nodeId, sourceHandle: handleId };
}

function finishConnection(nodeId, handleId) {
  if (!pendingConnection.value || pendingConnection.value.source === nodeId) return;
  emit('connect', { ...pendingConnection.value, target: nodeId, targetHandle: handleId });
  pendingConnection.value = null;
}

function dropNode(event) {
  const type = event.dataTransfer.getData('application/x-scenario-node') || event.dataTransfer.getData('text/plain');
  if (!type || !canvas.value) return;
  const rect = canvas.value.getBoundingClientRect();
  emit('drop-node', type, {
    x: (event.clientX - rect.left - viewportOffset.value.x) / props.zoom - 114,
    y: (event.clientY - rect.top - viewportOffset.value.y) / props.zoom - 44
  });
}

function changeZoom(delta) {
  const nextZoom = Math.min(1.4, Math.max(0.7, Number((props.zoom + delta).toFixed(1))));
  centerView(nextZoom);
  emit('update:zoom', nextZoom);
}

function calculateView(options) {
  const width = canvas.value?.clientWidth || 900;
  const height = canvas.value?.clientHeight || 600;
  return calculateScenarioViewport(props.nodes, { width, height }, options);
}

function applyView(viewport) {
  viewportOffset.value = { x: viewport.offsetX, y: viewport.offsetY };
  viewportReady = true;
}

function centerView(zoom = props.zoom) {
  applyView(calculateView({ fit: false, zoom }));
}

function fitView() {
  const viewport = calculateView({ fit: true, zoom: props.zoom });
  applyView(viewport);
  emit('update:zoom', viewport.zoom);
}

function syncCanvasSize() {
  if (!canvas.value) return;
  if (!viewportReady) fitView();
  else centerView(props.zoom);
}

watch(() => props.nodes.map((node) => node.id).join('|'), () => {
  if (!viewportReady && props.nodes.length) fitView();
});

onMounted(() => {
  resizeObserver = new ResizeObserver(syncCanvasSize);
  resizeObserver.observe(canvas.value);
  requestAnimationFrame(syncCanvasSize);
});

onBeforeUnmount(() => {
  window.removeEventListener('pointermove', moveNode);
  resizeObserver?.disconnect();
});
</script>

<template>
  <div
    ref="canvas"
    class="scenario-vue-flow"
    @click.self="emit('select-node', '')"
    @dragover.prevent
    @drop.prevent="dropNode"
  >
    <div class="scenario-flow-stage" :style="stageStyle">
      <svg class="scenario-flow-edges" viewBox="0 0 2200 1500" preserveAspectRatio="none" aria-hidden="true">
        <defs>
          <marker id="scenario-arrow" markerHeight="8" markerWidth="8" orient="auto" refX="7" refY="4">
            <path d="M0,0 L8,4 L0,8 Z" fill="#94a3b8"></path>
          </marker>
        </defs>
        <path
          v-for="edge in edges"
          :key="edge.id"
          class="scenario-flow-edge"
          :class="{ muted: edgeMuted(edge), active: edge.data?.status === 'running' }"
          :d="edgePath(edge)"
          marker-end="url(#scenario-arrow)"
        ></path>
      </svg>
      <span
        v-for="edge in edges.filter((item) => item.label)"
        :key="`${edge.id}-label`"
        class="scenario-flow-edge-label"
        :class="{ muted: edgeMuted(edge) }"
        :style="edgeLabelPosition(edge)"
      >{{ edge.label }}</span>
      <div
        v-for="node in nodes"
        :key="node.id"
        class="scenario-flow-node-position"
        :class="{ muted: nodeMuted(node) }"
        :style="{ left: `${node.position.x}px`, top: `${node.position.y}px` }"
      >
        <ScenarioFlowNode
          :locked="locked"
          :node="node"
          :selected="selectedNodeId === node.id"
          @select="emit('select-node', $event)"
          @drag-start="startNodeDrag"
          @connect-start="startConnection"
          @connect-end="finishConnection"
        />
      </div>
    </div>

    <div class="scenario-flow-controls" aria-label="画布控制">
      <button type="button" title="放大" @click="changeZoom(0.1)">+</button>
      <button type="button" title="缩小" @click="changeZoom(-0.1)">−</button>
      <button type="button" title="适应画布" @click="fitView">□</button>
      <button type="button" :title="locked ? '解锁画布' : '锁定画布'" @click="emit('toggle-lock')">{{ locked ? 'L' : 'U' }}</button>
    </div>

    <div class="scenario-flow-minimap" aria-label="画布缩略图">
      <span
        v-for="node in nodes"
        :key="`${node.id}-mini`"
        :class="`type-${node.data?.nodeType}`"
        :style="{ left: `${node.position.x * 0.075}px`, top: `${node.position.y * 0.075}px` }"
      ></span>
    </div>

    <div v-if="pendingConnection" class="scenario-flow-connect-tip">请选择目标节点顶部连接点</div>
  </div>
</template>
