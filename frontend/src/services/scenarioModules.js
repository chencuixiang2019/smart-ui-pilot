export const defaultScenarioModules = Object.freeze([
  {
    id: 'automation',
    value: 'automation',
    label: '自动化',
    description: '处理相关业务场景的测试用例集合。',
    tone: 'purple'
  },
  {
    id: 'user_login_checkout',
    value: 'user_login_checkout',
    label: '用户登录下单支付',
    description: '处理相关业务场景的测试用例集合。',
    tone: 'green'
  }
]);

export const scenarioModuleTones = Object.freeze([
  'blue',
  'green',
  'purple',
  'orange',
  'pink',
  'teal',
  'indigo',
  'red'
]);

const scriptLanguages = Object.freeze({
  py: 'python',
  js: 'javascript',
  ts: 'javascript',
  json: 'json',
  yaml: 'yaml',
  yml: 'yaml'
});

export function buildScenarioModules(scenarios = [], definitions = defaultScenarioModules) {
  const modules = definitions.map((module) => ({
    ...module,
    scenarios: []
  }));
  const modulesById = new Map(modules.map((module) => [module.id, module]));

  for (const scenario of scenarios) {
    const moduleId = scenario.moduleId || 'automation';
    if (!modulesById.has(moduleId)) {
      const module = {
        id: moduleId,
        value: moduleId,
        label: moduleId,
        description: '自定义业务场景的测试用例集合。',
        tone: 'blue',
        scenarios: []
      };
      modules.push(module);
      modulesById.set(moduleId, module);
    }
    modulesById.get(moduleId).scenarios.push(scenario);
  }

  return modules.map((module) => ({
    ...module,
    scenarioCount: module.scenarios.length
  }));
}

export function groupConfirmedRecordings(recordings = [], searchText = '') {
  const keyword = String(searchText || '').trim().toLowerCase();
  const groups = new Map();

  for (const recording of recordings) {
    if (!recording?.scriptConfirmed || recording.demoData) continue;
    const appName = String(recording.appName || '未分类系统').trim() || '未分类系统';
    const searchable = [
      appName,
      recording.name,
      recording.recordingName,
      recording.envName,
      recording.recordingMode
    ].filter(Boolean).join(' ').toLowerCase();
    if (keyword && !searchable.includes(keyword)) continue;
    if (!groups.has(appName)) groups.set(appName, []);
    groups.get(appName).push(recording);
  }

  return Array.from(groups, ([name, items]) => ({
    name,
    recordings: items.sort((left, right) => String(right.updatedAt || '').localeCompare(String(left.updatedAt || '')))
  })).sort((left, right) => left.name.localeCompare(right.name, 'zh-CN'));
}

export function buildRecordingScenarioPayload(recording, moduleId) {
  if (!recording?.scriptConfirmed) {
    throw new Error('录制脚本需要在录制中心确认后才能用于场景编排。');
  }
  const recordingName = String(recording.name || recording.recordingName || '录制脚本').trim();
  return {
    name: `${recordingName}场景`,
    description: `基于已确认录制脚本“${recordingName}”创建的场景`,
    moduleId: moduleId || 'automation',
    appId: recording.appId || 'app_001',
    envId: recording.envId || 'env_test',
    nodes: [
      { id: 'node_start', type: 'start', name: '开始', description: '场景入口', x: 160, y: 80, status: 'ok', config: {} },
      {
        id: 'node_recording',
        type: 'recording',
        name: recordingName,
        description: `执行录制任务 ${recording.id}`,
        x: 160,
        y: 190,
        status: 'idle',
        config: {
          recordingId: recording.id,
          recordingVersion: recording.version || recording.updatedAt || '',
          timeoutMs: 60000,
          continueOnFailure: false
        }
      },
      { id: 'node_end', type: 'end', name: '结束', description: '场景出口', x: 160, y: 320, status: 'idle', config: { resultType: 'success' } }
    ],
    edges: [
      { id: 'edge_start_recording', sourceNodeId: 'node_start', sourceHandle: 'default', targetNodeId: 'node_recording', targetHandle: 'input', label: '开始', conditionExpression: '', status: 'idle' },
      { id: 'edge_recording_end', sourceNodeId: 'node_recording', sourceHandle: 'default', targetNodeId: 'node_end', targetHandle: 'input', label: '完成', conditionExpression: '', status: 'idle' }
    ]
  };
}

export function buildImportedScenarioPayload({ fileName, content, moduleId }) {
  const normalizedFileName = String(fileName || '').trim();
  const extension = normalizedFileName.includes('.')
    ? normalizedFileName.split('.').pop().toLowerCase()
    : '';
  const language = scriptLanguages[extension];
  if (!language) {
    throw new Error('不支持该脚本格式，请选择 .py、.js、.ts、.json、.yaml 或 .yml 文件。');
  }
  if (!String(content || '').trim()) {
    throw new Error('导入的脚本文件不能为空。');
  }

  const scenarioName = normalizedFileName.replace(/\.[^.]+$/, '') || '导入脚本用例';
  return {
    name: scenarioName,
    description: `从 ${normalizedFileName} 导入的脚本用例`,
    moduleId: moduleId || 'automation',
    appId: 'app_001',
    envId: 'env_test',
    nodes: [
      { id: 'node_start', type: 'start', name: '开始', description: '场景入口', x: 160, y: 80, status: 'ok', config: {} },
      {
        id: 'node_imported_script',
        type: 'script',
        name: scenarioName,
        description: `执行导入脚本 ${normalizedFileName}`,
        x: 160,
        y: 190,
        status: 'idle',
        config: {
          language,
          script: String(content),
          sourceFileName: normalizedFileName,
          outputVariable: '',
          timeoutMs: 30000
        }
      },
      { id: 'node_end', type: 'end', name: '结束', description: '场景出口', x: 160, y: 320, status: 'idle', config: { resultType: 'success' } }
    ],
    edges: [
      { id: 'edge_start_script', sourceNodeId: 'node_start', sourceHandle: 'default', targetNodeId: 'node_imported_script', targetHandle: 'input', label: '开始', conditionExpression: '', status: 'idle' },
      { id: 'edge_script_end', sourceNodeId: 'node_imported_script', sourceHandle: 'default', targetNodeId: 'node_end', targetHandle: 'input', label: '完成', conditionExpression: '', status: 'idle' }
    ]
  };
}
