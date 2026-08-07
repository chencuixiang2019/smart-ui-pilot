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
