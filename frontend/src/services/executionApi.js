import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackExecutionCenter = {
  tabs: [
    { key: 'immediate', label: '即时任务', description: '手动创建并立即进入 Worker 队列的任务' },
    { key: 'scheduled', label: '定时任务', description: '按 Cron 或固定时间触发的回归任务' },
    { key: 'history', label: '执行历史', description: '近 30 天已完成、失败或取消的任务' }
  ],
  metrics: [
    { label: '运行中', value: '1', detail: '平均耗时 6m 12s', tone: 'blue' },
    { label: '已完成', value: '1', detail: '今日完成任务', tone: 'green' },
    { label: '失败', value: '1', detail: '待处理失败入口', tone: 'red' },
    { label: '通过率', value: '50.0%', detail: '按今日完成任务计算', tone: 'cyan' }
  ],
  tasks: [
    {
      id: 'exec_login_regression',
      name: '登录回归测试',
      taskType: 'immediate',
      appId: 'app_shop',
      appName: '电商系统',
      scenarioId: 'scn_login_smoke',
      scenarioName: '用户登录场景',
      envId: 'env_test',
      environmentName: 'test',
      datasetId: 'dataset_login',
      executor: '张三',
      browser: 'chromium',
      retryCount: 1,
      notifyOnFailure: true,
      scheduleCron: '',
      status: 'running',
      statusLabel: '运行中',
      statusTone: 'run',
      startTime: '10:30',
      endTime: '',
      duration: '2m 36s',
      progress: 42,
      currentStepIndex: 8,
      totalSteps: 18,
      currentStepName: '输入用户名 admin',
      passRate: '-',
      reportId: '',
      failureReason: '',
      screenshot: 'login-page',
      steps: [
        { id: 'step_open', stepNo: 1, name: '打开页面', action: 'page.goto(startUrl)', status: 'passed', statusTone: 'ok', duration: '1.2s', screenshot: 'login-page', domSnapshot: 'dom_open', errorMessage: '' },
        { id: 'step_account', stepNo: 2, name: '输入用户名', action: "locator('#username').fill(account.username)", status: 'passed', statusTone: 'ok', duration: '0.5s', screenshot: 'login-user', domSnapshot: 'dom_account', errorMessage: '' },
        { id: 'step_password', stepNo: 3, name: '输入密码', action: "locator('#password').fill(account.password)", status: 'passed', statusTone: 'ok', duration: '0.4s', screenshot: 'login-password', domSnapshot: 'dom_password', errorMessage: '' },
        { id: 'step_submit', stepNo: 4, name: '点击登录', action: "locator('#loginBtn').click()", status: 'running', statusTone: 'run', duration: '1.0s', screenshot: 'login-submit', domSnapshot: 'dom_submit', errorMessage: '' },
        { id: 'step_search_assert', stepNo: 5, name: '断言搜索结果', action: "expect(locator('.sku-list')).toBeVisible()", status: 'pending', statusTone: 'gray', duration: '-', screenshot: 'search-failure', domSnapshot: 'dom_failure', errorMessage: '' }
      ],
      logs: [
        { timestamp: '10:30:15', level: 'info', message: '开始执行任务 登录回归测试' },
        { timestamp: '10:30:16', level: 'info', message: '打开页面 https://test.shop.com/login' },
        { timestamp: '10:30:18', level: 'info', message: '输入用户名 admin' },
        { timestamp: '10:30:19', level: 'info', message: '等待密码输入框可见' }
      ]
    },
    { id: 'exec_order_checkout', name: '下单流程测试', taskType: 'history', appId: 'app_shop', appName: '电商系统', scenarioId: 'scn_order_checkout', scenarioName: '下单场景', envId: 'env_test', environmentName: 'test', datasetId: 'dataset_order', executor: '李四', browser: 'chromium', retryCount: 1, notifyOnFailure: true, scheduleCron: '', status: 'success', statusLabel: '已完成', statusTone: 'ok', startTime: '10:10', endTime: '10:18', duration: '8m 02s', progress: 100, currentStepIndex: 24, totalSteps: 24, currentStepName: '生成报告', passRate: '100%', reportId: 'report_order_checkout', failureReason: '', screenshot: 'order-success', steps: [], logs: [{ timestamp: '10:18:02', level: 'info', message: '全部步骤通过，报告已生成。' }] },
    { id: 'exec_search_goods', name: '搜索商品测试', taskType: 'immediate', appId: 'app_shop', appName: '电商系统', scenarioId: 'scn_search_goods', scenarioName: '搜索场景', envId: 'env_test', environmentName: 'test', datasetId: 'dataset_search', executor: '王五', browser: 'chromium', retryCount: 1, notifyOnFailure: true, scheduleCron: '', status: 'failed', statusLabel: '失败', statusTone: 'bad', startTime: '10:05', endTime: '10:09', duration: '4m 18s', progress: 68, currentStepIndex: 11, totalSteps: 16, currentStepName: '断言搜索结果列表', passRate: '68%', reportId: '', failureReason: '搜索结果断言失败：.sku-list 未出现', screenshot: 'search-failure', steps: [], logs: [{ timestamp: '10:09:18', level: 'error', message: '搜索结果断言失败，已保存截图和 DOM 快照。' }] },
    { id: 'exec_daily_regression', name: '核心链路每日回归', taskType: 'scheduled', appId: 'app_shop', appName: '电商系统', scenarioId: 'scn_order_checkout', scenarioName: '下单场景', envId: 'env_test', environmentName: 'test', datasetId: 'dataset_regression', executor: 'QA Bot', browser: 'chromium', retryCount: 1, notifyOnFailure: true, scheduleCron: '0 0 9 * * ?', status: 'pending', statusLabel: '待执行', statusTone: 'warn', startTime: '明日 09:00', endTime: '', duration: '', progress: 0, currentStepIndex: 0, totalSteps: 24, currentStepName: '等待调度触发', passRate: '-', reportId: '', failureReason: '', screenshot: 'schedule-waiting', steps: [], logs: [{ timestamp: '09:00:00', level: 'info', message: '定时任务已排队，等待触发。' }] }
  ],
  selectedTask: null,
  appOptions: [
    { value: 'app_shop', label: '电商系统' },
    { value: 'app_member', label: '会员系统' },
    { value: 'app_admin', label: '后台系统' }
  ],
  environmentOptions: [
    { value: 'env_test', label: 'test' },
    { value: 'env_staging', label: 'staging' },
    { value: 'env_prod', label: 'prod' }
  ],
  scenarioOptions: [
    { value: 'scn_login_smoke', label: '用户登录场景' },
    { value: 'scn_order_checkout', label: '下单场景' },
    { value: 'scn_search_goods', label: '搜索场景' },
    { value: 'scn_member_profile', label: '会员资料场景' }
  ],
  executorOptions: [
    { value: '张三', label: '张三' },
    { value: '李四', label: '李四' },
    { value: '王五', label: '王五' },
    { value: '赵六', label: '赵六' },
    { value: 'QA Bot', label: 'QA Bot' }
  ]
};

fallbackExecutionCenter.selectedTask = fallbackExecutionCenter.tasks[0];

function clone(value) {
  return JSON.parse(JSON.stringify(value));
}

function labelOf(options = [], value, fallback = value) {
  return options.find((item) => item.value === value)?.label || fallback || '';
}

function scenarioTaskStatus(scenario, executionTask) {
  if (executionTask?.status) {
    return {
      status: executionTask.status,
      statusLabel: executionTask.statusLabel || statusLabel(executionTask.status),
      statusTone: executionTask.statusTone || statusTone(executionTask.status)
    };
  }
  if (scenario?.runStatus === 'queued' || scenario?.runStatus === 'running') {
    return { status: 'running', statusLabel: '运行中', statusTone: 'run' };
  }
  if (scenario?.runStatus === 'success') {
    return { status: 'success', statusLabel: '已完成', statusTone: 'ok' };
  }
  if (scenario?.runStatus === 'failed') {
    return { status: 'failed', statusLabel: '失败', statusTone: 'bad' };
  }
  return { status: 'pending', statusLabel: '待执行', statusTone: 'warn' };
}

function statusLabel(status) {
  if (status === 'running') return '运行中';
  if (status === 'success') return '已完成';
  if (status === 'failed') return '失败';
  if (status === 'canceled') return '已取消';
  return '待执行';
}

function statusTone(status) {
  if (status === 'running') return 'run';
  if (status === 'success') return 'ok';
  if (status === 'failed') return 'bad';
  if (status === 'canceled') return 'gray';
  return 'warn';
}

function findScenarioExecutionTask(scenario, executionTasks = []) {
  if (scenario.executionTaskId) {
    const direct = executionTasks.find((task) => task.id === scenario.executionTaskId);
    if (direct) return direct;
    if (scenario.runStatus && ['success', 'failed', 'running', 'queued'].includes(scenario.runStatus)) {
      return null;
    }
  }
  return executionTasks.find((task) => task.scenarioId === scenario.id && ['running', 'pending'].includes(task.status))
    || executionTasks.find((task) => task.scenarioId === scenario.id)
    || null;
}

function nodeStatusTone(status) {
  if (status === 'passed') return 'ok';
  if (status === 'failed') return 'bad';
  if (status === 'running') return 'run';
  if (status === 'skipped') return 'gray';
  return statusTone(status);
}

function normalizeNodeExecutionStatus(node, runLog, scenario) {
  const rawStatus = runLog?.status || node?.status || '';
  if (['ok', 'passed', 'success'].includes(rawStatus)) return 'passed';
  if (['bad', 'failed', 'failure'].includes(rawStatus)) return 'failed';
  if (['run', 'running'].includes(rawStatus)) return 'running';
  if (rawStatus === 'skipped') return 'skipped';
  if (rawStatus === 'queued') return 'queued';
  if (rawStatus === 'pending') return 'pending';
  if (node?.type === 'start') return 'passed';
  return ['queued', 'running'].includes(scenario?.runStatus) ? 'queued' : 'pending';
}

function formatDuration(durationMs) {
  const value = Number(durationMs);
  if (!Number.isFinite(value) || value <= 0) return '-';
  if (value < 1000) return `${value}ms`;
  return `${(value / 1000).toFixed(1)}s`;
}

function configValue(node, key, fallback = '') {
  const value = node?.config?.[key];
  return value === undefined || value === null || value === '' ? fallback : value;
}

function scenarioNodeAction(node) {
  if (!node) return 'node.run()';
  if (node.type === 'start') return node.description || 'scenario.start()';
  if (node.type === 'end') return `scenario.end(${configValue(node, 'resultType', 'success')})`;
  if (node.type === 'recording') return `recording(${configValue(node, 'recordingId', node.name || node.id)})`;
  if (node.type === 'condition') return `condition(${configValue(node, 'expression', node.description || node.name)})`;
  if (node.type === 'wait') return `wait(${configValue(node, 'delayMs', configValue(node, 'timeoutMs', 0))}ms)`;
  if (node.type === 'loop') return `loop(${configValue(node, 'count', configValue(node, 'datasetId', node.name))})`;
  if (node.type === 'script') return `${configValue(node, 'language', 'script')} script`;
  if (node.type === 'assertion') return `assert(${configValue(node, 'assertionName', configValue(node, 'expression', node.name))})`;
  return node.description || node.type || 'node.run()';
}

function nodesInScenarioOrder(scenario) {
  const nodes = Array.isArray(scenario?.nodes) ? scenario.nodes : [];
  const edges = Array.isArray(scenario?.edges) ? scenario.edges : [];
  if (!nodes.length || !edges.length) return nodes;

  const nodeById = new Map(nodes.map((node) => [node.id, node]));
  const startNode = nodes.find((node) => node.type === 'start') || nodes[0];
  const ordered = [];
  const visited = new Set();
  const queue = [startNode.id];

  while (queue.length) {
    const id = queue.shift();
    const node = nodeById.get(id);
    if (!node || visited.has(id)) continue;
    visited.add(id);
    ordered.push(node);
    edges
      .filter((edge) => edge.sourceNodeId === id && nodeById.has(edge.targetNodeId))
      .forEach((edge) => queue.push(edge.targetNodeId));
  }

  nodes.forEach((node) => {
    if (!visited.has(node.id)) ordered.push(node);
  });
  return ordered;
}

function buildScenarioExecutionSteps(scenario) {
  const runLogByNodeId = new Map((scenario?.runLogs || []).map((log) => [log.nodeId, log]));
  return nodesInScenarioOrder(scenario).map((node, index) => {
    const runLog = runLogByNodeId.get(node.id);
    const status = normalizeNodeExecutionStatus(node, runLog, scenario);
    return {
      id: node.id || `scenario-step-${index + 1}`,
      stepNo: index + 1,
      name: runLog?.nodeName || node.name || node.id || `节点 ${index + 1}`,
      action: scenarioNodeAction(node),
      status,
      statusTone: nodeStatusTone(status),
      duration: formatDuration(runLog?.durationMs),
      screenshot: runLog?.screenshot || '',
      domSnapshot: runLog?.domSnapshot || '',
      errorMessage: status === 'failed' ? (runLog?.message || node.description || '节点执行失败') : ''
    };
  });
}

function buildScenarioExecutionLogs(scenario, matchedTask) {
  if (Array.isArray(scenario?.runLogs) && scenario.runLogs.length) {
    return scenario.runLogs.map((log, index) => ({
      timestamp: log.finishedAt || log.startedAt || matchedTask?.startTime || '-',
      level: log.status === 'failed' ? 'error' : (log.status === 'queued' ? 'info' : 'info'),
      message: `${log.nodeName || `节点 ${index + 1}`}：${log.message || log.status || '等待执行'}`
    }));
  }
  return matchedTask?.logs || [];
}

function currentScenarioStepName(steps, fallback = '等待执行场景') {
  const running = steps.find((step) => step.status === 'running');
  if (running) return running.name;
  const failed = steps.find((step) => step.status === 'failed');
  if (failed) return failed.name;
  const waiting = steps.find((step) => ['queued', 'pending'].includes(step.status) && step.action !== 'scenario.start()');
  if (waiting) return waiting.name;
  return steps.length ? steps[steps.length - 1].name : fallback;
}

function currentScenarioStepIndex(steps, fallback = 0) {
  const active = steps.find((step) => ['running', 'queued', 'pending', 'failed'].includes(step.status));
  if (active) return active.stepNo - 1;
  const passedCount = steps.filter((step) => step.status === 'passed').length;
  return passedCount || fallback;
}

function scenarioProgress(steps, matchedTask) {
  if (Number(matchedTask?.progress) > 0) return matchedTask.progress;
  if (!steps.length) return 0;
  const passedCount = steps.filter((step) => step.status === 'passed').length;
  return Math.round((passedCount / steps.length) * 100);
}

function scenarioExecutionArtifacts(scenario, matchedTask) {
  const taskId = matchedTask?.id || scenario?.executionTaskId || '';
  const hasRealScreenshot = matchedTask?.screenshot && matchedTask.screenshot !== 'schedule-waiting';
  return {
    screenshot: hasRealScreenshot ? matchedTask.screenshot : (taskId ? `artifacts/execution/${taskId}/final-screenshot.png` : ''),
    videoPath: matchedTask?.videoPath || matchedTask?.videoUrl || matchedTask?.video || (taskId ? `artifacts/execution/${taskId}/execution-video.webm` : ''),
    reportId: matchedTask?.reportId || (taskId ? `report_${taskId}` : '')
  };
}

export function buildScenarioExecutionTasks(scenarios = [], executionTasks = [], options = {}) {
  return scenarios.map((scenario) => {
    const matchedTask = findScenarioExecutionTask(scenario, executionTasks);
    const state = scenarioTaskStatus(scenario, matchedTask);
    const envId = matchedTask?.envId || scenario.lastRunEnvId || scenario.envId || 'env_test';
    const owner = matchedTask?.executor || scenario.owner || 'admin';
    const scenarioSteps = buildScenarioExecutionSteps(scenario);
    const steps = scenarioSteps.length ? scenarioSteps : (matchedTask?.steps || []);
    const logs = buildScenarioExecutionLogs(scenario, matchedTask);
    const artifacts = scenarioExecutionArtifacts(scenario, matchedTask);
    const hasScenarioRun = Boolean(matchedTask?.id || scenario.executionTaskId || scenario.runStatus);
    const nodeCount = steps.length || (Array.isArray(scenario.nodes) ? scenario.nodes.length : 0);
    return {
      ...(matchedTask || {}),
      id: matchedTask?.id || `scenario:${scenario.id}`,
      sourceType: 'scenario',
      taskType: 'immediate',
      name: scenario.name,
      appId: matchedTask?.appId || scenario.appId || 'app_shop',
      appName: matchedTask?.appName || '',
      scenarioId: scenario.id,
      scenarioName: scenario.name,
      scenarioDescription: scenario.description || scenario.validationSummary || '',
      executionTaskId: matchedTask?.id || scenario.executionTaskId || '',
      envId,
      environmentName: matchedTask?.environmentName || labelOf(options.environmentOptions, envId, envId),
      datasetId: matchedTask?.datasetId || scenario.lastRunDatasetId || 'loginData',
      executor: owner,
      status: state.status,
      statusLabel: state.statusLabel,
      statusTone: state.statusTone,
      startTime: matchedTask?.startTime || scenario.updatedAt || '-',
      progress: hasScenarioRun ? scenarioProgress(steps, matchedTask) : (matchedTask?.progress || 0),
      currentStepIndex: hasScenarioRun ? currentScenarioStepIndex(steps, matchedTask?.currentStepIndex || 0) : (matchedTask?.currentStepIndex || 0),
      totalSteps: nodeCount || matchedTask?.totalSteps || 0,
      currentStepName: hasScenarioRun && scenarioSteps.length ? currentScenarioStepName(steps, matchedTask?.currentStepName) : (matchedTask?.currentStepName || '等待执行场景'),
      screenshot: artifacts.screenshot,
      videoPath: artifacts.videoPath,
      reportId: artifacts.reportId,
      steps,
      logs,
      canExecuteScenario: true,
      canPauseScenario: state.status === 'running' && Boolean(matchedTask?.id || scenario.executionTaskId)
    };
  });
}

function normalizeExecutionCenter(data, fromFallback = false) {
  const seed = clone(fallbackExecutionCenter);
  const tasks = data?.tasks || seed.tasks;
  return {
    ...seed,
    ...data,
    tabs: data?.tabs || seed.tabs,
    metrics: data?.metrics || seed.metrics,
    tasks,
    selectedTask: data?.selectedTask || tasks[0] || null,
    appOptions: data?.appOptions || seed.appOptions,
    environmentOptions: data?.environmentOptions || seed.environmentOptions,
    scenarioOptions: data?.scenarioOptions || seed.scenarioOptions,
    executorOptions: data?.executorOptions || seed.executorOptions,
    fromFallback
  };
}

async function unwrap(response) {
  if (!response.ok) {
    const error = new Error(`execution api failed: ${response.status}`);
    error.status = response.status;
    throw error;
  }
  const payload = await response.json();
  return payload?.success ? payload.data : payload;
}

function jsonOptions(method, body) {
  return {
    method,
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json'
    },
    body: body === undefined ? undefined : JSON.stringify(body)
  };
}

export async function fetchExecutionCenter(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher('/api/execution-tasks', {
      headers: { Accept: 'application/json' }
    }));
    return normalizeExecutionCenter(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeExecutionCenter(fallbackExecutionCenter, true);
  }
}

export async function fetchExecutionTask(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/execution-tasks/${id}`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function createExecutionTask(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/execution-tasks', jsonOptions('POST', input)));
}

export async function cancelExecutionTask(id, input = {}, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/execution-tasks/${id}/cancel`, jsonOptions('POST', input)));
}

export async function rerunExecutionTask(id, input = {}, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/execution-tasks/${id}/rerun`, jsonOptions('POST', input)));
}

export async function fetchExecutionLogs(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/execution-tasks/${id}/logs`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function analyzeExecutionFailure(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/healing/analyze', jsonOptions('POST', input)));
}
