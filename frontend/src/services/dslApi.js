import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackDslDesigner = {
  scripts: [
    {
      id: 'dsl_rec_901',
      name: '登录流程 DSL',
      recordingId: 'rec_901',
      sourceType: 'recording',
      format: 'json',
      status: 'published',
      statusTone: 'ok',
      stepCount: 5,
      validationStatus: 'passed',
      currentVersion: 'v3',
      owner: 'QA Lead',
      linkedScenarioCount: 3,
      updatedAt: '2026-06-18 10:30:00',
      content: `{
  "scriptId": "dsl_rec_901",
  "name": "登录流程 DSL",
  "steps": [
    {"action": "navigate", "target": "\${baseUrl}/login", "value": ""},
    {"action": "input", "target": "#username", "value": "\${user.username}"},
    {"action": "input", "target": "#password", "value": "\${user.password}"},
    {"action": "click", "target": "#loginBtn", "value": ""},
    {"action": "assert", "target": "page_title", "value": "首页"}
  ]
}`
    },
    { id: 'dsl_search', name: '商品搜索 DSL', format: 'json', status: 'draft', statusTone: 'warn', stepCount: 3, validationStatus: 'not_validated', owner: 'QA Lead', linkedScenarioCount: 1 },
    { id: 'dsl_cart', name: '购物车 DSL', format: 'yaml', status: 'debugged', statusTone: 'run', stepCount: 4, validationStatus: 'passed', owner: 'QA Lead', linkedScenarioCount: 2 }
  ],
  selectedScript: null,
  componentLibrary: [
    {
      group: 'basic',
      title: '基础操作',
      items: [
        { action: 'navigate', label: '打开页面', snippet: '{"action":"navigate","target":"${baseUrl}/login","value":""}' },
        { action: 'click', label: '点击元素', snippet: '{"action":"click","target":"#loginBtn","value":""}' },
        { action: 'input', label: '输入文本', snippet: '{"action":"input","target":"#username","value":"${user.username}"}' },
        { action: 'select', label: '选择下拉项', snippet: '{"action":"select","target":"#city","value":"上海"}' },
        { action: 'wait', label: '等待', snippet: '{"action":"wait","target":"networkidle","value":"3000"}' },
        { action: 'assert', label: '断言', snippet: '{"action":"assert","target":"page_title","value":"首页"}' }
      ]
    },
    {
      group: 'advanced',
      title: '高级操作',
      items: [
        { action: 'condition', label: '条件分支', snippet: '{"action":"condition","target":"${user.role} == \\"vip\\"","value":""}' },
        { action: 'loop', label: '循环', snippet: '{"action":"loop","target":"dataset.loginData","value":""}' },
        { action: 'variable', label: '变量赋值', snippet: '{"action":"variable","target":"token","value":"${response.token}"}' },
        { action: 'api', label: '接口调用', snippet: '{"action":"api","target":"GET /api/user/profile","value":""}' }
      ]
    }
  ],
  variables: [
    { name: 'baseUrl', type: 'String', value: 'https://test.shop.com' },
    { name: 'user', type: 'Object', value: '账号池用户' },
    { name: 'token', type: 'String', value: '运行时令牌' },
    { name: 'timestamp', type: 'Number', value: '当前时间戳' }
  ],
  datasets: [
    { name: 'loginData', rowCount: 8, owner: 'QA Lead' },
    { name: 'userData', rowCount: 24, owner: '测试平台' },
    { name: 'cartSkuData', rowCount: 12, owner: '商品团队' }
  ],
  assertions: [
    { name: 'page_title', type: 'title', expression: 'expect(page).to_have_title' },
    { name: 'toast_success', type: 'text', expression: "locator('.toast').contains" },
    { name: 'api_status_ok', type: 'api', expression: 'response.status == 200' }
  ]
};

fallbackDslDesigner.selectedScript = fallbackDslDesigner.scripts[0];

function normalizeDslDesigner(data, fromFallback = false) {
  const scripts = data?.scripts || fallbackDslDesigner.scripts;
  return {
    ...fallbackDslDesigner,
    ...data,
    scripts,
    selectedScript: data?.selectedScript || scripts[0] || null,
    componentLibrary: data?.componentLibrary || fallbackDslDesigner.componentLibrary,
    variables: data?.variables || fallbackDslDesigner.variables,
    datasets: data?.datasets || fallbackDslDesigner.datasets,
    assertions: data?.assertions || fallbackDslDesigner.assertions,
    fromFallback
  };
}

async function unwrap(response) {
  if (!response.ok) {
    const error = new Error(`dsl api failed: ${response.status}`);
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

export async function fetchDslDesigner(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher('/api/dsl-scripts', {
      headers: { Accept: 'application/json' }
    }));
    return normalizeDslDesigner(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeDslDesigner(fallbackDslDesigner, true);
  }
}

export async function fetchDslScript(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/dsl-scripts/${id}`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function createDslScript(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/dsl-scripts', jsonOptions('POST', input)));
}

export async function saveDslScript(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/dsl-scripts/${id}`, jsonOptions('PUT', input)));
}

export async function formatDslScript(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/dsl-scripts/${id}/format`, jsonOptions('POST', input)));
}

export async function validateDslScript(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/dsl-scripts/${id}/validate`, jsonOptions('POST', input)));
}

export async function debugDslScript(id, input = {}, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/dsl-scripts/${id}/debug`, jsonOptions('POST', input)));
}

export async function publishDslScript(id, input = {}, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/dsl-scripts/${id}/publish`, jsonOptions('POST', input)));
}

export async function fetchDslVersions(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/dsl-scripts/${id}/versions`, {
    headers: { Accept: 'application/json' }
  }));
}
