import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackReportCenter = {
  tabs: [
    { key: 'overview', label: '测试总览', description: '查看任务、用例和通过率 KPI' },
    { key: 'trend', label: '趋势分析', description: '按日期查看任务量、通过率和失败数' },
    { key: 'quality', label: '质量看板', description: '查看核心业务场景健康度' }
  ],
  metrics: [
    { label: '执行任务', value: '35', detail: '即时 28 / 定时 7', tone: 'blue' },
    { label: '用例数', value: '456', detail: '覆盖 16 个场景', tone: 'cyan' },
    { label: '通过用例', value: '398', detail: '通过率稳定', tone: 'green' },
    { label: '失败用例', value: '58', detail: '元素定位 18 条', tone: 'red' },
    { label: '通过率', value: '87.28%', detail: '较上周 +1.6%', tone: 'orange' }
  ],
  resultDistribution: [
    { label: '通过', value: 398, percentage: 87.28, color: '#16a34a' },
    { label: '失败', value: 58, percentage: 12.72, color: '#ef4444' },
    { label: '待复核', value: 18, percentage: 3.95, color: '#f97316' }
  ],
  environmentDistribution: [
    { label: 'test', value: 28, percentage: 80, color: '#2563eb' },
    { label: 'prod', value: 5, percentage: 14, color: '#f97316' },
    { label: 'dev', value: 2, percentage: 6, color: '#16a34a' }
  ],
  failureTop5: [
    { id: 'fail_username', name: '输入用户名', failureType: 'selector_missing', failureTypeLabel: '元素定位失败', count: 18, percentage: 90, scenarioName: '用户登录场景', envName: 'test', executionTaskId: 'exec_login_regression', impact: '影响登录回归和会员资料场景', statusTone: 'bad' },
    { id: 'fail_member_edit', name: '会员资料编辑', failureType: 'assertion_changed', failureTypeLabel: '断言变更', count: 15, percentage: 75, scenarioName: '会员资料场景', envName: 'staging', executionTaskId: 'exec_member_profile', impact: '影响 3 条共享断言', statusTone: 'warn' },
    { id: 'fail_search_goods', name: '搜索商品', failureType: 'data_invalid', failureTypeLabel: '测试数据失效', count: 8, percentage: 40, scenarioName: '搜索场景', envName: 'test', executionTaskId: 'exec_search_goods', impact: '搜索关键字无返回', statusTone: 'warn' },
    { id: 'fail_cart', name: '添加购物车', failureType: 'wait_timeout', failureTypeLabel: '等待超时', count: 7, percentage: 35, scenarioName: '下单场景', envName: 'test', executionTaskId: 'exec_order_checkout', impact: '购物车按钮异步加载', statusTone: 'warn' },
    { id: 'fail_payment', name: '支付流程', failureType: 'network_error', failureTypeLabel: '接口异常', count: 5, percentage: 25, scenarioName: '支付确认场景', envName: 'prod', executionTaskId: 'exec_payment_confirm', impact: '支付确认接口偶发 502', statusTone: 'bad' }
  ],
  qualityScenarios: [
    { id: 'scn_login', name: '用户登录场景', healthScore: 91, passRate: 92.6, failedCount: 18, owner: '张三', status: '健康', statusTone: 'ok', lastRunTime: '今天 10:30' },
    { id: 'scn_order', name: '下单场景', healthScore: 88, passRate: 89.4, failedCount: 12, owner: '李四', status: '稳定', statusTone: 'ok', lastRunTime: '今天 10:18' },
    { id: 'scn_search', name: '搜索场景', healthScore: 72, passRate: 81.1, failedCount: 8, owner: '王五', status: '需关注', statusTone: 'warn', lastRunTime: '今天 10:09' },
    { id: 'scn_payment', name: '支付确认场景', healthScore: 64, passRate: 76.3, failedCount: 5, owner: 'QA Bot', status: '高风险', statusTone: 'bad', lastRunTime: '昨天 18:22' }
  ],
  filterOptions: {
    dateRangeOptions: [{ value: 'last7days', label: '近 7 天' }, { value: 'last30days', label: '近 30 天' }, { value: 'today', label: '今天' }],
    appOptions: [{ value: 'app_shop', label: '电商系统' }, { value: 'app_member', label: '会员系统' }, { value: 'all', label: '全部应用' }],
    envOptions: [{ value: 'all', label: '全部环境' }, { value: 'env_test', label: 'test' }, { value: 'env_staging', label: 'staging' }, { value: 'env_prod', label: 'prod' }],
    scenarioOptions: [{ value: 'all', label: '全部场景' }, { value: 'scn_login', label: '用户登录场景' }, { value: 'scn_order', label: '下单场景' }, { value: 'scn_search', label: '搜索场景' }],
    statusOptions: [{ value: 'all', label: '全部状态' }, { value: 'success', label: '通过' }, { value: 'failed', label: '失败' }, { value: 'review', label: '待复核' }]
  },
  dateRangeLabel: '2026-06-12 至 2026-06-18',
  passRate: 87.28,
  totalTasks: 35,
  totalCases: 456
};

export const fallbackReportTrends = {
  points: [
    { date: '06-12', total: 58, passed: 49, failed: 9, passRate: 84.2 },
    { date: '06-13', total: 61, passed: 53, failed: 8, passRate: 86.9 },
    { date: '06-14', total: 72, passed: 65, failed: 7, passRate: 90.3 },
    { date: '06-15', total: 80, passed: 72, failed: 8, passRate: 90.0 },
    { date: '06-16', total: 66, passed: 57, failed: 9, passRate: 86.4 },
    { date: '06-17', total: 55, passed: 47, failed: 8, passRate: 85.5 },
    { date: '06-18', total: 64, passed: 55, failed: 9, passRate: 85.9 }
  ],
  summary: '近 7 天执行任务 456 条，通过率 87.28%。',
  maxTotal: 80,
  latestPassRate: 85.9
};

export const fallbackReportFailures = {
  items: fallbackReportCenter.failureTop5,
  totalFailures: 58,
  topFailureType: '元素定位失败'
};

export const fallbackReportList = {
  items: [
    {
      reportId: 'report_order_checkout',
      executionTaskId: 'exec_order_checkout',
      scenarioId: 'scn_order_checkout',
      scenarioName: '用户登录到下单场景',
      scenarioContent: '下单流程测试 / 由录制脚本、条件判断和等待节点组成',
      appId: 'app_001',
      appName: '电商系统',
      envId: 'env_test',
      environmentName: 'test',
      executor: '李四',
      status: 'success',
      statusLabel: '通过',
      statusTone: 'passed',
      startTime: '10:10',
      endTime: '10:18',
      duration: '8m 02s',
      operationLabel: '查看报告'
    }
  ],
  total: 1,
  statusCounts: { total: 1, passed: 1, failed: 0, broken: 0, skipped: 0 },
  filterOptions: fallbackReportCenter.filterOptions
};

export const fallbackReportDetail = {
  reportId: 'report_order_checkout',
  executionTaskId: 'exec_order_checkout',
  scenarioId: 'scn_order_checkout',
  scenarioName: '用户登录到下单场景',
  scenarioContent: '下单流程测试 / 由录制脚本、条件判断和等待节点组成',
  appId: 'app_001',
  appName: '电商系统',
  envId: 'env_test',
  environmentName: 'test',
  executor: '李四',
  status: 'success',
  statusLabel: '通过',
  statusTone: 'passed',
  startTime: '10:10',
  endTime: '10:18',
  duration: '8m 02s',
  passRate: '100%',
  screenshotRef: 'order-success',
  screenshotUrl: '',
  videoUrl: '',
  summary: { total: 3, passed: 3, failed: 0, broken: 0, skipped: 0 },
  suites: [
    {
      id: 'suite_scn_order_checkout',
      name: '用户登录到下单场景',
      subtitle: '下单流程测试',
      counts: { total: 3, passed: 3, failed: 0, broken: 0, skipped: 0 },
      groups: [
        {
          id: 'folder_open',
          name: '打开页面',
          type: 'folder',
          subtitle: 'page.goto(startUrl)',
          counts: { total: 1, passed: 1, failed: 0, broken: 0, skipped: 0 },
          cases: [
            {
              id: 'step_open',
              name: '打开页面',
              fullName: '用户登录到下单场景#打开页面',
              status: 'passed',
              statusText: 'Passed',
              tone: 'passed',
              duration: '1.2s',
              reason: '步骤通过',
              steps: [
                { id: 'step_open', stepNo: 1, name: '打开页面', action: 'page.goto(startUrl)', status: 'passed', statusText: 'Passed', tone: 'passed', duration: '1.2s', screenshotRef: 'login-page', screenshotUrl: '', errorMessage: '' }
              ],
              attachments: [
                { name: '最终截图', type: 'image', ref: 'login-page', url: '', content: '' },
                { name: '执行日志', type: 'text', ref: '', url: '', content: '10:10:00 info 开始执行任务 下单流程测试' }
              ],
              parameters: [
                { name: 'scenario', value: '用户登录到下单场景' },
                { name: 'environment', value: 'test' },
                { name: 'executionTask', value: 'exec_order_checkout' }
              ]
            }
          ]
        }
      ]
    }
  ],
  attachments: [
    { name: '最终截图', type: 'image', ref: 'order-success', url: '', content: '' },
    { name: '执行日志', type: 'text', ref: '', url: '', content: '10:18:02 info 全部步骤通过，报告已生成。' }
  ]
};

function clone(value) {
  return JSON.parse(JSON.stringify(value));
}

function buildQuery(params = {}) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query.append(key, value);
    }
  });
  const text = query.toString();
  return text ? `?${text}` : '';
}

async function unwrap(response) {
  if (!response.ok) {
    const error = new Error(`report api failed: ${response.status}`);
    error.status = response.status;
    throw error;
  }
  const payload = await response.json();
  return payload?.success ? payload.data : payload;
}

function normalizeReportOverview(data, fromFallback = false) {
  const seed = clone(fallbackReportCenter);
  return {
    ...seed,
    ...data,
    tabs: data?.tabs || seed.tabs,
    metrics: data?.metrics || seed.metrics,
    resultDistribution: data?.resultDistribution || seed.resultDistribution,
    environmentDistribution: data?.environmentDistribution || seed.environmentDistribution,
    failureTop5: data?.failureTop5 || seed.failureTop5,
    qualityScenarios: data?.qualityScenarios || seed.qualityScenarios,
    filterOptions: {
      ...seed.filterOptions,
      ...(data?.filterOptions || {})
    },
    fromFallback
  };
}

function normalizeReportTrends(data, fromFallback = false) {
  return {
    ...clone(fallbackReportTrends),
    ...data,
    points: data?.points || fallbackReportTrends.points,
    fromFallback
  };
}

function normalizeReportFailures(data, fromFallback = false) {
  return {
    ...clone(fallbackReportFailures),
    ...data,
    items: data?.items || fallbackReportFailures.items,
    fromFallback
  };
}

function normalizeReportList(data, fromFallback = false) {
  const seed = clone(fallbackReportList);
  return {
    ...seed,
    ...data,
    items: data?.items || seed.items,
    statusCounts: data?.statusCounts || seed.statusCounts,
    filterOptions: {
      ...seed.filterOptions,
      ...(data?.filterOptions || {})
    },
    fromFallback
  };
}

function normalizeReportDetail(data, fromFallback = false) {
  const seed = clone(fallbackReportDetail);
  return {
    ...seed,
    ...data,
    summary: data?.summary || seed.summary,
    suites: data?.suites || seed.suites,
    attachments: data?.attachments || seed.attachments,
    fromFallback
  };
}

export async function fetchReportOverview(params = {}, fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher(`/api/reports/overview${buildQuery(params)}`, {
      headers: { Accept: 'application/json' }
    }));
    return normalizeReportOverview(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeReportOverview(fallbackReportCenter, true);
  }
}

export async function fetchReportTrends(params = {}, fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher(`/api/reports/trends${buildQuery(params)}`, {
      headers: { Accept: 'application/json' }
    }));
    return normalizeReportTrends(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeReportTrends(fallbackReportTrends, true);
  }
}

export async function fetchReportFailures(params = {}, fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher(`/api/reports/failures${buildQuery(params)}`, {
      headers: { Accept: 'application/json' }
    }));
    return normalizeReportFailures(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeReportFailures(fallbackReportFailures, true);
  }
}

export async function fetchReportList(params = {}, fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher(`/api/reports/list${buildQuery(params)}`, {
      headers: { Accept: 'application/json' }
    }));
    return normalizeReportList(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeReportList(fallbackReportList, true);
  }
}

export async function fetchReportDetail(reportId, fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher(`/api/reports/${encodeURIComponent(reportId)}`, {
      headers: { Accept: 'application/json' }
    }));
    return normalizeReportDetail(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeReportDetail(fallbackReportDetail, true);
  }
}

export async function exportReport(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/reports/export', {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(input)
  }));
}
