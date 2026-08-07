import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackHealingCenter = {
  tabs: [
    { key: 'analysis', label: '失败分析', description: '查看失败截图、DOM 快照和 AI 原因' },
    { key: 'suggestions', label: '修复建议', description: '选择高置信度建议应用到新 DSL 版本' },
    { key: 'history', label: '修复历史', description: '追踪已应用建议和验证执行结果' }
  ],
  metrics: [
    { label: '待处理', value: '1', detail: '需要人工采纳或自动修复', tone: 'red' },
    { label: '已应用', value: '1', detail: '已创建修复 DSL 版本', tone: 'blue' },
    { label: '验证通过', value: '1', detail: '修复后执行通过', tone: 'green' },
    { label: '平均置信度', value: '86%', detail: 'AI 失败分析可信度', tone: 'cyan' }
  ],
  records: [
    {
      id: 'heal_search_selector',
      healingRecordId: 'heal_search_selector',
      executionTaskId: 'exec_search_goods',
      failedStepId: 'step_search_assert',
      taskName: '搜索商品测试失败',
      scenarioName: '搜索场景',
      envName: 'test',
      failureTime: '2026-06-18 10:30:25',
      failureType: 'selector_missing',
      failureTypeLabel: '元素定位失败',
      failureSummary: '搜索结果断言失败：页面返回空列表，疑似 selector 或测试数据失效。',
      status: 'analyzed',
      statusTone: 'warn',
      aiReason: 'AI 判断 selector #user_name 已失效，页面 DOM 中新增 input id="username" name="username"，建议改用 input[name="username"] 并保留 #username 作为备选定位器。',
      confidence: 90,
      impactScope: '影响 2 个 DSL / 1 个场景',
      oldSelector: '#user_name',
      recommendedSelector: 'input[name="username"]',
      screenshot: 'login-page-failure',
      domDiff: '<form id="loginForm">\n  <label>用户名</label>\n- <input id="user_name" type="text" />\n+ <input id="username" name="username" type="text" />\n  <label>密码</label>\n  <input id="password" type="password" />\n  <button id="loginBtn">登录</button>\n</form>',
      suggestions: [
        { id: 'sug_selector_primary', title: '替换主 selector', description: '将 #user_name 替换为 input[name="username"]，并创建 DSL 修复版本。', confidence: 90, autoApplicable: true, originalSelector: '#user_name', recommendedSelector: 'input[name="username"]', action: 'replace_selector', status: 'pending', statusTone: 'ok' },
        { id: 'sug_selector_fallback', title: '增加备用定位器', description: '保留 #username 作为备用定位器，提升后续页面小改版的稳定性。', confidence: 84, autoApplicable: true, originalSelector: '#user_name', recommendedSelector: '#username', action: 'add_fallback_selector', status: 'pending', statusTone: 'warn' },
        { id: 'sug_wait_visible', title: '等待元素可见', description: '输入前等待用户名输入框可见，降低页面异步加载导致的失败。', confidence: 76, autoApplicable: false, originalSelector: '#user_name', recommendedSelector: "locator.waitFor({ state: 'visible' })", action: 'add_wait', status: 'pending', statusTone: 'warn' }
      ],
      verifyStatus: 'not_started',
      verifyStatusTone: 'warn',
      verifyExecutionTaskId: '',
      createdDslVersion: '',
      appliedSuggestionId: '',
      historySummary: '历史自动修复 18 次，验证通过 12 次。',
      updatedAt: '2026-07-07 10:30:00'
    },
    { id: 'heal_login_wait', healingRecordId: 'heal_login_wait', executionTaskId: 'exec_login_regression', failedStepId: 'step_login_wait', taskName: '登录回归测试等待超时', scenarioName: '用户登录场景', envName: 'test', failureTime: '2026-06-17 09:15:00', failureType: 'wait_timeout', failureTypeLabel: '等待超时', failureSummary: '登录按钮渲染受灰度开关影响。', status: 'applied', statusTone: 'ok', aiReason: '建议等待按钮可见并增加网络空闲判断。', confidence: 82, impactScope: '影响 1 个 DSL', oldSelector: '#loginBtn', recommendedSelector: '#loginBtn:visible', screenshot: 'login-wait', domDiff: '', suggestions: [], verifyStatus: 'queued', verifyStatusTone: 'run', verifyExecutionTaskId: '', createdDslVersion: 'dsl_fix_v4', appliedSuggestionId: 'sug_wait_visible', historySummary: '等待验证执行。', updatedAt: '2026-07-06 18:00:00' },
    { id: 'heal_order_verified', healingRecordId: 'heal_order_verified', executionTaskId: 'exec_order_checkout', failedStepId: 'step_pay_assert', taskName: '下单流程测试已修复', scenarioName: '下单场景', envName: 'test', failureTime: '2026-06-15 14:20:00', failureType: 'assertion_changed', failureTypeLabel: '断言变更', failureSummary: '支付确认页文案更新。', status: 'verified', statusTone: 'ok', aiReason: '已更新文案断言并验证通过。', confidence: 88, impactScope: '影响 1 个场景', oldSelector: '.pay-title', recommendedSelector: '.payment-title', screenshot: 'order-verified', domDiff: '', suggestions: [], verifyStatus: 'passed', verifyStatusTone: 'ok', verifyExecutionTaskId: 'exec_healing_verify_2888', createdDslVersion: 'dsl_fix_v3', appliedSuggestionId: 'sug_text_assert', historySummary: '历史自动修复 18 次，验证通过 12 次。', updatedAt: '2026-06-15 15:00:00' }
  ],
  selectedRecord: null
};

fallbackHealingCenter.selectedRecord = fallbackHealingCenter.records[0];

function clone(value) {
  return JSON.parse(JSON.stringify(value));
}

function normalizeHealingCenter(data, fromFallback = false) {
  const seed = clone(fallbackHealingCenter);
  const records = data?.records || seed.records;
  return {
    ...seed,
    ...data,
    tabs: data?.tabs || seed.tabs,
    metrics: data?.metrics || seed.metrics,
    records,
    selectedRecord: data?.selectedRecord || records[0] || null,
    fromFallback
  };
}

async function unwrap(response) {
  if (!response.ok) {
    const error = new Error(`healing api failed: ${response.status}`);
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

export async function fetchHealingCenter(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher('/api/healing-records', {
      headers: { Accept: 'application/json' }
    }));
    return normalizeHealingCenter(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeHealingCenter(fallbackHealingCenter, true);
  }
}

export async function fetchHealingRecord(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/healing-records/${id}`, {
    headers: { Accept: 'application/json' }
  }));
}

export async function analyzeFailure(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/healing/analyze', jsonOptions('POST', input)));
}

export async function applyHealingSuggestion(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/healing-records/${id}/apply`, jsonOptions('POST', input)));
}

export async function autoRepairHealingRecord(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/healing-records/${id}/auto-repair`, jsonOptions('POST', input)));
}

export async function verifyHealingRecord(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/healing-records/${id}/verify`, jsonOptions('POST', input)));
}
