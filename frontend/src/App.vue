<script setup>
import { computed, onMounted, ref } from 'vue';
import {
  convertRecordingToDsl,
  createAndStartManualRecording,
  fallbackRecordingCenter,
  fetchRecordingCenter,
  startRecording,
  stopRecording
} from './services/recordingApi.js';
import { fetchWorkbenchSummary } from './services/workbenchApi.js';
import {
  actionLabel,
  availableRecordingActions,
  buildCapturePolicy,
  modeLabel,
  statusLabel,
  stepStatusLabel
} from './services/recordingPresentation.js';

const activePage = ref('dashboard');
const loading = ref(true);
const recordingLoading = ref(false);
const recordingBusy = ref(false);
const recordingError = ref('');
const showManualModal = ref(false);
const showRecordingDetail = ref(false);
const recordingDetailTab = ref('details');
const recordingSearch = ref('');
const selectedRecording = ref(null);
const captureSelections = ref(['screenshots', 'domSnapshots']);

const summary = ref({
  navItems: [],
  processFlow: [],
  metrics: [],
  executionQueue: [],
  qualityRisk: { resultDistribution: [], failureTop5: [] },
  fromFallback: false
});

const recordingCenter = ref(fallbackRecordingCenter);

const manualForm = ref({
  appId: 'app_001',
  envId: 'env_test',
  recordingName: '登录流程录制',
  startUrl: 'https://test.shop.com/login',
  browserType: 'chromium'
});

const pageMeta = {
  dashboard: ['工作台', '自动化测试资产、任务和质量风险总览'],
  recording: ['录制中心', '支持手动操作录制和 AI 录制，自动生成脚本并转为 DSL'],
  dsl: ['DSL 设计器', '可视化编辑 DSL 脚本，支持语法提示、校验和调试'],
  scenario: ['场景编排', '组合脚本、条件、循环和并行流程'],
  data: ['数据管理', '管理环境变量、账号池、数据集和 Mock 规则'],
  assertion: ['断言中心', '沉淀页面、接口和业务规则断言'],
  execution: ['执行中心', '发起即时、定时或回归任务'],
  healing: ['AI 自愈', '分析失败原因并生成修复建议'],
  report: ['报告中心', '输出质量趋势和失败分布'],
  settings: ['系统设置', '成员、权限和平台参数设置']
};

const appOptions = [
  { value: 'app_001', label: '电商系统' },
  { value: 'app_member', label: '会员系统' },
  { value: 'app_admin', label: '后台系统' }
];

const envOptions = [
  { value: 'env_test', label: 'test' },
  { value: 'env_staging', label: 'staging' },
  { value: 'env_prod', label: 'prod' }
];

const browserOptions = [
  { value: 'chromium', label: 'Chromium' },
  { value: 'firefox', label: 'Firefox' },
  { value: 'webkit', label: 'WebKit' }
];

const recordingDetailTabs = [
  { key: 'details', label: '详情' },
  { key: 'raw', label: '原始稿' },
  { key: 'pytest', label: 'Pytest' },
  { key: 'dsl', label: 'DSL' },
  { key: 'log', label: '日志' }
];

const currentTitle = computed(() => pageMeta[activePage.value]?.[0] || '工作台');
const currentDesc = computed(() => pageMeta[activePage.value]?.[1] || '');

const donutStyle = computed(() => {
  const items = summary.value.qualityRisk.resultDistribution || [];
  const total = items.reduce((sum, item) => sum + item.value, 0);
  if (!total) return {};

  let cursor = 0;
  const stops = items.map((item) => {
    const start = cursor;
    cursor += (item.value / total) * 100;
    return `${item.color} ${start}% ${cursor}%`;
  });

  return { background: `conic-gradient(${stops.join(', ')})` };
});

const filteredRecordings = computed(() => {
  const keyword = recordingSearch.value.trim().toLowerCase();
  const recordings = recordingCenter.value.recordings || [];
  if (!keyword) {
    return recordings;
  }
  return recordings.filter((recording) => {
    return [
      recording.recordingName,
      recording.appName,
      recording.envName,
      recording.startUrl
    ].some((value) => String(value || '').toLowerCase().includes(keyword));
  });
});

const selectedSteps = computed(() => selectedRecording.value?.steps || []);
const selectedRawRecordingDraft = computed(() => selectedRecording.value?.rawRecordingDraft || '原始录制稿尚未生成。');
const selectedPytestCode = computed(() => selectedRecording.value?.pytestCode || 'Pytest 代码尚未生成。');
const selectedDslDraft = computed(() => selectedRecording.value?.dslDraft || 'DSL 草稿尚未生成。');
const selectedRecordingLog = computed(() => {
  const recording = selectedRecording.value;
  if (!recording) {
    return '暂无录制日志。';
  }

  const lines = [
    recording.failureReason ? `失败原因：${recording.failureReason}` : '',
    recording.codegenLaunchStatus ? `Codegen 状态：${recording.codegenLaunchStatus}` : '',
    recording.codegenLaunchMessage ? `Codegen 消息：${recording.codegenLaunchMessage}` : '',
    recording.codegenLaunchCommand ? `启动命令：${recording.codegenLaunchCommand}` : '',
    recording.browserLaunchUrl ? `启动地址：${recording.browserLaunchUrl}` : ''
  ].filter(Boolean);

  return lines.length ? lines.join('\n') : '暂无录制日志。';
});

function switchPage(page) {
  activePage.value = page;
  if (page === 'recording' && !selectedRecording.value) {
    loadRecordingCenter();
  }
}

async function loadRecordingCenter() {
  recordingLoading.value = true;
  const center = await fetchRecordingCenter();
  recordingCenter.value = center;
  selectedRecording.value = center.selectedRecording || center.recordings?.[0] || null;
  recordingLoading.value = false;
}

function openManualModal() {
  recordingError.value = '';
  showManualModal.value = true;
}

function closeManualModal() {
  if (!recordingBusy.value) {
    showManualModal.value = false;
  }
}

function selectRecording(recording) {
  selectedRecording.value = recording;
}

function openRecordingDetail(recording, tab = 'details') {
  selectRecording(recording);
  recordingDetailTab.value = tab;
  showRecordingDetail.value = true;
}

function closeRecordingDetail() {
  showRecordingDetail.value = false;
}

function applySessionUpdate(session) {
  const recordings = recordingCenter.value.recordings || [];
  const index = recordings.findIndex((item) => item.id === session.id);
  if (index >= 0) {
    recordings.splice(index, 1, session);
  } else {
    recordings.unshift(session);
  }
  selectedRecording.value = session;
}

async function submitManualRecording() {
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await createAndStartManualRecording({
      ...manualForm.value,
      capturePolicy: buildCapturePolicy(captureSelections.value)
    });
    applySessionUpdate(session);
    showManualModal.value = false;
    await loadRecordingCenter();
    selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
  } catch (error) {
    recordingError.value = error.message || '创建录制失败，请检查后端服务。';
  } finally {
    recordingBusy.value = false;
  }
}

async function startSelectedRecording(recording) {
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await startRecording(recording.id);
    applySessionUpdate(session);
    await loadRecordingCenter();
    selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
  } catch (error) {
    recordingError.value = error.message || '启动录制失败。';
  } finally {
    recordingBusy.value = false;
  }
}

async function stopSelectedRecording(recording) {
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await stopRecording(recording.id);
    applySessionUpdate(session);
    await loadRecordingCenter();
    selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
  } catch (error) {
    recordingError.value = error.message || '停止录制失败。';
  } finally {
    recordingBusy.value = false;
  }
}

async function convertSelectedRecording(recording) {
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await convertRecordingToDsl(recording.id);
    applySessionUpdate(session);
    await loadRecordingCenter();
    selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
  } catch (error) {
    recordingError.value = error.message || '转 DSL 失败。';
  } finally {
    recordingBusy.value = false;
  }
}

function runRecordingAction(recording, action) {
  if (action === 'view') {
    openRecordingDetail(recording, 'details');
    return;
  }
  if (action === 'viewPytest') {
    openRecordingDetail(recording, 'pytest');
    return;
  }
  if (action === 'viewRaw') {
    openRecordingDetail(recording, 'raw');
    return;
  }
  if (action === 'openDsl') {
    openRecordingDetail(recording, 'dsl');
    return;
  }
  if (action === 'viewLog') {
    openRecordingDetail(recording, 'log');
    return;
  }
  if (action === 'start' || action === 'retry') {
    startSelectedRecording(recording);
    return;
  }
  if (action === 'stop') {
    stopSelectedRecording(recording);
  }
  if (action === 'convert') {
    convertSelectedRecording(recording);
  }
}

onMounted(async () => {
  const [workbench, recordings] = await Promise.all([
    fetchWorkbenchSummary(),
    fetchRecordingCenter()
  ]);
  summary.value = workbench;
  recordingCenter.value = recordings;
  selectedRecording.value = recordings.selectedRecording || recordings.recordings?.[0] || null;
  loading.value = false;
});
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">AI</div>
        <div class="brand-title">
          <strong>AI TestPilot</strong>
          <span>智能测试工作台</span>
        </div>
      </div>

      <nav class="nav">
        <button
          v-for="item in summary.navItems"
          :key="item.key"
          :class="{ active: activePage === item.key }"
          type="button"
          @click="switchPage(item.key)"
        >
          <span class="nav-icon" aria-hidden="true">{{ item.icon }}</span>
          <span class="nav-label">{{ item.label }}</span>
          <span class="nav-count">{{ item.count }}</span>
        </button>
      </nav>

      <div class="sidebar-footer">
        <strong>当前环境</strong>
        <span>test / staging</span>
      </div>
    </aside>

    <main class="main">
      <header class="topbar">
        <div class="title-wrap">
          <h1>{{ currentTitle }}</h1>
          <p>{{ currentDesc }}</p>
        </div>
        <div class="top-actions">
          <button class="icon-btn" title="搜索" type="button">⌕</button>
          <button class="icon-btn" title="通知" type="button">◴</button>
          <button class="icon-btn" title="帮助" type="button">?</button>
          <div class="user-chip"><span class="avatar">赵</span> QA Lead</div>
        </div>
      </header>

      <section class="content">
        <div v-if="loading" class="notice">正在加载工作台数据...</div>
        <div v-else-if="summary.fromFallback" class="notice warn">后端暂未连接，当前显示本地种子数据。</div>

        <section v-if="activePage === 'dashboard'" class="dashboard">
          <div class="quick-flow">
            <button
              v-for="step in summary.processFlow"
              :key="step.key"
              class="flow-card"
              type="button"
              @click="switchPage(step.targetPage)"
            >
              <strong>{{ step.title }}</strong>
              <span>{{ step.description }}</span>
            </button>
          </div>

          <div class="grid cols-5">
            <article v-for="metric in summary.metrics" :key="metric.label" class="metric" :class="metric.tone">
              <span>{{ metric.label }}</span>
              <strong>{{ metric.value }}</strong>
              <small>{{ metric.detail }}</small>
            </article>
          </div>

          <div class="grid cols-2">
            <section class="panel">
              <div class="panel-head">
                <div>
                  <h2>今日执行队列</h2>
                  <p>实时任务状态与失败入口</p>
                </div>
                <button class="btn primary" type="button" @click="switchPage('execution')">查看执行中心</button>
              </div>
              <div class="panel-body table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>任务</th>
                      <th>场景</th>
                      <th>环境</th>
                      <th>状态</th>
                      <th>开始时间</th>
                      <th>操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="task in summary.executionQueue" :key="task.name">
                      <td>{{ task.name }}</td>
                      <td>{{ task.scenario }}</td>
                      <td>{{ task.environment }}</td>
                      <td><span class="status" :class="task.statusTone">{{ task.status }}</span></td>
                      <td>{{ task.startTime }}</td>
                      <td>
                        <button class="link" type="button" @click="switchPage(task.targetPage)">
                          {{ task.actionLabel }}
                        </button>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </section>

            <section class="panel">
              <div class="panel-head">
                <div>
                  <h2>质量风险</h2>
                  <p>失败分类、AI 自愈和稳定性趋势</p>
                </div>
                <button class="btn" type="button" @click="switchPage('healing')">处理失败</button>
              </div>
              <div class="panel-body split">
                <div>
                  <div class="donut" :style="donutStyle">
                    <span>{{ summary.qualityRisk.passRate }}%</span>
                  </div>
                  <div class="legend">
                    <div
                      v-for="item in summary.qualityRisk.resultDistribution"
                      :key="item.label"
                      class="legend-row"
                    >
                      <span><i class="swatch" :style="{ background: item.color }"></i>{{ item.label }}</span>
                      <strong>{{ item.value }}</strong>
                    </div>
                  </div>
                </div>

                <div class="bar-chart">
                  <div v-for="item in summary.qualityRisk.failureTop5" :key="item.name" class="bar">
                    <span>{{ item.name }}</span>
                    <div class="bar-track">
                      <div class="bar-fill" :style="{ width: item.percentage + '%' }"></div>
                    </div>
                    <b>{{ item.count }}</b>
                  </div>
                </div>
              </div>
            </section>
          </div>
        </section>

        <section v-else-if="activePage === 'recording'" class="recording-page">
          <div v-if="recordingCenter.fromFallback" class="notice warn">录制服务暂未连接，当前显示本地录制种子数据。</div>
          <div v-if="recordingError" class="notice bad">{{ recordingError }}</div>

          <div class="grid cols-5">
            <article
              v-for="metric in recordingCenter.metrics"
              :key="metric.label"
              class="metric"
              :class="metric.tone"
            >
              <span>{{ metric.label }}</span>
              <strong>{{ metric.value }}</strong>
              <small>{{ metric.detail }}</small>
            </article>
          </div>

          <section class="panel">
            <div class="panel-head">
              <div>
                <h2>录制列表</h2>
                <p>手动操作录制和 AI 录制均在此沉淀，可回放、转换或复用</p>
              </div>
              <div class="toolbar">
                <label class="search" aria-label="搜索录制">
                  <span aria-hidden="true">⌕</span>
                  <input v-model="recordingSearch" placeholder="搜索录制名称或应用">
                </label>
                <button class="btn" type="button" disabled>导入录制</button>
                <button class="btn" type="button" disabled>AI 录制</button>
                <button class="btn primary" type="button" @click="openManualModal">手动操作录制</button>
              </div>
            </div>
            <div class="tabs">
              <button class="tab-btn active" type="button">我的录制</button>
              <button class="tab-btn" type="button" disabled>团队录制</button>
            </div>
            <div class="panel-body table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>录制名称</th>
                    <th>应用</th>
                    <th>环境</th>
                    <th>模式</th>
                    <th>状态</th>
                    <th>步骤数</th>
                    <th>录制时间</th>
                    <th>产物</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="recording in filteredRecordings"
                    :key="recording.id"
                    :class="{ selected: selectedRecording?.id === recording.id }"
                  >
                    <td>
                      <button class="table-title" type="button" @click="selectRecording(recording)">
                        {{ recording.recordingName }}
                      </button>
                    </td>
                    <td>{{ recording.appName }}</td>
                    <td>{{ recording.envName }}</td>
                    <td><span class="status gray">{{ modeLabel(recording.recordingMode) }}</span></td>
                    <td><span class="status" :class="recording.statusTone">{{ statusLabel(recording.status) }}</span></td>
                    <td>{{ recording.stepCount }}</td>
                    <td>{{ recording.createdAt }}</td>
                    <td>{{ recording.dslScriptId || '待生成' }}</td>
                    <td>
                      <div class="row-actions">
                        <button
                          v-for="action in availableRecordingActions(recording)"
                          :key="action"
                          class="link"
                          type="button"
                          :disabled="recordingBusy"
                          @click="runRecordingAction(recording, action)"
                        >
                          {{ actionLabel(action) }}
                        </button>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!filteredRecordings.length" class="empty-state">没有匹配的录制资产。</div>
            </div>
          </section>

          <div class="grid cols-2">
            <section class="panel">
              <div class="panel-head">
                <div>
                  <h2>最近录制回放</h2>
                  <p>关键截图、DOM 快照和步骤控制</p>
                </div>
                <button class="btn" type="button" disabled>导出步骤</button>
              </div>
              <div class="panel-body">
                <div class="mini-browser">
                  <div class="browser-bar">
                    <span class="dot"></span>
                    <span class="dot"></span>
                    <span class="dot"></span>
                    <strong>{{ selectedRecording?.startUrl || '未选择录制' }}</strong>
                  </div>
                  <div class="browser-screen">
                    <div class="fake-left">
                      <div style="width:70%"></div>
                      <div style="width:92%"></div>
                      <div style="width:60%"></div>
                      <div style="width:86%"></div>
                    </div>
                    <div class="fake-shop">
                      <strong>{{ selectedRecording?.appName || '选择一条录制' }}</strong>
                      <div class="field compact"><input value="admin" readonly></div>
                      <div class="field compact"><input value="******" readonly></div>
                      <button class="btn primary" type="button">登录</button>
                      <div class="fake-grid">
                        <div class="fake-card"></div>
                        <div class="fake-card"></div>
                        <div class="fake-card"></div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </section>

            <section class="panel">
              <div class="panel-head">
                <div>
                  <h2>步骤列表</h2>
                  <p>录制步骤可确认、删除或转 DSL</p>
                </div>
                <button
                  class="btn primary"
                  type="button"
                  :disabled="!selectedRecording || selectedRecording.status !== 'script_review' || recordingBusy"
                  @click="convertSelectedRecording(selectedRecording)"
                >
                  转为 DSL
                </button>
              </div>
              <div class="panel-body steps">
                <div v-if="recordingLoading" class="empty-state">正在加载录制数据...</div>
                <div v-else-if="!selectedSteps.length" class="empty-state">录制中会先沉淀会话，停止后展示步骤和快照。</div>
                <div v-for="step in selectedSteps" :key="step.stepIndex" class="step-row">
                  <span class="step-no">{{ step.stepIndex }}</span>
                  <div>
                    <strong>{{ step.title }}</strong>
                    <span>{{ step.actionType }} {{ step.target }} {{ step.value ? `= ${step.value}` : '' }}</span>
                    <small>{{ step.screenshotRef }} · {{ step.domSnapshotRef }}</small>
                  </div>
                  <span class="status" :class="step.status">{{ stepStatusLabel(step.status) }}</span>
                </div>
              </div>
            </section>
          </div>

          <section class="panel">
            <div class="panel-head">
              <div>
                <h2>AI 录制工作区</h2>
                <p>AI 先摸清页面元素，再设计测试点，生成 DSL 草稿并进入人工审核</p>
              </div>
              <button class="btn primary" type="button" disabled>新建 AI 录制</button>
            </div>
            <div class="panel-body ai-workspace">
              <div class="grid cols-4">
                <div class="step-row"><span class="step-no">1</span><div><strong>元素摸底</strong><span>扫描按钮、输入框、表格、弹窗和候选 selector。</span></div><span class="status ok">完成</span></div>
                <div class="step-row"><span class="step-no">2</span><div><strong>测试点设计</strong><span>覆盖正向、异常、边界、权限、空状态和错误态。</span></div><span class="status run">规划中</span></div>
                <div class="step-row"><span class="step-no">3</span><div><strong>草稿生成</strong><span>生成 JSON / YAML DSL 草稿，保留关键截图和 DOM 快照。</span></div><span class="status warn">待接入</span></div>
                <div class="step-row"><span class="step-no">4</span><div><strong>人工审核</strong><span>审核测试点、断言、selector 和发布风险。</span></div><span class="status warn">待审核</span></div>
              </div>
            </div>
          </section>
        </section>

        <section v-else class="placeholder panel">
          <div class="panel-head">
            <div>
              <h2>{{ currentTitle }}</h2>
              <p>{{ currentDesc }}</p>
            </div>
            <button class="btn primary" type="button" @click="switchPage('dashboard')">返回工作台</button>
          </div>
          <div class="placeholder-body">
            <strong>模块入口已接入</strong>
            <span>当前实现聚焦工作台首页和录制中心，后续可按侧边栏顺序逐页扩展。</span>
          </div>
        </section>
      </section>
    </main>

    <div v-if="showManualModal" class="modal-backdrop" @click.self="closeManualModal">
      <form class="modal" @submit.prevent="submitManualRecording">
        <div class="modal-head">
          <div>
            <h2>手动操作录制</h2>
            <p>创建录制会话并启动浏览器，停止后生成步骤、关键截图和 DOM 快照。</p>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="closeManualModal">×</button>
        </div>

        <div class="modal-body grid cols-2">
          <label class="field">
            <span>被测应用</span>
            <select v-model="manualForm.appId" required>
              <option v-for="item in appOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <label class="field">
            <span>执行环境</span>
            <select v-model="manualForm.envId" required>
              <option v-for="item in envOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <label class="field span-2">
            <span>录制名称</span>
            <input v-model.trim="manualForm.recordingName" maxlength="128" required>
          </label>
          <label class="field span-2">
            <span>起始 URL</span>
            <input v-model.trim="manualForm.startUrl" type="url" required>
          </label>
          <label class="field">
            <span>浏览器</span>
            <select v-model="manualForm.browserType" required>
              <option v-for="item in browserOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <div class="field">
            <span>捕获策略</span>
            <label class="check-row"><input v-model="captureSelections" type="checkbox" value="screenshots">关键截图</label>
            <label class="check-row"><input v-model="captureSelections" type="checkbox" value="domSnapshots">DOM 快照</label>
            <label class="check-row"><input v-model="captureSelections" type="checkbox" value="fullVideo">完整视频</label>
          </div>
        </div>

        <div class="modal-actions">
          <button class="btn" type="button" :disabled="recordingBusy" @click="closeManualModal">取消</button>
          <button class="btn primary" type="submit" :disabled="recordingBusy">
            {{ recordingBusy ? '启动中...' : '创建并开始录制' }}
          </button>
        </div>
      </form>
    </div>

    <div v-if="showRecordingDetail" class="modal-backdrop" @click.self="closeRecordingDetail">
      <section class="modal artifact-modal">
        <div class="modal-head">
          <div>
            <h2>{{ selectedRecording?.recordingName || '录制详情' }}</h2>
            <p>{{ selectedRecording?.appName || '-' }} / {{ selectedRecording?.envName || '-' }} / {{ statusLabel(selectedRecording?.status) }}</p>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="closeRecordingDetail">×</button>
        </div>

        <div class="tabs artifact-tabs">
          <button
            v-for="tab in recordingDetailTabs"
            :key="tab.key"
            class="tab-btn"
            :class="{ active: recordingDetailTab === tab.key }"
            type="button"
            :aria-pressed="recordingDetailTab === tab.key"
            @click="recordingDetailTab = tab.key"
          >
            {{ tab.label }}
          </button>
        </div>

        <div class="modal-body artifact-body">
          <div v-if="recordingDetailTab === 'details'" class="detail-grid">
            <label>
              <span>录制 ID</span>
              <strong>{{ selectedRecording?.id || '-' }}</strong>
            </label>
            <label>
              <span>起始 URL</span>
              <strong>{{ selectedRecording?.startUrl || '-' }}</strong>
            </label>
            <label>
              <span>浏览器</span>
              <strong>{{ selectedRecording?.browserType || '-' }}</strong>
            </label>
            <label>
              <span>步骤数</span>
              <strong>{{ selectedRecording?.stepCount ?? 0 }}</strong>
            </label>
            <label>
              <span>录制时间</span>
              <strong>{{ selectedRecording?.createdAt || '-' }}</strong>
            </label>
            <label>
              <span>更新时间</span>
              <strong>{{ selectedRecording?.updatedAt || '-' }}</strong>
            </label>
            <label class="span-2">
              <span>DSL 产物</span>
              <strong>{{ selectedRecording?.dslScriptId || '待生成' }}</strong>
            </label>
          </div>

          <pre v-else-if="recordingDetailTab === 'raw'" class="code-block">{{ selectedRawRecordingDraft }}</pre>
          <pre v-else-if="recordingDetailTab === 'pytest'" class="code-block">{{ selectedPytestCode }}</pre>
          <pre v-else-if="recordingDetailTab === 'dsl'" class="code-block">{{ selectedDslDraft }}</pre>
          <pre v-else class="code-block">{{ selectedRecordingLog }}</pre>
        </div>
      </section>
    </div>
  </div>
</template>
