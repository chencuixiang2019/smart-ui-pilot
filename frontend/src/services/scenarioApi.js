import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

import { defaultScenarioModules } from './scenarioModules.js';

export const fallbackScenarioDesigner = {
  modules: defaultScenarioModules,
  metrics: [
    { label: '场景总数', value: '3', detail: '我的与团队资产', tone: 'blue' },
    { label: '已发布', value: '2', detail: '可进入执行中心', tone: 'green' },
    { label: '草稿', value: '1', detail: '待校验或补充', tone: 'orange' },
    { label: '可运行', value: '2', detail: '校验通过', tone: 'cyan' }
  ],
  scenarios: [
    {
      id: 'scn_order_checkout',
      name: '用户登录到下单场景',
      description: '由登录、搜索、购物车、下单支付 DSL 和登录状态分支组成',
      envId: 'env_test',
      owner: 'QA Lead',
      status: 'published',
      statusTone: 'ok',
      currentVersion: 'v3',
      validationStatus: 'passed',
      validationSummary: '校验通过：8 个节点，7 条连线',
      validationErrors: [],
      createdAt: '2026-06-18 10:30:00',
      updatedAt: '2026-07-03 09:00:00',
      nodes: [
        { id: 'node_start', type: 'start', name: '开始', description: '场景入口', x: 450, y: 44, status: 'ok', config: {} },
        { id: 'node_login', type: 'dsl', name: '用户登录', description: '登录流程 DSL', x: 414, y: 112, status: 'ok', config: { dslScriptId: 'dsl_rec_901', timeoutSeconds: 30, retryCount: 1, screenshotEnabled: true, continueOnFailure: false } },
        { id: 'node_login_state', type: 'condition', name: '登录状态', description: '根据登录结果进入主流程或失败处理', x: 440, y: 205, status: 'ok', config: { expression: '${login.success} == true', dataBinding: '${login}' } },
        { id: 'node_search', type: 'dsl', name: '搜索商品', description: '商品搜索 DSL', x: 414, y: 334, status: 'ok', config: { dslScriptId: 'dsl_search', timeoutSeconds: 30, retryCount: 1, screenshotEnabled: true, continueOnFailure: false } },
        { id: 'node_cart', type: 'dsl', name: '加入购物车', description: '购物车 DSL', x: 414, y: 432, status: 'ok', config: { dslScriptId: 'dsl_cart', timeoutSeconds: 30, retryCount: 1, screenshotEnabled: true, continueOnFailure: false } },
        { id: 'node_pay', type: 'dsl', name: '下单支付', description: '支付确认 DSL', x: 414, y: 530, status: 'warn', config: { dslScriptId: 'dsl_pay', timeoutSeconds: 45, retryCount: 0, screenshotEnabled: true, continueOnFailure: true } },
        { id: 'node_end', type: 'end', name: '结束', description: '场景出口', x: 450, y: 650, status: 'ok', config: {} },
        { id: 'node_login_failed', type: 'assertion', name: '登录失败处理', description: '断言提示并通知执行人', x: 660, y: 224, status: 'warn', config: { assertionName: 'toast_login_failed', continueOnFailure: false } }
      ],
      edges: [
        { id: 'edge_start_login', sourceNodeId: 'node_start', targetNodeId: 'node_login', label: '启动', conditionExpression: '', status: 'ok' },
        { id: 'edge_login_state', sourceNodeId: 'node_login', targetNodeId: 'node_login_state', label: '检查登录', conditionExpression: '', status: 'ok' },
        { id: 'edge_state_search', sourceNodeId: 'node_login_state', targetNodeId: 'node_search', label: '成功', conditionExpression: '${login.success} == true', status: 'ok' },
        { id: 'edge_search_cart', sourceNodeId: 'node_search', targetNodeId: 'node_cart', label: '商品存在', conditionExpression: '', status: 'ok' },
        { id: 'edge_cart_pay', sourceNodeId: 'node_cart', targetNodeId: 'node_pay', label: '购物车已更新', conditionExpression: '', status: 'ok' },
        { id: 'edge_pay_end', sourceNodeId: 'node_pay', targetNodeId: 'node_end', label: '支付确认页', conditionExpression: '', status: 'ok' },
        { id: 'edge_state_failed', sourceNodeId: 'node_login_state', targetNodeId: 'node_login_failed', label: '失败', conditionExpression: '${login.success} == false', status: 'warn' }
      ],
      versions: []
    },
    {
      id: 'scn_login_smoke',
      name: '登录冒烟场景',
      description: '覆盖登录主路径和首页断言',
      envId: 'env_test',
      owner: 'QA Lead',
      status: 'draft',
      statusTone: 'warn',
      currentVersion: '草稿',
      validationStatus: 'not_validated',
      validationSummary: '尚未校验',
      validationErrors: [],
      nodes: [
        { id: 'node_start', type: 'start', name: '开始', description: '场景入口', x: 160, y: 80, status: 'ok', config: {} },
        { id: 'node_login', type: 'dsl', name: '登录流程', description: '关联登录 DSL', x: 160, y: 190, status: 'warn', config: { dslScriptId: 'dsl_rec_901', timeoutSeconds: 30, retryCount: 1, screenshotEnabled: true, continueOnFailure: false } },
        { id: 'node_end', type: 'end', name: '结束', description: '场景出口', x: 160, y: 320, status: 'ok', config: {} }
      ],
      edges: [
        { id: 'edge_start_login', sourceNodeId: 'node_start', targetNodeId: 'node_login', label: '开始', conditionExpression: '', status: 'ok' },
        { id: 'edge_login_end', sourceNodeId: 'node_login', targetNodeId: 'node_end', label: '完成', conditionExpression: '', status: 'ok' }
      ],
      versions: []
    },
    {
      id: 'scn_member_profile',
      name: '会员资料回归场景',
      description: '组合资料编辑、权限断言和数据回滚',
      envId: 'env_test',
      owner: 'QA Lead',
      status: 'published',
      statusTone: 'ok',
      currentVersion: 'v1',
      validationStatus: 'passed',
      validationSummary: '校验通过：4 个节点，3 条连线',
      validationErrors: [],
      nodes: [
        { id: 'node_start', type: 'start', name: '开始', description: '场景入口', x: 120, y: 60, status: 'ok', config: {} },
        { id: 'node_profile', type: 'dsl', name: '编辑会员资料', description: '会员资料 DSL', x: 120, y: 160, status: 'ok', config: { dslScriptId: 'dsl_profile', timeoutSeconds: 30, retryCount: 1, screenshotEnabled: true, continueOnFailure: false } },
        { id: 'node_assert', type: 'assertion', name: '断言资料保存', description: '检查保存成功提示', x: 120, y: 280, status: 'ok', config: { assertionName: 'toast_success', continueOnFailure: false } },
        { id: 'node_end', type: 'end', name: '结束', description: '场景出口', x: 120, y: 400, status: 'ok', config: {} }
      ],
      edges: [
        { id: 'edge_start_profile', sourceNodeId: 'node_start', targetNodeId: 'node_profile', label: '启动', conditionExpression: '', status: 'ok' },
        { id: 'edge_profile_assert', sourceNodeId: 'node_profile', targetNodeId: 'node_assert', label: '提交后', conditionExpression: '', status: 'ok' },
        { id: 'edge_assert_end', sourceNodeId: 'node_assert', targetNodeId: 'node_end', label: '通过', conditionExpression: '', status: 'ok' }
      ],
      versions: []
    }
  ],
  selectedScenario: null,
  nodeLibrary: [
    { type: 'start', label: '开始', description: '场景唯一入口', icon: 'S', defaultName: '开始' },
    { type: 'dsl', label: 'DSL', description: '引用已审核 DSL 脚本', icon: 'D', defaultName: 'DSL 节点' },
    { type: 'condition', label: '条件', description: '按表达式分支', icon: 'C', defaultName: '条件判断' },
    { type: 'loop', label: '循环', description: '按数据集循环', icon: 'L', defaultName: '循环节点' },
    { type: 'parallel', label: '并行', description: '并发执行多个分支', icon: 'P', defaultName: '并行节点' },
    { type: 'assertion', label: '断言', description: '校验页面、接口或业务结果', icon: 'A', defaultName: '断言节点' },
    { type: 'end', label: '结束', description: '场景出口', icon: 'E', defaultName: '结束' }
  ],
  availableDslScripts: [
    { id: 'dsl_rec_901', name: '登录流程 DSL', status: 'published', currentVersion: 'v3', stepCount: 5 },
    { id: 'dsl_search', name: '商品搜索 DSL', status: 'published', currentVersion: 'v2', stepCount: 3 },
    { id: 'dsl_cart', name: '购物车 DSL', status: 'debugged', currentVersion: '草稿', stepCount: 4 },
    { id: 'dsl_pay', name: '支付确认 DSL', status: 'draft', currentVersion: '草稿', stepCount: 6 },
    { id: 'dsl_profile', name: '会员资料 DSL', status: 'published', currentVersion: 'v1', stepCount: 4 }
  ],
  availableRecordings: []
};

fallbackScenarioDesigner.selectedScenario = fallbackScenarioDesigner.scenarios[0];

function clone(value) {
  return JSON.parse(JSON.stringify(value));
}

function normalizeScenarioDesigner(data, fromFallback = false) {
  const scenarios = data?.scenarios || fallbackScenarioDesigner.scenarios;
  return {
    ...clone(fallbackScenarioDesigner),
    ...data,
    modules: data?.modules || clone(defaultScenarioModules),
    scenarios,
    selectedScenario: data?.selectedScenario || scenarios[0] || null,
    nodeLibrary: data?.nodeLibrary || fallbackScenarioDesigner.nodeLibrary,
    availableDslScripts: data?.availableDslScripts || fallbackScenarioDesigner.availableDslScripts,
    availableRecordings: data?.availableRecordings || fallbackScenarioDesigner.availableRecordings,
    metrics: data?.metrics || fallbackScenarioDesigner.metrics,
    fromFallback
  };
}

async function unwrap(response) {
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    payload = null;
  }
  if (!response.ok) {
    const error = new Error(payload?.message || `scenario api failed: ${response.status}`);
    error.status = response.status;
    throw error;
  }
  if (payload?.success === false) {
    throw new Error(payload.message || '场景接口处理失败');
  }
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

export async function fetchScenarioDesigner(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher('/api/scenarios', {
      headers: { Accept: 'application/json' }
    }));
    return normalizeScenarioDesigner(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeScenarioDesigner(fallbackScenarioDesigner, true);
  }
}

export async function fetchScenario(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function createScenario(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/scenarios', jsonOptions('POST', input)));
}

export async function createScenarioModule(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/scenarios/modules', jsonOptions('POST', input)));
}

export async function saveScenario(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}`, jsonOptions('PUT', input)));
}

export async function validateScenario(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}/validate`, jsonOptions('POST', {})));
}

export async function runScenario(id, input = {}, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}/run`, jsonOptions('POST', input)));
}

export async function publishScenario(id, input = {}, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}/publish`, jsonOptions('POST', input)));
}

export async function fetchScenarioVersions(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}/versions`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function copyScenario(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}/copy`, jsonOptions('POST', {})));
}

export async function fetchScenarioRunLogs(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}/run-logs`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function deleteScenario(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/scenarios/${id}`, {
    method: 'DELETE',
    headers: { Accept: 'application/json' }
  }));
}
