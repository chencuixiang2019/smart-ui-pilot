import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackDataCenter = {
  tabs: [
    { key: 'applications', label: '被测应用', description: '维护录制和执行可选择的应用' },
    { key: 'environments', label: '执行环境', description: '维护 test、staging、prod 等执行环境' },
    { key: 'authStates', label: '登录态', description: '保存并复用 Playwright 登录状态' },
    { key: 'accounts', label: '账号池', description: '集中维护测试账号' },
    { key: 'variables', label: '环境变量', description: '按环境维护运行变量' },
    { key: 'scriptVariables', label: '脚本变量', description: '按录制脚本维护变量定义、环境绑定和执行预检' },
    { key: 'datasets', label: '数据集', description: '导入与生成测试数据' },
    { key: 'mock', label: 'Mock 数据', description: '接口模拟与异常场景' },
    { key: 'ai', label: 'AI 数据生成', description: '按字段描述生成数据' }
  ],
  metrics: [
    { label: '被测应用', value: '3', detail: '录制和执行共用', tone: 'blue' },
    { label: '执行环境', value: '3', detail: '环境变量归属', tone: 'green' },
    { label: '账号数', value: '5', detail: '可分配给录制和执行', tone: 'blue' },
    { label: '环境变量', value: '4', detail: '含敏感变量', tone: 'green' },
    { label: '数据集', value: '3', detail: '账号、订单、边界', tone: 'cyan' },
    { label: 'Mock 规则', value: '2', detail: '正常与异常响应', tone: 'orange' },
    { label: '审计记录', value: '0', detail: '敏感值查看', tone: 'red' }
  ],
  applications: [
    { id: 'app_001', value: 'app_001', label: '电商系统', owner: 'QA Lead', description: '核心交易链路', status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' },
    { id: 'app_member', value: 'app_member', label: '会员系统', owner: 'QA Lead', description: '会员资料和权益链路', status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' },
    { id: 'app_admin', value: 'app_admin', label: '后台系统', owner: 'QA Lead', description: '运营后台链路', status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' }
  ],
  executionEnvironments: [
    { id: 'env_test', value: 'env_test', label: 'test', baseUrl: 'https://test.shop.com', description: '测试环境', status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' },
    { id: 'env_staging', value: 'env_staging', label: 'staging', baseUrl: 'https://staging.shop.com', description: '预发环境', status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' },
    { id: 'env_prod', value: 'env_prod', label: 'prod', baseUrl: 'https://shop.com', description: '生产只读巡检', status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' }
  ],
  authProfiles: [],
  accounts: [
    { id: 'acc_admin', username: 'admin', passwordMasked: '******', role: '管理员', tags: 'admin', status: 'enabled', statusTone: 'ok', encrypted: true, updatedAt: '2026-07-03 09:00:00' },
    { id: 'acc_test01', username: 'test01', passwordMasked: '******', role: '普通用户', tags: 'buyer', status: 'enabled', statusTone: 'ok', encrypted: true, updatedAt: '2026-07-03 09:00:00' },
    { id: 'acc_test02', username: 'test02', passwordMasked: '******', role: '普通用户', tags: 'guest', status: 'enabled', statusTone: 'ok', encrypted: true, updatedAt: '2026-07-03 09:00:00' },
    { id: 'acc_user01', username: 'user01', passwordMasked: '******', role: '普通用户', tags: 'vip', status: 'enabled', statusTone: 'ok', encrypted: true, updatedAt: '2026-07-03 09:00:00' },
    { id: 'acc_user02', username: 'user02', passwordMasked: '******', role: '普通用户', tags: 'buyer', status: 'disabled', statusTone: 'bad', encrypted: true, updatedAt: '2026-07-03 09:00:00' }
  ],
  environmentVariables: [
    { id: 'var_baseUrl', environmentId: 'env_test', key: 'baseUrl', value: 'http://test.shop.com', type: 'url', secret: false, status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' },
    { id: 'var_apiUrl', environmentId: 'env_test', key: 'apiUrl', value: 'https://api.test.shop.com', type: 'url', secret: false, status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' },
    { id: 'var_timeout', environmentId: 'all', key: 'timeout', value: '30000', type: 'number', secret: false, status: 'enabled', statusTone: 'ok', updatedAt: '2026-07-03 09:00:00' },
    { id: 'var_token', environmentId: 'env_staging', key: 'token', value: '******', type: 'string', secret: true, status: 'rotation_due', statusTone: 'warn', updatedAt: '2026-07-03 09:00:00' }
  ],
  datasets: [
    { id: 'ds_login', name: 'loginData', type: '用户数据', recordCount: 120, reference: '5 个 DSL', owner: 'QA Lead', status: 'enabled', statusTone: 'ok', previewRecords: [{ username: 'test01', role: 'buyer' }] },
    { id: 'ds_order', name: 'orderData', type: '订单数据', recordCount: 80, reference: '3 个场景', owner: 'QA Lead', status: 'enabled', statusTone: 'ok', previewRecords: [{ sku: 'iphone-15', quantity: 1 }] },
    { id: 'ds_edge', name: 'edgeCaseData', type: '边界数据', recordCount: 42, reference: '2 个 DSL', owner: 'QA Lead', status: 'reviewing', statusTone: 'warn', previewRecords: [{ username: '', role: 'guest' }] }
  ],
  mockRules: [
    { id: 'mock_order_create', method: 'POST', path: '/api/order/create', matchRule: 'body.sku exists', responseCode: 200, responseBody: '{"orderId":"MOCK_ORDER"}', delayMs: 120, hitCount: 89, status: 'enabled', statusTone: 'ok' },
    { id: 'mock_pay_status', method: 'GET', path: '/api/pay/status', matchRule: 'query.orderId exists', responseCode: 500, responseBody: '{"message":"pay timeout"}', delayMs: 300, hitCount: 12, status: 'scenario', statusTone: 'warn' }
  ],
  aiGenerationPresets: [
    {
      targetDatasetId: 'ds_login',
      businessObject: '电商用户账号',
      generateCount: 50,
      dataType: 'normal_boundary',
      fieldDescription: 'username: 6-12 位字母数字；password: 强密码；role: buyer/vip/guest；phone: 中国手机号。'
    }
  ],
  auditLogs: []
};

function normalizeDataCenter(data, fromFallback = false) {
  const sourceTabs = data?.tabs || fallbackDataCenter.tabs;
  const tabs = sourceTabs.some((tab) => tab.key === 'authStates')
    ? sourceTabs
    : [
        ...sourceTabs.slice(0, 2),
        fallbackDataCenter.tabs.find((tab) => tab.key === 'authStates'),
        ...sourceTabs.slice(2)
      ];
  return {
    ...structuredCloneFallback(fallbackDataCenter),
    ...data,
    tabs,
    metrics: data?.metrics || fallbackDataCenter.metrics,
    applications: data?.applications || fallbackDataCenter.applications,
    executionEnvironments: data?.executionEnvironments || fallbackDataCenter.executionEnvironments,
    authProfiles: data?.authProfiles || fallbackDataCenter.authProfiles,
    accounts: data?.accounts || fallbackDataCenter.accounts,
    environmentVariables: data?.environmentVariables || fallbackDataCenter.environmentVariables,
    datasets: data?.datasets || fallbackDataCenter.datasets,
    mockRules: data?.mockRules || fallbackDataCenter.mockRules,
    aiGenerationPresets: data?.aiGenerationPresets || fallbackDataCenter.aiGenerationPresets,
    auditLogs: data?.auditLogs || fallbackDataCenter.auditLogs,
    fromFallback
  };
}

function structuredCloneFallback(value) {
  return JSON.parse(JSON.stringify(value));
}

async function unwrap(response) {
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    payload = null;
  }
  if (!response.ok) {
    const error = new Error(payload?.message || `data api failed: ${response.status}`);
    error.status = response.status;
    throw error;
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

export async function fetchDataCenter(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher('/api/data-management', {
      headers: { Accept: 'application/json' }
    }));
    return normalizeDataCenter(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeDataCenter(fallbackDataCenter, true);
  }
}

export async function fetchTestAccounts(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/test-accounts', {
    headers: { Accept: 'application/json' }
  }));
}

export async function fetchTestApplications(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/test-applications', {
    headers: { Accept: 'application/json' }
  }));
}

export async function createTestApplication(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/test-applications', jsonOptions('POST', input)));
}

export async function updateTestApplication(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/test-applications/${id}`, jsonOptions('PUT', input)));
}

export async function deleteTestApplication(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/test-applications/${id}`, jsonOptions('DELETE')));
}

export async function fetchExecutionEnvironments(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/execution-environments', {
    headers: { Accept: 'application/json' }
  }));
}

export async function createExecutionEnvironment(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/execution-environments', jsonOptions('POST', input)));
}

export async function updateExecutionEnvironment(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/execution-environments/${id}`, jsonOptions('PUT', input)));
}

export async function deleteExecutionEnvironment(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/execution-environments/${id}`, jsonOptions('DELETE')));
}

export async function fetchAuthStates(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/auth-states', {
    headers: { Accept: 'application/json' }
  }));
}

export async function createAuthState(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/auth-states', jsonOptions('POST', input)));
}

export async function uploadAuthStateScript(id, file, fetcher = apiFetch) {
  if (!file) {
    throw new Error('请选择 Playwright Python 登录脚本');
  }
  const formData = new FormData();
  formData.append('file', file, file.name || 'login.py');
  return unwrap(await fetcher(`/api/auth-states/${id}/script`, {
    method: 'POST',
    headers: { Accept: 'application/json' },
    body: formData
  }));
}

export async function captureAuthState(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/auth-states/${id}/capture`, jsonOptions('POST')));
}

export async function validateAuthState(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/auth-states/${id}/validate`, jsonOptions('POST')));
}

export async function updateAuthStateStatus(id, status, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/auth-states/${id}/status`, jsonOptions('PUT', { status })));
}

export async function deleteAuthState(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/auth-states/${id}`, jsonOptions('DELETE')));
}

export function filterUsableAuthProfiles(profiles = [], appId = '', envId = '') {
  return profiles.filter((profile) => {
    return profile?.status === 'valid'
      && profile.stateAvailable === true
      && profile.appId === appId
      && profile.envId === envId;
  });
}

export async function createTestAccount(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/test-accounts', jsonOptions('POST', input)));
}

export async function revealTestAccountSecret(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/test-accounts/${id}/reveal`, jsonOptions('POST', input)));
}

export async function fetchEnvironmentVariables(envId = 'env_test', fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/environments/${envId}/variables`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function createEnvironmentVariable(envId, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/environments/${envId}/variables`, jsonOptions('POST', input)));
}

export async function revealEnvironmentVariable(envId, variableId, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/environments/${envId}/variables/${variableId}/reveal`, jsonOptions('POST', input)));
}

export async function fetchDatasets(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/datasets', {
    headers: { Accept: 'application/json' }
  }));
}

export async function createDataset(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/datasets', jsonOptions('POST', input)));
}

export async function importDatasetRecords(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/datasets/${id}/records/import`, jsonOptions('POST', input)));
}

export async function generateAiDatasetRecords(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/datasets/${id}/ai-generate`, jsonOptions('POST', input)));
}

export async function fetchMockRules(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/mock-rules', {
    headers: { Accept: 'application/json' }
  }));
}

export async function createMockRule(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/mock-rules', jsonOptions('POST', input)));
}
