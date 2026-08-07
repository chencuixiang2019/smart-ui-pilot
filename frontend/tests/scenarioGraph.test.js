import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calculateScenarioViewport,
  createNodeDraft,
  getScenarioDisplayStatus,
  spliceNodeIntoDefaultPath,
  toFlowEdges,
  toFlowNodes,
  toScenarioEdges,
  toScenarioNodes
} from '../src/services/scenarioGraph.js';

test('adding a node after a selected linear step reconnects the existing path', () => {
  const edges = [
    {
      id: 'edge_login_end',
      source: 'node_login',
      sourceHandle: 'default',
      target: 'node_end',
      targetHandle: 'input',
      label: '完成',
      type: 'smoothstep',
      data: { conditionExpression: '', status: 'ok' }
    }
  ];

  const result = spliceNodeIntoDefaultPath(edges, 'node_login', 'node_search', 'edge_search_end');

  assert.equal(result.spliced, true);
  assert.deepEqual(result.edges.map((edge) => [edge.id, edge.source, edge.target]), [
    ['edge_login_end', 'node_login', 'node_search'],
    ['edge_search_end', 'node_search', 'node_end']
  ]);
  assert.equal(result.edges[1].sourceHandle, 'default');
  assert.equal(result.edges[1].targetHandle, 'input');
});

test('adding a node does not guess when the selected step has multiple outgoing paths', () => {
  const edges = [
    { id: 'edge_true', source: 'condition', sourceHandle: 'true', target: 'success' },
    { id: 'edge_false', source: 'condition', sourceHandle: 'false', target: 'failed' }
  ];

  const result = spliceNodeIntoDefaultPath(edges, 'condition', 'node_search', 'edge_search_next');

  assert.equal(result.spliced, false);
  assert.deepEqual(result.edges, edges);
});

test('scenario display status prioritizes active and queued runs over validation readiness', () => {
  assert.equal(getScenarioDisplayStatus({ runStatus: 'queued', validationStatus: 'passed' }), 'QUEUED');
  assert.equal(getScenarioDisplayStatus({ runStatus: 'running', validationStatus: 'passed' }), 'RUNNING');
  assert.equal(getScenarioDisplayStatus({ validationStatus: 'passed', status: 'draft' }), 'READY');
  assert.equal(getScenarioDisplayStatus({ status: 'draft' }), 'DRAFT');
});

test('scenario viewport fits and centers a vertical graph inside the visible canvas', () => {
  const nodes = [
    { position: { x: 430, y: 40 } },
    { position: { x: 390, y: 150 } },
    { position: { x: 390, y: 285 } },
    { position: { x: 390, y: 420 } },
    { position: { x: 430, y: 555 } }
  ];

  const viewport = calculateScenarioViewport(nodes, { width: 558, height: 506 });

  assert.equal(viewport.zoom, 0.7);
  assert.ok(viewport.offsetX > -200 && viewport.offsetX < 0);

  const firstNodeLeft = viewport.offsetX + 390 * viewport.zoom;
  const firstNodeTop = viewport.offsetY + 40 * viewport.zoom;
  const lastNodeBottom = viewport.offsetY + (555 + 88) * viewport.zoom;
  assert.ok(firstNodeLeft >= 32);
  assert.ok(firstNodeTop >= 32);
  assert.ok(lastNodeBottom <= 506 - 32);
});

test('scenario viewport can recenter without overriding an explicit zoom', () => {
  const nodes = [{ position: { x: 160, y: 80 } }];
  const viewport = calculateScenarioViewport(
    nodes,
    { width: 600, height: 420 },
    { fit: false, zoom: 1.1 }
  );

  assert.equal(viewport.zoom, 1.1);
  assert.equal(viewport.offsetX, -1.4);
  assert.equal(viewport.offsetY, 73.6);
});

test('scenario graph adapter preserves node coordinates and recording config', () => {
  const source = [{
    id: 'node_login',
    type: 'recording',
    name: '用户登录',
    description: '完整登录录制任务',
    x: 320,
    y: 180,
    status: 'ok',
    config: { recordingId: 'rec_901', recordingVersion: 'v3', timeoutMs: 60000 }
  }];

  const flowNodes = toFlowNodes(source);
  assert.deepEqual(flowNodes[0].position, { x: 320, y: 180 });
  assert.equal(flowNodes[0].type, 'scenarioNode');
  assert.equal(flowNodes[0].data.nodeType, 'recording');

  const restored = toScenarioNodes(flowNodes);
  assert.equal(restored[0].x, 320);
  assert.equal(restored[0].config.recordingId, 'rec_901');
  assert.notEqual(restored[0].config, source[0].config);
});

test('scenario graph adapter preserves edge handles and expressions', () => {
  const source = [{
    id: 'edge_true',
    sourceNodeId: 'condition_1',
    sourceHandle: 'true',
    targetNodeId: 'recording_1',
    targetHandle: 'input',
    label: '满足',
    conditionExpression: '${result} == true',
    status: 'ok'
  }];

  const flowEdges = toFlowEdges(source);
  assert.equal(flowEdges[0].source, 'condition_1');
  assert.equal(flowEdges[0].sourceHandle, 'true');

  const restored = toScenarioEdges(flowEdges);
  assert.deepEqual(restored[0], source[0]);
});

test('createNodeDraft builds complete defaults for every draggable node type', () => {
  const recording = createNodeDraft('recording', { x: 100, y: 120 }, 1);
  const condition = createNodeDraft('condition', { x: 100, y: 240 }, 2);
  const wait = createNodeDraft('wait', { x: 100, y: 360 }, 3);
  const loop = createNodeDraft('loop', { x: 100, y: 480 }, 4);
  const script = createNodeDraft('script', { x: 100, y: 600 }, 5);
  const end = createNodeDraft('end', { x: 100, y: 720 }, 6);

  assert.equal(recording.config.recordingId, '');
  assert.equal(condition.config.expression, "${previous.status} == 'passed'");
  assert.equal(wait.config.delayMs, 1000);
  assert.equal(loop.config.maxIterations, 10);
  assert.equal(script.config.language, 'python');
  assert.equal(end.config.resultType, 'success');
});
