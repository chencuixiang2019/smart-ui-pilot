import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackAssertionCenter = {
  tabs: [
    { key: 'all', label: '全部断言', description: '团队可见的所有页面、接口和业务断言' },
    { key: 'mine', label: '我的断言', description: '当前用户创建或维护的断言' },
    { key: 'shared', label: '共享断言', description: '已共享给 DSL 和场景复用的断言' }
  ],
  metrics: [
    { label: '断言总数', value: '5', detail: '页面、接口和业务断言', tone: 'blue' },
    { label: '共享断言', value: '3', detail: '可在 DSL 和场景中引用', tone: 'green' },
    { label: '引用次数', value: '58', detail: '删除前需检查影响', tone: 'orange' },
    { label: '校验通过', value: '5', detail: '表达式可执行', tone: 'cyan' }
  ],
  rules: [
    {
      id: 'assert_page_title',
      name: '页面标题断言',
      type: 'page_title',
      description: '验证页面标题是否正确',
      expression: 'page.title == "首页"',
      expected: '首页',
      failureMessage: '页面标题不匹配',
      severity: 'medium',
      shared: true,
      owner: 'QA Lead',
      referenceCount: 23,
      status: 'enabled',
      statusTone: 'ok',
      validationStatus: 'passed',
      validationMessage: '表达式校验通过',
      preview: 'assertion: page_title\nexpected: 首页\nexpression: page.title == "首页"',
      createdAt: '2026-06-18 10:00:00',
      updatedAt: '2026-06-18 10:00:00'
    },
    { id: 'assert_element_exist', name: '元素存在断言', type: 'element_exist', description: '验证元素是否存在', expression: "locator('#loginBtn').isVisible()", expected: '#loginBtn', failureMessage: '登录按钮不存在', severity: 'high', shared: true, owner: 'QA Lead', referenceCount: 16, status: 'enabled', statusTone: 'ok', validationStatus: 'passed', validationMessage: '表达式校验通过', createdAt: '2026-06-18 11:00:00', updatedAt: '2026-06-18 11:00:00' },
    { id: 'assert_text_contains', name: '文本包含断言', type: 'text_contains', description: '验证文案是否包含内容', expression: 'locator(".toast").text contains "成功"', expected: '成功', failureMessage: '提示文案不包含成功', severity: 'medium', shared: false, owner: 'QA Lead', referenceCount: 8, status: 'enabled', statusTone: 'ok', validationStatus: 'passed', validationMessage: '表达式校验通过', createdAt: '2026-06-17 15:30:00', updatedAt: '2026-06-17 15:30:00' },
    { id: 'assert_status_code', name: '状态码断言', type: 'status_code', description: '验证接口状态码', expression: 'response.status == 200', expected: '200', failureMessage: '接口状态码异常', severity: 'high', shared: false, owner: 'QA Lead', referenceCount: 4, status: 'enabled', statusTone: 'ok', validationStatus: 'passed', validationMessage: '表达式校验通过', createdAt: '2026-06-17 16:20:00', updatedAt: '2026-06-17 16:20:00' },
    { id: 'assert_response_json', name: '接口响应断言', type: 'response_json', description: '验证接口响应 JSON', expression: 'response.json.success == true', expected: 'true', failureMessage: '接口响应 success 不为 true', severity: 'high', shared: true, owner: 'QA Lead', referenceCount: 7, status: 'enabled', statusTone: 'ok', validationStatus: 'passed', validationMessage: '表达式校验通过', createdAt: '2026-06-16 09:20:00', updatedAt: '2026-06-16 09:20:00' }
  ],
  selectedRule: null,
  typeOptions: [
    { value: 'page_title', label: '页面标题', description: '校验 page.title 或浏览器标题' },
    { value: 'element_exist', label: '元素存在', description: '校验 selector 或 locator 是否可见' },
    { value: 'text_contains', label: '文本包含', description: '校验页面或元素文案' },
    { value: 'status_code', label: '状态码', description: '校验接口响应状态码' },
    { value: 'response_json', label: '响应 JSON', description: '校验接口 JSON 字段' }
  ]
};

fallbackAssertionCenter.selectedRule = fallbackAssertionCenter.rules[0];

function structuredCloneFallback(value) {
  return JSON.parse(JSON.stringify(value));
}

function normalizeAssertionCenter(data, fromFallback = false) {
  const seed = structuredCloneFallback(fallbackAssertionCenter);
  const rules = data?.rules || seed.rules;
  return {
    ...seed,
    ...data,
    tabs: data?.tabs || seed.tabs,
    metrics: data?.metrics || seed.metrics,
    rules,
    selectedRule: data?.selectedRule || rules[0] || null,
    typeOptions: data?.typeOptions || seed.typeOptions,
    fromFallback
  };
}

async function unwrap(response) {
  if (!response.ok) {
    const error = new Error(`assertion api failed: ${response.status}`);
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

export async function fetchAssertionCenter(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher('/api/assertions', {
      headers: { Accept: 'application/json' }
    }));
    return normalizeAssertionCenter(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeAssertionCenter(fallbackAssertionCenter, true);
  }
}

export async function fetchAssertionRule(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/assertions/${id}`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function createAssertionRule(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/assertions', jsonOptions('POST', input)));
}

export async function updateAssertionRule(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/assertions/${id}`, jsonOptions('PUT', input)));
}

export async function validateAssertionExpression(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/assertions/validate', jsonOptions('POST', input)));
}

export async function fetchAssertionReferences(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/assertions/${id}/references`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function deleteAssertionRule(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/assertions/${id}`, jsonOptions('DELETE')));
}
