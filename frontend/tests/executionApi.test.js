import test from 'node:test';
import assert from 'node:assert/strict';
import {
  analyzeExecutionFailure,
  buildScenarioExecutionTasks,
  cancelExecutionTask,
  createExecutionTask,
  fallbackExecutionCenter,
  fetchExecutionCenter,
  fetchExecutionLogs,
  fetchExecutionTask,
  rerunExecutionTask
} from '../src/services/executionApi.js';

test('fetchExecutionCenter unwraps execution center summary', async () => {
  const result = await fetchExecutionCenter(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        tabs: [{ key: 'immediate', label: '即时任务' }],
        metrics: [{ label: '运行中', value: '1', tone: 'blue' }],
        tasks: [{ id: 'exec_login', name: 'Login regression', status: 'running' }],
        selectedTask: {
          id: 'exec_login',
          name: 'Login regression',
          progress: 42,
          steps: [{ id: 'step_open', name: 'Open page' }],
          logs: [{ timestamp: '10:30:15', level: 'info', message: 'start' }]
        },
        appOptions: [{ value: 'app_shop', label: 'Shop' }],
        environmentOptions: [{ value: 'env_test', label: 'test' }]
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.selectedTask.id, 'exec_login');
  assert.equal(result.selectedTask.progress, 42);
  assert.equal(result.tasks[0].status, 'running');
  assert.equal(result.appOptions[0].value, 'app_shop');
});

test('fetchExecutionCenter returns seeded fallback when API fails', async () => {
  const result = await fetchExecutionCenter(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.equal(result.selectedTask.id, fallbackExecutionCenter.selectedTask.id);
  assert.ok(result.tabs.length >= 3);
  assert.ok(result.selectedTask.steps.length >= 3);
});

test('execution API actions call detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'exec_login',
          taskId: 'exec_login',
          status: 'running',
          logs: [{ message: 'start' }],
          healingRecordId: 'heal_1'
        }
      })
    };
  };

  await fetchExecutionTask('exec_login', fetcher);
  await createExecutionTask({ name: 'New execution' }, fetcher);
  await cancelExecutionTask('exec_login', { reason: 'manual' }, fetcher);
  await rerunExecutionTask('exec_login', { envId: 'env_test' }, fetcher);
  await fetchExecutionLogs('exec_login', fetcher);
  await analyzeExecutionFailure({ executionTaskId: 'exec_login', failedStepId: 'step_assert' }, fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/execution-tasks/exec_login',
    'POST /api/execution-tasks',
    'POST /api/execution-tasks/exec_login/cancel',
    'POST /api/execution-tasks/exec_login/rerun',
    'GET /api/execution-tasks/exec_login/logs',
    'POST /api/healing/analyze'
  ]);
});

test('buildScenarioExecutionTasks renders scenario orchestration data as executable rows', () => {
  const rows = buildScenarioExecutionTasks([
    {
      id: 'scn_new_2',
      name: '新建场景 2',
      description: 'bug_ticket -> search_ticket',
      appId: 'app_shop',
      envId: 'env_test',
      owner: 'admin',
      validationStatus: 'passed',
      runStatus: 'queued',
      executionTaskId: 'exec_new_2',
      nodes: [{ id: 'start' }, { id: 'bug_ticket' }, { id: 'search_ticket' }, { id: 'end' }]
    },
    {
      id: 'scn_draft',
      name: '草稿场景',
      appId: 'app_shop',
      envId: 'env_test',
      owner: 'tester',
      validationStatus: 'not_validated',
      nodes: [{ id: 'start' }]
    }
  ], [
    {
      id: 'exec_new_2',
      name: '旧任务名',
      taskType: 'immediate',
      appId: 'app_shop',
      scenarioId: 'scn_new_2',
      scenarioName: '旧场景名',
      envId: 'env_test',
      environmentName: 'test',
      executor: '张三',
      status: 'running',
      statusLabel: '运行中',
      statusTone: 'run',
      startTime: '10:30',
      progress: 42,
      logs: [{ message: 'running' }]
    }
  ], {
    environmentOptions: [{ value: 'env_test', label: 'test' }]
  });

  assert.equal(rows[0].id, 'exec_new_2');
  assert.equal(rows[0].sourceType, 'scenario');
  assert.equal(rows[0].scenarioId, 'scn_new_2');
  assert.equal(rows[0].name, '新建场景 2');
  assert.equal(rows[0].scenarioName, '新建场景 2');
  assert.equal(rows[0].status, 'running');
  assert.equal(rows[0].totalSteps, 4);
  assert.equal(rows[0].executor, '张三');
  assert.equal(rows[0].canExecuteScenario, true);
  assert.equal(rows[0].canPauseScenario, true);

  assert.equal(rows[1].id, 'scenario:scn_draft');
  assert.equal(rows[1].status, 'pending');
  assert.equal(rows[1].statusLabel, '待执行');
  assert.equal(rows[1].currentStepName, '等待执行场景');
  assert.equal(rows[1].canExecuteScenario, true);
  assert.equal(rows[1].canPauseScenario, false);
});

test('buildScenarioExecutionTasks keeps scenario node details when backend task still has default login steps', () => {
  const rows = buildScenarioExecutionTasks([
    {
      id: 'scn_1005',
      name: 'buy_ticket',
      description: '购买车票主流程',
      appId: 'app_001',
      envId: 'env_test',
      owner: 'QA Lead',
      runStatus: 'queued',
      executionTaskId: 'exec_105',
      nodes: [
        { id: 'node_start', type: 'start', name: '开始', description: '场景入口' },
        { id: 'node_home', type: 'recording', name: '打开票务首页', description: '进入票务系统', config: { recordingId: 'rec_ticket_home' } },
        { id: 'node_train', type: 'recording', name: '选择车次', description: '选择目标车次', config: { recordingId: 'rec_select_train' } },
        { id: 'node_submit', type: 'assertion', name: '确认订单页', description: '确认进入订单页', config: { assertionName: '订单页可见' } }
      ],
      runLogs: [
        { nodeId: 'node_start', nodeName: '开始', nodeType: 'start', status: 'passed', message: '场景入口已确认', durationMs: 0 },
        { nodeId: 'node_home', nodeName: '打开票务首页', nodeType: 'recording', status: 'passed', message: '录制模块执行通过', durationMs: 900 },
        { nodeId: 'node_train', nodeName: '选择车次', nodeType: 'recording', status: 'queued', message: '等待执行', durationMs: 0 },
        { nodeId: 'node_submit', nodeName: '确认订单页', nodeType: 'assertion', status: 'queued', message: '等待执行', durationMs: 0 }
      ]
    }
  ], [
    {
      id: 'exec_105',
      name: 'buy_ticket',
      scenarioId: 'scn_1005',
      status: 'pending',
      statusLabel: '待执行',
      statusTone: 'warn',
      totalSteps: 18,
      currentStepName: '等待 Worker 接收任务',
      screenshot: '',
      reportId: '',
      steps: [
        { id: 'step_open', stepNo: 1, name: '打开页面', action: 'page.goto(startUrl)' },
        { id: 'step_account', stepNo: 2, name: '输入用户名', action: "locator('#username').fill(account.username)" },
        { id: 'step_password', stepNo: 3, name: '输入密码', action: "locator('#password').fill(account.password)" }
      ],
      logs: []
    }
  ]);

  assert.deepEqual(rows[0].steps.map((step) => step.name), ['开始', '打开票务首页', '选择车次', '确认订单页']);
  assert.equal(rows[0].steps.some((step) => step.name === '输入用户名'), false);
  assert.equal(rows[0].totalSteps, 4);
  assert.equal(rows[0].currentStepName, '选择车次');
  assert.equal(rows[0].screenshot, 'artifacts/execution/exec_105/final-screenshot.png');
  assert.equal(rows[0].videoPath, 'artifacts/execution/exec_105/execution-video.webm');
  assert.equal(rows[0].reportId, 'report_exec_105');
  assert.equal(rows[0].logs.length, 4);
});

test('buildScenarioExecutionTasks maps completed scenario runs without a matched task', () => {
  const rows = buildScenarioExecutionTasks([
    {
      id: 'scn_done',
      name: 'scenario done',
      appId: 'app_shop',
      envId: 'env_test',
      runStatus: 'success',
      executionTaskId: 'exec_done',
      nodes: [
        { id: 'node_start', type: 'start', name: 'start' },
        { id: 'node_end', type: 'end', name: 'end' }
      ],
      runLogs: [
        { nodeId: 'node_start', nodeName: 'start', nodeType: 'start', status: 'passed', durationMs: 10 },
        { nodeId: 'node_end', nodeName: 'end', nodeType: 'end', status: 'passed', durationMs: 10 }
      ]
    },
    {
      id: 'scn_failed',
      name: 'scenario failed',
      appId: 'app_shop',
      envId: 'env_test',
      runStatus: 'failed',
      executionTaskId: 'exec_failed',
      nodes: [
        { id: 'node_start', type: 'start', name: 'start' },
        { id: 'node_recording', type: 'recording', name: 'recording', config: { recordingId: 'rec_901' } }
      ],
      runLogs: [
        { nodeId: 'node_start', nodeName: 'start', nodeType: 'start', status: 'passed', durationMs: 10 },
        { nodeId: 'node_recording', nodeName: 'recording', nodeType: 'recording', status: 'failed', message: 'not found', durationMs: 10 }
      ]
    }
  ], []);

  assert.equal(rows[0].status, 'success');
  assert.equal(rows[0].statusTone, 'ok');
  assert.equal(rows[0].progress, 100);
  assert.equal(rows[1].status, 'failed');
  assert.equal(rows[1].statusTone, 'bad');
  assert.equal(rows[1].steps[1].status, 'failed');
});

test('buildScenarioExecutionTasks prefers the latest scenario run result over stale pending tasks', () => {
  const rows = buildScenarioExecutionTasks([
    {
      id: 'scn_1001',
      name: 'buy_ticket',
      appId: 'app_001',
      envId: 'env_test',
      owner: 'QA Lead',
      runStatus: 'success',
      executionTaskId: 'exec_202',
      nodes: [
        { id: 'node_start', type: 'start', name: '开始' },
        { id: 'node_order', type: 'recording', name: '提交订单' }
      ],
      runLogs: [
        { nodeId: 'node_start', nodeName: '开始', nodeType: 'start', status: 'passed', durationMs: 1 },
        { nodeId: 'node_order', nodeName: '提交订单', nodeType: 'recording', status: 'passed', durationMs: 1200 }
      ]
    }
  ], [
    {
      id: 'exec_101',
      scenarioId: 'scn_1001',
      status: 'pending',
      statusLabel: '待执行',
      statusTone: 'warn',
      startTime: '2026-08-13 11:15:31'
    }
  ]);

  assert.equal(rows[0].id, 'scenario:scn_1001');
  assert.equal(rows[0].executionTaskId, 'exec_202');
  assert.equal(rows[0].status, 'success');
  assert.equal(rows[0].statusLabel, '已完成');
  assert.equal(rows[0].canPauseScenario, false);
});
