const clone = (value) => JSON.parse(JSON.stringify(value ?? {}));

const NODE_WIDTH = 228;
const NODE_HEIGHT = 88;

function round(value) {
  return Number(value.toFixed(1));
}

export function getScenarioDisplayStatus(scenario = {}) {
  const runStatus = String(scenario.runStatus || '').toLowerCase();
  if (['queued', 'running', 'passed', 'failed', 'cancelled'].includes(runStatus)) {
    return runStatus.toUpperCase();
  }
  if (scenario.validationStatus === 'passed') return 'READY';
  return String(scenario.status || 'draft').toUpperCase();
}

export function calculateScenarioViewport(nodes = [], size = {}, options = {}) {
  const width = Math.max(0, Number(size.width) || 0);
  const height = Math.max(0, Number(size.height) || 0);
  const padding = Math.max(0, Number(options.padding) || 32);
  const minZoom = Number(options.minZoom) || 0.7;
  const maxZoom = Number(options.maxZoom) || 1.2;
  const requestedZoom = Number(options.zoom) || 1;

  if (!nodes.length || !width || !height) {
    return { zoom: requestedZoom, offsetX: 0, offsetY: 0 };
  }

  const minX = Math.min(...nodes.map((node) => Number(node.position?.x) || 0));
  const minY = Math.min(...nodes.map((node) => Number(node.position?.y) || 0));
  const maxX = Math.max(...nodes.map((node) => (Number(node.position?.x) || 0) + NODE_WIDTH));
  const maxY = Math.max(...nodes.map((node) => (Number(node.position?.y) || 0) + NODE_HEIGHT));
  const graphWidth = Math.max(1, maxX - minX);
  const graphHeight = Math.max(1, maxY - minY);
  const availableWidth = Math.max(1, width - padding * 2);
  const availableHeight = Math.max(1, height - padding * 2);
  const fittedZoom = Math.min(availableWidth / graphWidth, availableHeight / graphHeight);
  const zoom = round(Math.min(maxZoom, Math.max(minZoom, options.fit === false ? requestedZoom : fittedZoom)));

  return {
    zoom,
    offsetX: round((width - graphWidth * zoom) / 2 - minX * zoom),
    offsetY: round((height - graphHeight * zoom) / 2 - minY * zoom)
  };
}

const NODE_DEFAULTS = {
  recording: {
    name: '录制脚本',
    description: '请选择已确认并验证通过的录制任务',
    config: { recordingId: '', recordingVersion: '', timeoutMs: 60000, continueOnFailure: false }
  },
  condition: {
    name: '条件判断',
    description: '根据表达式选择后续路径',
    config: { expression: "${previous.status} == 'passed'" }
  },
  wait: {
    name: '等待延迟',
    description: '等待页面状态或固定时长',
    config: { waitMode: 'fixed', delayMs: 1000, conditionType: 'element-visible', conditionValue: '', timeoutMs: 30000 }
  },
  loop: {
    name: '循环执行',
    description: '按次数或数据集合循环',
    config: { loopMode: 'count', count: 1, datasetId: '', maxIterations: 10 }
  },
  script: {
    name: '自定义脚本',
    description: '执行辅助脚本并输出变量',
    config: { language: 'python', script: '', outputVariable: '', timeoutMs: 30000 }
  },
  end: {
    name: '结束节点',
    description: '结束当前场景路径',
    config: { resultType: 'success', message: '' }
  }
};

export function toFlowNodes(nodes = []) {
  return nodes.map((node) => ({
    id: node.id,
    type: 'scenarioNode',
    position: { x: Number(node.x) || 0, y: Number(node.y) || 0 },
    data: {
      nodeType: node.type,
      name: node.name,
      description: node.description || '',
      status: node.status || 'idle',
      config: clone(node.config)
    },
    draggable: node.type !== 'start',
    selectable: true
  }));
}

export function toFlowEdges(edges = []) {
  return edges.map((edge) => ({
    id: edge.id,
    source: edge.sourceNodeId,
    sourceHandle: edge.sourceHandle || 'default',
    target: edge.targetNodeId,
    targetHandle: edge.targetHandle || 'input',
    label: edge.label || '',
    type: 'smoothstep',
    animated: edge.status === 'running',
    data: {
      conditionExpression: edge.conditionExpression || '',
      status: edge.status || 'idle'
    }
  }));
}

export function spliceNodeIntoDefaultPath(edges = [], anchorNodeId, nodeId, continuationEdgeId) {
  const outgoing = edges.filter((edge) => (
    edge.source === anchorNodeId && (edge.sourceHandle || 'default') === 'default'
  ));
  if (!anchorNodeId || !nodeId || outgoing.length !== 1) {
    return { edges: [...edges], spliced: false };
  }

  const current = outgoing[0];
  const insertedEdge = {
    ...current,
    target: nodeId,
    targetHandle: 'input',
    animated: false,
    data: { ...(current.data || {}), status: 'idle' }
  };
  const continuationEdge = {
    ...current,
    id: continuationEdgeId || `edge_${nodeId}_${current.target}`,
    source: nodeId,
    sourceHandle: 'default',
    target: current.target,
    targetHandle: current.targetHandle || 'input',
    label: '继续',
    animated: false,
    data: { ...(current.data || {}), conditionExpression: '', status: 'idle' }
  };
  const result = [];
  for (const edge of edges) {
    result.push(edge.id === current.id ? insertedEdge : edge);
    if (edge.id === current.id) result.push(continuationEdge);
  }
  return { edges: result, spliced: true };
}

export function toScenarioNodes(nodes = []) {
  return nodes.map((node) => ({
    id: node.id,
    type: node.data?.nodeType || 'recording',
    name: node.data?.name || '未命名节点',
    description: node.data?.description || '',
    x: Math.round(Number(node.position?.x) || 0),
    y: Math.round(Number(node.position?.y) || 0),
    status: node.data?.status || 'idle',
    config: clone(node.data?.config)
  }));
}

export function toScenarioEdges(edges = []) {
  return edges.map((edge) => ({
    id: edge.id,
    sourceNodeId: edge.source,
    sourceHandle: edge.sourceHandle || 'default',
    targetNodeId: edge.target,
    targetHandle: edge.targetHandle || 'input',
    label: edge.label || '',
    conditionExpression: edge.data?.conditionExpression || '',
    status: edge.data?.status || 'idle'
  }));
}

export function createNodeDraft(type, position, sequence = 1) {
  const defaults = NODE_DEFAULTS[type] || NODE_DEFAULTS.recording;
  return {
    id: `node_${type}_${Date.now()}_${sequence}`,
    type,
    name: `${defaults.name} ${sequence}`,
    description: defaults.description,
    x: Math.round(Number(position?.x) || 0),
    y: Math.round(Number(position?.y) || 0),
    status: 'idle',
    config: clone(defaults.config)
  };
}
