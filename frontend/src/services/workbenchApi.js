import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackWorkbenchSummary = {
  navItems: [
    { key: 'dashboard', label: '工作台', icon: '⌂', count: 8, available: true },
    { key: 'recording', label: '录制中心', icon: '●', count: 89, available: false },
    { key: 'dsl', label: 'DSL 设计器', icon: '{ }', count: 72, available: true },
    { key: 'scenario', label: '场景编排', icon: '◇', count: 16, available: false },
    { key: 'data', label: '数据管理', icon: '▦', count: 5, available: true },
    { key: 'assertion', label: '断言中心', icon: '✓', count: 28, available: true },
    { key: 'execution', label: '执行中心', icon: '▶', count: 35, available: true },
    { key: 'healing', label: 'AI 自愈', icon: '✦', count: 4, available: true },
    { key: 'report', label: '报告中心', icon: '▤', count: 12, available: true },
    { key: 'users', label: '用户管理', icon: '♙', count: 4, available: true },
    { key: 'settings', label: '系统设置', icon: '⚙', count: 3, available: true }
  ],
  processFlow: [
    { key: 'recording', title: '录制', description: '支持手动操作录制和 AI 录制，沉淀步骤、关键截图和 DOM 快照。', targetPage: 'recording' },
    { key: 'dsl', title: '转 DSL', description: '清洗步骤并生成标准化脚本资产。', targetPage: 'dsl' },
    { key: 'scenario', title: '编排', description: '组合脚本、条件、循环和并行流程。', targetPage: 'scenario' },
    { key: 'data', title: '数据', description: '绑定环境变量、账号池和数据集。', targetPage: 'data' },
    { key: 'execution', title: '执行', description: '发起即时、定时或回归任务。', targetPage: 'execution' },
    { key: 'healing', title: '自愈', description: '分析失败原因并生成修复建议。', targetPage: 'healing' },
    { key: 'report', title: '报告', description: '输出质量趋势和失败分布。', targetPage: 'report' }
  ],
  metrics: [
    { label: '录制资产', value: '89', detail: '含 3 条 AI 录制', tone: 'blue' },
    { label: '有效 DSL', value: '72', detail: '校验通过率 95.4%', tone: 'green' },
    { label: '场景数量', value: '16', detail: '覆盖 5 个业务域', tone: 'cyan' },
    { label: '失败任务', value: '4', detail: '2 条待 AI 复核', tone: 'red' },
    { label: '整体通过率', value: '87.28%', detail: '较昨日下降 2.1%', tone: 'orange' }
  ],
  executionQueue: [
    { name: '登录回归测试', scenario: '用户登录场景', environment: 'test', status: '运行中', statusTone: 'run', startTime: '10:30', actionLabel: '查看', targetPage: 'execution' },
    { name: '下单流程测试', scenario: '下单支付', environment: 'test', status: '已完成', statusTone: 'ok', startTime: '10:12', actionLabel: '报告', targetPage: 'report' },
    { name: '搜索商品测试', scenario: '搜索商品', environment: 'test', status: '失败', statusTone: 'bad', startTime: '09:58', actionLabel: '自愈', targetPage: 'healing' },
    { name: '会员中心测试', scenario: '会员资料', environment: 'staging', status: '已完成', statusTone: 'ok', startTime: '09:24', actionLabel: '复盘', targetPage: 'execution' }
  ],
  qualityRisk: {
    passRate: 87.28,
    pendingReview: 18,
    resultDistribution: [
      { label: '通过', value: 398, color: '#16a34a' },
      { label: '失败', value: 58, color: '#ef4444' },
      { label: '待复核', value: 18, color: '#f97316' }
    ],
    failureTop5: [
      { name: '输入用户名', count: 18, percentage: 90 },
      { name: '登录按钮', count: 15, percentage: 75 },
      { name: '搜索商品', count: 8, percentage: 40 },
      { name: '加入购物车', count: 7, percentage: 35 },
      { name: '支付流程', count: 5, percentage: 25 }
    ]
  }
};

export function normalizeWorkbenchSummary(data, fromFallback = false) {
  return {
    ...fallbackWorkbenchSummary,
    ...data,
    qualityRisk: {
      ...fallbackWorkbenchSummary.qualityRisk,
      ...(data?.qualityRisk || {})
    },
    fromFallback
  };
}

export async function fetchWorkbenchSummary(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }

    const response = await fetcher('/api/workbench/summary', {
      headers: { Accept: 'application/json' }
    });

    if (!response.ok) {
      const error = new Error(`workbench api failed: ${response.status}`);
      error.status = response.status;
      throw error;
    }

    const payload = await response.json();
    const data = payload?.success ? payload.data : payload;
    return normalizeWorkbenchSummary(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeWorkbenchSummary(fallbackWorkbenchSummary, true);
  }
}
