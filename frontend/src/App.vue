<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import LoginPage from './components/auth/LoginPage.vue';
import ScenarioDesigner from './components/scenario/ScenarioDesigner.vue';
import ScriptVariablesWorkspace from './components/data/ScriptVariablesWorkspace.vue';
import UserManagementWorkspace from './components/users/UserManagementWorkspace.vue';
import {
  bootstrapAuthentication,
  logout as logoutAuthentication
} from './services/authApi.js';
import {
  captureApiSession,
  createApiSessionGuard,
  invalidateApiSession,
  isApiSessionCurrent,
  setForbiddenHandler,
  setUnauthorizedHandler
} from './services/apiClient.js';
import {
  debugDslScript,
  fallbackDslDesigner,
  fetchDslDesigner,
  fetchDslScript,
  fetchDslVersions,
  formatDslScript,
  publishDslScript,
  saveDslScript,
  validateDslScript
} from './services/dslApi.js';
import {
  createScenario,
  fallbackScenarioDesigner,
  fetchScenario,
  fetchScenarioDesigner,
  fetchScenarioVersions,
  publishScenario,
  runScenario,
  saveScenario,
  validateScenario
} from './services/scenarioApi.js';
import {
  captureAuthState,
  createAuthState,
  createDataset,
  createEnvironmentVariable,
  createExecutionEnvironment,
  createMockRule,
  createTestAccount,
  createTestApplication,
  deleteExecutionEnvironment,
  deleteAuthState,
  deleteTestApplication,
  fallbackDataCenter,
  fetchAuthStates,
  fetchDataCenter,
  filterUsableAuthProfiles,
  generateAiDatasetRecords,
  importDatasetRecords,
  revealEnvironmentVariable,
  revealTestAccountSecret,
  updateExecutionEnvironment,
  updateAuthStateStatus,
  uploadAuthStateScript,
  validateAuthState,
  updateTestApplication
} from './services/dataApi.js';
import {
  createAssertionRule,
  deleteAssertionRule,
  fallbackAssertionCenter,
  fetchAssertionCenter,
  fetchAssertionReferences,
  fetchAssertionRule,
  updateAssertionRule,
  validateAssertionExpression
} from './services/assertionApi.js';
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
} from './services/executionApi.js';
import {
  analyzeFailure,
  applyHealingSuggestion,
  autoRepairHealingRecord,
  fallbackHealingCenter,
  fetchHealingCenter,
  fetchHealingRecord,
  verifyHealingRecord
} from './services/healingApi.js';
import {
  exportReport,
  fallbackReportCenter,
  fallbackReportDetail,
  fallbackReportFailures,
  fallbackReportList,
  fallbackReportTrends,
  fetchReportDetail,
  fetchReportFailures,
  fetchReportList,
  fetchReportOverview,
  fetchReportTrends
} from './services/reportApi.js';
import {
  confirmRecordingScript,
  convertRecordingToDsl,
  copyRecording,
  createAndStartManualRecording,
  deleteRecording,
  applyScriptAssistantPatchApi,
  fallbackRecordingCenter,
  fetchAiProviderConfig,
  fetchRecordingCenter,
  importRecordingDraft,
  replayRecording,
  runAiRecordingMvpFlow,
  saveAiProviderConfig,
  suggestScriptAssistantPatch,
  startRecording,
  stopRecording
} from './services/recordingApi.js';
import { fallbackWorkbenchSummary, fetchWorkbenchSummary } from './services/workbenchApi.js';
import {
  actionLabel,
  availableRecordingActions,
  availableRecordingMoreActions,
  buildCapturePolicy,
  buildPaginationPages,
  isNativeCodegenLaunchUrl,
  modeLabel,
  paginateItems,
  recordingStatusLabel,
  statusLabel,
  stepStatusLabel,
  versionArtifactUrl
} from './services/recordingPresentation.js';

const authenticationState = ref('checking');
const currentUser = ref(null);
const authenticationMessage = ref('');
const authorizationMessage = ref('');
const activePage = ref('');
const loading = ref(true);
const recordingLoading = ref(false);
const recordingBusy = ref(false);
const recordingError = ref('');
const dslLoading = ref(false);
const dslBusy = ref(false);
const dslError = ref('');
const dslMessage = ref('');
const scenarioLoading = ref(false);
const scenarioBusy = ref(false);
const scenarioError = ref('');
const scenarioMessage = ref('');
const dslDebugDrawerOpen = ref(false);
const dslVersionsOpen = ref(false);
const scenarioVersionsOpen = ref(false);
const showManualModal = ref(false);
const showImportModal = ref(false);
const showAiModal = ref(false);
const showScriptAssistantModal = ref(false);
const importFileInput = ref(null);
const selectedImportFile = ref(null);
const aiNaturalLanguageFileInput = ref(null);
const selectedAiNaturalLanguageFile = ref(null);
const scriptAssistantScreenshotInput = ref(null);
const recordingSearch = ref('');
const recordingPage = ref(1);
const recordingPageSize = ref(5);
const expandedRecordingActionId = ref('');
const selectedRecording = ref(null);
const captureSelections = ref(['fullVideo']);
const recordingDetailMode = ref('view');
const detailActionMessage = ref('');
const recordingVideoElement = ref(null);
const recordingVideoPlayback = ref({
  recordingId: '',
  playing: false,
  startedAt: '',
  videoUrl: '',
  fallback: false,
  frames: []
});
const recordingValidation = ref({
  recordingId: '',
  running: false,
  executedAt: '',
  results: [],
  finalScreenshot: null,
  validationVideoPath: '',
  validationVideoUrl: ''
});
const useValidationAuthPrecondition = ref(true);
const imagePreview = ref({
  open: false,
  src: '',
  title: '',
  target: '',
  ref: ''
});
const nativeCodegenLaunch = ref(null);
const scenarioZoom = ref(100);
const draggedScenarioNode = ref(null);
const REPLAY_STARTED_NOTICE = '已在后台发起 Playwright 无头执行验证，请查看左侧控制台日志和右侧最终状态截图。';
const SCRIPT_CONFIRM_REQUIRED_NOTICE = '请先确认脚本，确认后再转为 DSL。';
const SCRIPT_CONFIRMED_NOTICE = '脚本已确认，可以转为 DSL。';
const rawDraftExpanded = ref(false);
const detailDraft = ref({
  recordingName: '',
  startUrl: '',
  rawRecordingDraft: ''
});
const aiProviderConfig = ref({
  apiEndpoint: 'https://api.openai.com/v1/chat/completions',
  apiToken: '',
  modelName: 'gpt-4o-mini',
  timeoutSeconds: 60,
  tokenConfigured: false,
  visionEnabled: true
});
const systemAiProviderForm = ref({
  apiEndpoint: 'https://api.openai.com/v1/chat/completions',
  apiToken: '',
  modelName: 'gpt-4o-mini',
  timeoutSeconds: 60,
  visionEnabled: true
});
const settingsBusy = ref(false);
const settingsError = ref('');
const settingsMessage = ref('');
function emptyScriptAssistantDraft() {
  return {
    recordingId: '',
    recordingName: '',
    instruction: '',
    originalScript: '',
    patchedScript: '',
    diffText: '',
    messages: [],
    status: 'idle',
    riskTips: [],
    screenshotName: '',
    screenshotSize: '',
    assertionScopeExpanded: false,
    previewMode: 'diff',
    applied: false
  };
}

const scriptAssistantDraft = ref(emptyScriptAssistantDraft());
const latestAiTask = ref(null);
const dslDesigner = ref(fallbackDslDesigner);
const selectedDslScript = ref(fallbackDslDesigner.selectedScript);
const dslEditorDraft = ref({
  format: fallbackDslDesigner.selectedScript?.format || 'json',
  content: fallbackDslDesigner.selectedScript?.content || ''
});
const dslVersions = ref([]);
const scenarioDesigner = ref(fallbackScenarioDesigner);
const selectedScenario = ref(fallbackScenarioDesigner.selectedScenario);
const selectedScenarioNode = ref(fallbackScenarioDesigner.selectedScenario?.nodes?.[1] || null);
const selectedScenarioEdge = ref(null);
const scenarioVersions = ref([]);
const dataCenter = ref(fallbackDataCenter);
const activeDataTab = ref('accounts');
const dataBusy = ref(false);
const dataError = ref('');
const dataMessage = ref('');
const dataSearch = ref('');
const dataStatusFilter = ref('all');
const dataPage = ref(1);
const dataPageSize = ref(10);
const dataDrawerOpen = ref(false);
const dataDrawerMode = ref('create');
const dataDrawerDraft = ref({});
const authStateScriptInput = ref(null);
const selectedAuthStateScript = ref(null);
const dataDeleteDialog = ref({ open: false, tab: '', item: null });
const revealedSecrets = ref({});
const DEFAULT_DATASET_IMPORT_TEXT = 'username,role\nbuyer01,buyer\nvip01,vip';
const datasetImportText = ref(DEFAULT_DATASET_IMPORT_TEXT);
const selectedDatasetId = ref(fallbackDataCenter.datasets?.[0]?.id || '');
const aiDataForm = ref({
  targetDatasetId: fallbackDataCenter.aiGenerationPresets?.[0]?.targetDatasetId || fallbackDataCenter.datasets?.[0]?.id || '',
  businessObject: fallbackDataCenter.aiGenerationPresets?.[0]?.businessObject || '电商用户账号',
  generateCount: fallbackDataCenter.aiGenerationPresets?.[0]?.generateCount || 50,
  dataType: fallbackDataCenter.aiGenerationPresets?.[0]?.dataType || 'normal_boundary',
  fieldDescription: fallbackDataCenter.aiGenerationPresets?.[0]?.fieldDescription || 'username/password/role'
});
const assertionCenter = ref(fallbackAssertionCenter);
const activeAssertionTab = ref('all');
const assertionBusy = ref(false);
const assertionError = ref('');
const assertionMessage = ref('');
const assertionSearch = ref('');
const assertionTypeFilter = ref('all');
const assertionDrawerOpen = ref(false);
const assertionDrawerMode = ref('create');
const selectedAssertionRule = ref(fallbackAssertionCenter.selectedRule);
const assertionDraft = ref({});
const assertionValidation = ref(null);
const assertionReferences = ref(null);
const executionCenter = ref(fallbackExecutionCenter);
const activeExecutionTab = ref('immediate');
const executionBusy = ref(false);
const executionError = ref('');
const executionMessage = ref('');
const executionSearch = ref('');
const executionFilters = ref({
  appId: 'all',
  envId: 'all',
  scenarioId: 'all',
  status: 'all',
  executor: 'all'
});
const executionDrawerOpen = ref(false);
const executionDetailDrawerOpen = ref(false);
const executionTaskDraft = ref({});
const selectedExecutionTask = ref(fallbackExecutionCenter.selectedTask);
const executionLogs = ref(fallbackExecutionCenter.selectedTask?.logs || []);
const healingAnalysis = ref(null);
const executionExecutorOptions = computed(() => {
  const executor = executionCurrentExecutor.value;
  if (executor) {
    return [{ value: executor, label: executor }];
  }
  return executionCenter.value.executorOptions || [];
});
const healingCenter = ref(fallbackHealingCenter);
const activeHealingTab = ref('analysis');
const healingBusy = ref(false);
const healingError = ref('');
const healingMessage = ref('');
const healingSearch = ref('');
const selectedHealingRecord = ref(fallbackHealingCenter.selectedRecord);
const selectedHealingSuggestionId = ref(fallbackHealingCenter.selectedRecord?.suggestions?.[0]?.id || '');
const healingAutoRepairEnabled = ref(true);
const reportCenter = ref(fallbackReportCenter);
const activeReportTab = ref('overview');
const reportBusy = ref(false);
const reportError = ref('');
const reportMessage = ref('');
const reportFilters = ref({
  dateRange: 'last7days',
  appId: 'app_001',
  envId: 'all',
  scenarioId: 'all',
  status: 'all'
});
const reportTrends = ref(fallbackReportTrends);
const reportFailures = ref(fallbackReportFailures);
const reportList = ref(fallbackReportList);
const selectedReportDetail = ref(null);
const selectedReportRow = ref(null);
const reportViewMode = ref('list');
const reportExportResult = ref(null);
const selectedAllureSuiteCaseId = ref('');
const allureSuiteSearch = ref('');
const allureSuiteDetailTab = ref('overview');

const HIDDEN_NAV_KEYS = new Set(['dsl', 'assertion', 'healing']);
const MENU_PERMISSION_MAP = Object.freeze({
  dashboard: 'menu.dashboard.view',
  recording: 'menu.recording.view',
  scenario: 'menu.scenario.view',
  data: 'menu.data.view',
  execution: 'menu.execution.view',
  report: 'menu.report.view',
  users: 'menu.users.view',
  settings: 'menu.settings.view'
});
const RECORDING_MUTATION_ACTIONS = new Set(['start', 'retry', 'stop', 'convert', 'edit', 'copy', 'delete']);
const SCENARIO_RUN_COMMAND = /运行场景|执行场景/;
const SCENARIO_MANAGE_COMMAND = /新建场景|新建模块|创建模块|导入脚本用例|删除场景|复制场景|场景配置|校验|保存场景|删除节点|添加变量|删除变量|确认删除|确认/;
const scenarioWorkspace = ref(null);
let scenarioCommandObserver = null;

function hasPermission(key) {
  return Boolean(key) && (currentUser.value?.permissionKeys || []).includes(key);
}

const currentUserInitial = computed(() => (
  currentUser.value?.username?.trim()?.charAt(0)
  || currentUser.value?.name?.trim()?.charAt(0)
  || '?'
));
const executionCurrentExecutor = computed(() => (
  currentUser.value?.username?.trim()
  || currentUser.value?.name?.trim()
  || ''
));
function executionExecutorName(task) {
  return executionCurrentExecutor.value || task?.executor || '-';
}
const canManageRecording = computed(() => hasPermission('action.recording.manage'));
const canManageScenario = computed(() => hasPermission('action.scenario.manage'));
const canRunScenario = computed(() => hasPermission('action.execution.run'));
const canReadData = computed(() => hasPermission('menu.data.view'));
const canManageData = computed(() => hasPermission('action.data.manage'));
const canRunExecution = computed(() => hasPermission('action.execution.run'));
const canExportReport = computed(() => hasPermission('action.report.export'));
const canManageUsers = computed(() => hasPermission('action.users.manage'));
const canManageSettings = computed(() => hasPermission('action.settings.manage'));

const summary = ref({
  navItems: fallbackWorkbenchSummary.navItems,
  processFlow: [],
  metrics: [],
  executionQueue: [],
  qualityRisk: { resultDistribution: [], failureTop5: [] },
  fromFallback: false
});
const dashboardMetrics = computed(() => (
  (summary.value.metrics || []).filter((metric) => metric.label !== '有效 DSL')
));
const visibleNavItems = computed(() => (
  (summary.value.navItems || []).filter((item) => (
    !HIDDEN_NAV_KEYS.has(item.key)
    && hasPermission(MENU_PERMISSION_MAP[item.key])
  ))
));

const recordingCenter = ref(fallbackRecordingCenter);

function defaultManualForm() {
  return {
    appId: 'app_001',
    envId: 'env_test',
    authProfileId: '',
    recordingName: '登录流程录制',
    startUrl: 'https://test.shop.com/login',
    browserType: 'chromium'
  };
}

const manualForm = ref(defaultManualForm());

function defaultImportForm() {
  return {
    appId: 'app_001',
    envId: 'env_test',
    recordingName: '导入登录录制',
    startUrl: 'https://test.shop.com/login',
    browserType: 'chromium',
    sourceFileName: '',
    rawRecordingDraft: `from playwright.sync_api import Page, expect


def test_example(page: Page) -> None:
    page.goto("https://test.shop.com/login")
    page.locator("#username").fill("admin")
    page.locator("#password").fill("******")
    page.locator("#loginBtn").click()
    expect(page).to_have_title("首页")
`
  };
}

const importForm = ref(defaultImportForm());

function defaultAiNaturalLanguageYaml() {
  return [
    'businessGoal: 以普通买家身份登录，搜索 iPhone，加入购物车并走到支付确认页，不提交真实支付。',
    'startUrl: https://test.shop.com/login',
    'allowScope:',
    '  - https://test.shop.com/*',
    'deniedActions:',
    '  - 真实支付',
    '  - 删除数据',
    '  - 修改权限',
    'executionMode: ai',
    'aiApiEndpoint: https://api.openai.com/v1/chat/completions',
    'aiApiToken: ',
    'accountStrategy: account_pool',
    'outputFormat: json_yaml',
    'minConfidence: 85'
  ].join('\n');
}

function defaultAiForm() {
  return {
    appId: 'app_001',
    envId: 'env_test',
    authProfileId: '',
    businessGoal: '以普通买家身份登录，搜索 iPhone，加入购物车并走到支付确认页，不提交真实支付。',
    startUrl: 'https://test.shop.com/login',
    allowScope: 'https://test.shop.com/*',
    deniedActions: '真实支付\n删除数据\n修改权限',
    naturalLanguageScript: '以普通买家身份登录，搜索 iPhone，加入购物车并走到支付确认页，不提交真实支付。',
    naturalLanguageScriptYaml: defaultAiNaturalLanguageYaml(),
    executionMode: 'ai',
    aiApiEndpoint: 'https://api.openai.com/v1/chat/completions',
    aiApiToken: '',
    accountStrategy: 'account_pool',
    outputFormat: 'json_yaml',
    minConfidence: 85
  };
}

const aiForm = ref(defaultAiForm());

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
  users: ['用户管理', '管理平台用户、角色权限、应用范围和操作审计'],
  recordingDetail: ['录制任务详情', '查看原始录制稿并执行验证'],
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

const detailModeText = {
  view: '详情',
  edit: '编辑',
  copy: '复制编辑'
};

const currentTitle = computed(() => {
  if (activePage.value === 'recordingDetail') {
    return recordingDetailMode.value === 'view' ? '录制任务详情' : '编辑录制任务';
  }
  return pageMeta[activePage.value]?.[0] || '工作台';
});
const currentDesc = computed(() => {
  if (activePage.value === 'recordingDetail') {
    return selectedRecording.value?.recordingName || pageMeta.recordingDetail[1];
  }
  return pageMeta[activePage.value]?.[1] || '';
});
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

const recordingPagination = computed(() => paginateItems(
  filteredRecordings.value,
  recordingPage.value,
  recordingPageSize.value
));
const paginatedRecordings = computed(() => recordingPagination.value.items);
const recordingPaginationPages = computed(() => buildPaginationPages(
  recordingPagination.value.currentPage,
  recordingPagination.value.totalPages
));
const selectedSteps = computed(() => selectedRecording.value?.steps || []);
const selectedRawRecordingDraft = computed(() => selectedRecording.value?.rawRecordingDraft || '原始录制稿尚未生成。');
const selectedAiYamlScript = computed(() => selectedRecording.value?.naturalLanguageScriptYaml || '暂未上传 YAML 脚本。');
const selectedRecordingVideoFrames = computed(() => buildRecordingVideoFrames(selectedRecording.value));
const recordingVideoFallbackFrames = computed(() => (
  recordingVideoPlayback.value.frames?.length
    ? recordingVideoPlayback.value.frames
    : selectedRecordingVideoFrames.value
));
const recordingVideoStatusLabel = computed(() => {
  const status = selectedRecording.value?.recordingVideoStatus;
  if (status === 'ready') {
    return '视频已生成';
  }
  if (status === 'recording') {
    return '录制中';
  }
  if (status === 'unavailable') {
    return '无视频';
  }
  return '待生成';
});
const isSelectedVideoPlaying = computed(() => {
  return Boolean(
    selectedRecording.value?.id
    && recordingVideoPlayback.value.recordingId === selectedRecording.value.id
    && recordingVideoPlayback.value.playing
  );
});
const aiExecutionStatusLabel = computed(() => {
  const status = selectedRecording.value?.aiExecutionStatus;
  if (status === 'started') {
    return '已启动';
  }
  if (status === 'blocked') {
    return '待处理';
  }
  if (status === 'failed') {
    return '启动失败';
  }
  return '待启动';
});
const aiExecutionStatusTone = computed(() => {
  const status = selectedRecording.value?.aiExecutionStatus;
  if (status === 'started') {
    return 'ok';
  }
  if (status === 'blocked') {
    return 'warn';
  }
  if (status === 'failed') {
    return 'bad';
  }
  return 'gray';
});
function recordingArtifactLabel(recording) {
  return recording?.dslScriptId || recording?.sourceFileName || '待生成';
}

const isRecordingDetailEditable = computed(() => recordingDetailMode.value !== 'view');
const detailValidationStats = computed(() => {
  const results = recordingValidation.value.results || [];
  return {
    total: results.length,
    passed: results.filter((item) => item.status === 'passed').length,
    failed: results.filter((item) => item.status === 'failed').length
  };
});
const finalValidationScreenshot = computed(() => {
  const recording = selectedRecording.value;
  if (!recording) {
    return {
      title: '暂无录制任务',
      target: '',
      ref: '',
      status: 'pending',
      capturedAt: '-',
      dataUrl: ''
    };
  }
  if (recordingValidation.value.recordingId === recording.id && recordingValidation.value.finalScreenshot) {
    return recordingValidation.value.finalScreenshot;
  }
  if (recording.validationFinalScreenshot) {
    return buildFinalValidationScreenshot(
      recording,
      buildRecordingValidationResults(recording),
      recording.validationExecutedAt || recording.replayStartedAt || recording.updatedAt
    );
  }

  const fallbackResults = buildRecordingValidationResults(recording);
  return buildFinalValidationScreenshot(
    recording,
    fallbackResults,
    recording.validationExecutedAt || recording.replayStartedAt || recording.updatedAt || recording.createdAt
  );
});
const hasFinalValidationScreenshot = computed(() => (
  isRealValidationScreenshotDataUrl(finalValidationScreenshot.value?.dataUrl)
));
const detailValidationOutput = computed(() => {
  const recording = selectedRecording.value;
  if (!recording?.rawRecordingDraft) {
    return '原始录制稿尚未生成，暂不能执行验证。';
  }
  if (recording.validationLog) {
    return recording.validationLog;
  }
  if (recordingValidation.value.recordingId !== recording.id || !recordingValidation.value.results.length) {
    return [
      '等待执行验证',
      `录制任务：${recording.recordingName}`,
      `浏览器：${recording.browserType || 'chromium'}`,
      `脚本步骤：${buildRecordingValidationResults(recording).length} 条`,
      '',
      '点击“执行验证”后，将按原始录制稿逐步校验并输出最终截图。'
    ].join('\n');
  }
  const stats = detailValidationStats.value;
  return [
    'Running 1 test using 1 worker',
    '',
    `[1/1] [${recording.browserType || 'chromium'}] › tests/recording-validation/${recording.id}.spec.ts › ${recording.recordingName}`,
    `逐步校验：通过 ${stats.passed} · 失败 ${stats.failed}`,
    '',
    stats.failed ? `${stats.failed} failed` : `1 passed (${stats.total} steps)`,
    `最终截图：${finalValidationScreenshot.value.ref || '页面快照已生成'}`,
    `执行时间：${recordingValidation.value.executedAt || '-'}`
  ].join('\n');
});
const dslEditorLines = computed(() => {
  const lineCount = Math.max(1, dslEditorDraft.value.content.split(/\r?\n/).length);
  return Array.from({ length: lineCount }, (_, index) => index + 1);
});
const dslValidationErrors = computed(() => selectedDslScript.value?.validationErrors || []);
const dslDebugLogs = computed(() => selectedDslScript.value?.debugLogs || []);
const dslEvidence = computed(() => selectedDslScript.value?.evidence || { screenshots: [], domSnapshots: [] });
const scenarioNodes = computed(() => selectedScenario.value?.nodes || []);
const scenarioEdges = computed(() => selectedScenario.value?.edges || []);
const scenarioValidationErrors = computed(() => selectedScenario.value?.validationErrors || []);
const scenarioSelectedDsl = computed(() => {
  const dslId = selectedScenarioNode.value?.config?.dslScriptId;
  return scenarioDesigner.value.availableDslScripts?.find((item) => item.id === dslId) || null;
});
const scenarioMiniMapNodes = computed(() => {
  return scenarioNodes.value.map((node) => ({
    ...node,
    miniStyle: {
      left: `${Math.max(4, node.x / 9)}px`,
      top: `${Math.max(4, node.y / 9)}px`
    }
  }));
});
const activeDataTabConfig = computed(() => {
  return dataCenter.value.tabs?.find((tab) => tab.key === activeDataTab.value) || dataCenter.value.tabs?.[0] || null;
});
const filteredDataApplications = computed(() => filterDataItems(dataCenter.value.applications || [], [
  'value',
  'label',
  'owner',
  'description',
  'status'
]));
const filteredDataExecutionEnvironments = computed(() => filterDataItems(dataCenter.value.executionEnvironments || [], [
  'value',
  'label',
  'baseUrl',
  'description',
  'status'
]));
const filteredDataAuthProfiles = computed(() => filterDataItems(dataCenter.value.authProfiles || [], [
  'name',
  'appName',
  'envName',
  'role',
  'status'
]));
const recordingApplicationOptions = computed(() => {
  const applications = (dataCenter.value.applications || []).filter((item) => item.status !== 'disabled');
  return applications.length
    ? applications.map((item) => ({ value: item.value, label: item.label }))
    : [{ value: 'app_001', label: '电商系统' }];
});
const recordingEnvironmentOptions = computed(() => {
  const environments = (dataCenter.value.executionEnvironments || []).filter((item) => item.status !== 'disabled');
  return environments.length
    ? environments.map((item) => ({ value: item.value, label: item.label }))
    : [{ value: 'env_test', label: 'test' }];
});
const recordingAuthProfileOptions = computed(() => filterUsableAuthProfiles(
  dataCenter.value.authProfiles || [],
  manualForm.value.appId,
  manualForm.value.envId
));
const aiRecordingAuthProfileOptions = computed(() => filterUsableAuthProfiles(
  dataCenter.value.authProfiles || [],
  aiForm.value.appId,
  aiForm.value.envId
));
const filteredDataAccounts = computed(() => filterDataItems(dataCenter.value.accounts || [], [
  'username',
  'role',
  'tags',
  'status'
]));
const filteredDataVariables = computed(() => filterDataItems(dataCenter.value.environmentVariables || [], [
  'environmentId',
  'key',
  'value',
  'type',
  'status'
]));
const filteredDataDatasets = computed(() => filterDataItems(dataCenter.value.datasets || [], [
  'name',
  'type',
  'reference',
  'owner',
  'status'
]));
const filteredDataMockRules = computed(() => filterDataItems(dataCenter.value.mockRules || [], [
  'method',
  'path',
  'matchRule',
  'status'
]));
const dataListItemsByTab = computed(() => ({
  applications: filteredDataApplications.value,
  environments: filteredDataExecutionEnvironments.value,
  authStates: filteredDataAuthProfiles.value,
  accounts: filteredDataAccounts.value,
  variables: filteredDataVariables.value,
  datasets: filteredDataDatasets.value,
  mock: filteredDataMockRules.value
}));
const dataPaginationEnabled = computed(() => Object.hasOwn(dataListItemsByTab.value, activeDataTab.value));
const activeDataListItems = computed(() => dataListItemsByTab.value[activeDataTab.value] || []);
const dataPagination = computed(() => paginateItems(
  activeDataListItems.value,
  dataPage.value,
  dataPageSize.value
));
const paginatedDataItems = computed(() => dataPagination.value.items);
const dataPaginationPages = computed(() => buildPaginationPages(
  dataPagination.value.currentPage,
  dataPagination.value.totalPages
));
const selectedDataset = computed(() => {
  return dataCenter.value.datasets?.find((dataset) => dataset.id === selectedDatasetId.value)
    || dataCenter.value.datasets?.[0]
    || null;
});
const datasetPreviewRows = computed(() => selectedDataset.value?.previewRecords?.slice(0, 5) || []);
const parsedDatasetImportRows = computed(() => parseDatasetRows(datasetImportText.value));
const latestDataAuditLogs = computed(() => dataCenter.value.auditLogs?.slice(0, 4) || []);
const activeAssertionTabConfig = computed(() => {
  return assertionCenter.value.tabs?.find((tab) => tab.key === activeAssertionTab.value)
    || assertionCenter.value.tabs?.[0]
    || null;
});
const filteredAssertionRules = computed(() => {
  const keyword = assertionSearch.value.trim().toLowerCase();
  return (assertionCenter.value.rules || []).filter((rule) => {
    if (activeAssertionTab.value === 'mine' && rule.owner !== 'QA Lead') {
      return false;
    }
    if (activeAssertionTab.value === 'shared' && !rule.shared) {
      return false;
    }
    if (assertionTypeFilter.value !== 'all' && rule.type !== assertionTypeFilter.value) {
      return false;
    }
    if (!keyword) {
      return true;
    }
    return [
      rule.name,
      rule.type,
      rule.description,
      rule.expression,
      rule.failureMessage
    ].some((value) => String(value || '').toLowerCase().includes(keyword));
  });
});
const assertionPreview = computed(() => {
  if (assertionValidation.value?.preview) {
    return assertionValidation.value.preview;
  }
  return selectedAssertionRule.value?.preview || assertionDraft.value.preview || '';
});
const activeExecutionTabConfig = computed(() => {
  return executionCenter.value.tabs?.find((tab) => tab.key === activeExecutionTab.value)
    || executionCenter.value.tabs?.[0]
    || null;
});
const filteredExecutionTasks = computed(() => {
  const keyword = executionSearch.value.trim().toLowerCase();
  const filters = executionFilters.value;
  return (executionCenter.value.tasks || []).filter((task) => {
    if (task.taskType !== activeExecutionTab.value) {
      return false;
    }
    if (filters.appId !== 'all' && task.appId !== filters.appId) {
      return false;
    }
    if (filters.envId !== 'all' && task.envId !== filters.envId) {
      return false;
    }
    if (filters.scenarioId !== 'all' && task.scenarioId !== filters.scenarioId) {
      return false;
    }
    if (filters.status !== 'all' && task.status !== filters.status) {
      return false;
    }
    const executorName = executionExecutorName(task);
    if (filters.executor !== 'all' && executorName !== filters.executor) {
      return false;
    }
    if (!keyword) {
      return true;
    }
    return [
      task.name,
      task.scenarioName,
      task.environmentName,
      executorName,
      task.statusLabel
    ].some((value) => String(value || '').toLowerCase().includes(keyword));
  });
});
const failedExecutionStep = computed(() => {
  return selectedExecutionTask.value?.steps?.find((step) => step.status === 'failed') || null;
});
const executionScreenshotLabel = computed(() => {
  const task = selectedExecutionTask.value;
  if (!task) {
    return '暂无截图';
  }
  if (task.status === 'failed') {
    return '失败截图 / DOM 快照';
  }
  if (task.status === 'running') {
    return '实时浏览器截图';
  }
  return '执行截图快照';
});
const executionDetailProgressStats = computed(() => {
  const task = selectedExecutionTask.value || {};
  const steps = Array.isArray(task.steps) ? task.steps : [];
  const countByStatus = (statuses) => steps.filter((step) => statuses.includes(step.status)).length;
  return {
    total: Number(task.totalSteps) || steps.length || 0,
    passed: countByStatus(['passed', 'success']),
    failed: countByStatus(['failed']),
    skipped: countByStatus(['skipped', 'canceled']),
    running: countByStatus(['running']),
    current: task.currentStepName || '暂无当前节点'
  };
});
const activeHealingTabConfig = computed(() => {
  return healingCenter.value.tabs?.find((tab) => tab.key === activeHealingTab.value)
    || healingCenter.value.tabs?.[0]
    || null;
});
const filteredHealingRecords = computed(() => {
  const keyword = healingSearch.value.trim().toLowerCase();
  return (healingCenter.value.records || []).filter((record) => {
    if (!healingRecordMatchesTab(record, activeHealingTab.value)) {
      return false;
    }
    if (!keyword) {
      return true;
    }
    return [
      record.taskName,
      record.scenarioName,
      record.envName,
      record.failureTypeLabel,
      record.failureSummary,
      record.executionTaskId
    ].some((value) => String(value || '').toLowerCase().includes(keyword));
  });
});
const selectedHealingSuggestion = computed(() => {
  const suggestions = selectedHealingRecord.value?.suggestions || [];
  return suggestions.find((item) => item.id === selectedHealingSuggestionId.value)
    || suggestions[0]
    || null;
});
const healingDomDiffLines = computed(() => {
  return String(selectedHealingRecord.value?.domDiff || '')
    .split(/\r?\n/)
    .map((content, index) => {
      let type = 'normal';
      if (content.trimStart().startsWith('+')) {
        type = 'added';
      } else if (content.trimStart().startsWith('-')) {
        type = 'removed';
      }
      return {
        id: `${index}-${content}`,
        content,
        type
      };
    });
});
const activeReportTabConfig = computed(() => {
  return reportCenter.value.tabs?.find((tab) => tab.key === activeReportTab.value)
    || reportCenter.value.tabs?.[0]
    || null;
});
const reportFailureItems = computed(() => {
  return reportFailures.value.items?.length
    ? reportFailures.value.items
    : reportCenter.value.failureTop5 || [];
});
const reportQualityScenarios = computed(() => reportCenter.value.qualityScenarios || []);
const reportListItems = computed(() => reportList.value.items || []);
const reportFilterOptions = computed(() => {
  return reportList.value.filterOptions
    || reportCenter.value.filterOptions
    || fallbackReportList.filterOptions
    || {};
});
const reportListPassRate = computed(() => {
  const counts = reportList.value.statusCounts || {};
  const total = Number(counts.total) || reportListItems.value.length || 0;
  if (!total) return '0.0';
  return ((Number(counts.passed) || 0) * 100 / total).toFixed(1);
});
const reportMaxTrendTotal = computed(() => {
  const max = Math.max(...(reportTrends.value.points || []).map((point) => Number(point.total) || 0), 0);
  return reportTrends.value.maxTotal || max || 1;
});
const reportTrendPoints = computed(() => {
  return (reportTrends.value.points || []).map((point) => {
    const total = Math.max(Number(point.total) || 0, 1);
    const passed = Number(point.passed) || 0;
    const failed = Number(point.failed) || 0;
    return {
      ...point,
      totalHeight: `${Math.max(12, Math.round((total / reportMaxTrendTotal.value) * 100))}%`,
      passedHeight: `${Math.max(6, Math.round((passed / total) * 100))}%`,
      failedHeight: `${Math.max(4, Math.round((failed / total) * 100))}%`
    };
  });
});
const reportDonutStyle = computed(() => distributionStyle(reportCenter.value.resultDistribution || []));
const reportEnvironmentDonutStyle = computed(() => distributionStyle(reportCenter.value.environmentDistribution || []));
const reportTotalCaseCount = computed(() => {
  const explicitTotal = toReportNumber(reportCenter.value.totalCases);
  if (explicitTotal > 0) return explicitTotal;
  return (reportCenter.value.resultDistribution || []).reduce((sum, item) => sum + toReportNumber(item.value), 0);
});
const allureBrokenCount = computed(() => {
  return reportFailureItems.value.reduce((sum, item) => {
    return isAllureBrokenFailure(item) ? sum + toReportNumber(item.count || 1) : sum;
  }, 0);
});
const allureFailureTotalCount = computed(() => {
  return reportDistributionValueByColor('#ef4444')
    || toReportNumber(reportFailures.value.totalFailures)
    || reportMetricValueByTone('red');
});
const allurePassedCount = computed(() => {
  return reportDistributionValueByColor('#16a34a')
    || reportMetricValueByTone('green');
});
const allureFailedCount = computed(() => Math.max(0, allureFailureTotalCount.value - allureBrokenCount.value));
const allureSkippedCount = computed(() => {
  const skipped = (reportCenter.value.resultDistribution || []).find((item) => {
    const label = String(item.label || '').toLowerCase();
    const color = String(item.color || '').toLowerCase();
    return color === '#f97316'
      || label.includes('skip')
      || label.includes('pending')
      || label.includes('review');
  });
  return toReportNumber(skipped?.value);
});
const allureStatusCards = computed(() => {
  const counts = reportViewMode.value === 'detail' && selectedReportDetail.value
    ? selectedReportDetail.value.summary || {}
    : reportList.value.statusCounts || {};
  const total = Math.max(toReportNumber(counts.total) || reportListItems.value.length || reportTotalCaseCount.value, 1);
  return [
    {
      key: 'passed',
      label: 'Passed',
      value: toReportNumber(counts.passed) || allurePassedCount.value,
      tone: 'passed',
      detail: '执行通过',
      percentage: formatReportPercent(toReportNumber(counts.passed) || allurePassedCount.value, total)
    },
    {
      key: 'failed',
      label: 'Failed',
      value: toReportNumber(counts.failed) || allureFailedCount.value,
      tone: 'failed',
      detail: '业务断言失败',
      percentage: formatReportPercent(toReportNumber(counts.failed) || allureFailedCount.value, total)
    },
    {
      key: 'broken',
      label: 'Broken',
      value: toReportNumber(counts.broken) || allureBrokenCount.value,
      tone: 'broken',
      detail: '环境或脚本异常',
      percentage: formatReportPercent(toReportNumber(counts.broken) || allureBrokenCount.value, total)
    },
    {
      key: 'skipped',
      label: 'Skipped',
      value: toReportNumber(counts.skipped) || allureSkippedCount.value,
      tone: 'skipped',
      detail: '未执行或待确认',
      percentage: formatReportPercent(toReportNumber(counts.skipped) || allureSkippedCount.value, total)
    }
  ];
});
const allureFailureCategories = computed(() => {
  const categories = new Map();
  reportFailureItems.value.forEach((item) => {
    const label = item.failureTypeLabel || item.failureType || '未分类失败';
    const current = categories.get(label) || {
      label,
      count: 0,
      tone: isAllureBrokenFailure(item) ? 'broken' : 'failed',
      examples: []
    };
    current.count += toReportNumber(item.count || 1);
    if (current.examples.length < 2) {
      current.examples.push(item.name || item.scenarioName || item.executionTaskId || '-');
    }
    categories.set(label, current);
  });
  const maxCount = Math.max(...Array.from(categories.values()).map((item) => item.count), 1);
  return Array.from(categories.values())
    .sort((left, right) => right.count - left.count)
    .slice(0, 5)
    .map((item) => ({
      ...item,
      width: `${Math.max(8, Math.round((item.count / maxCount) * 100))}%`
    }));
});
const allureTestCaseRows = computed(() => {
  const detail = selectedReportDetail.value;
  if (!detail?.suites?.length) return [];
  const rows = [];
  detail.suites.forEach((suite) => {
    (suite.groups || []).forEach((group) => {
      (group.cases || []).forEach((testCase, index) => {
        rows.push(normalizeAllureTestCase(detail, suite, group, testCase, index));
      });
    });
  });
  return rows;
});

const filteredAllureTestCaseRows = computed(() => {
  const keyword = allureSuiteSearch.value.trim().toLowerCase();
  if (!keyword) {
    return allureTestCaseRows.value;
  }
  return allureTestCaseRows.value.filter((row) => [
    row.name,
    row.fullName,
    row.suite,
    row.groupName,
    row.taskId,
    row.reportId,
    row.envName,
    row.reason,
    row.statusText
  ].some((value) => String(value || '').toLowerCase().includes(keyword)));
});

const allureSuiteTree = computed(() => {
  const rows = filteredAllureTestCaseRows.value;
  const suites = new Map();
  rows.forEach((row) => {
    const suiteName = row.suite || 'AI TestPilot suite';
    const suite = suites.get(suiteName) || {
      id: `suite-${suiteName}`,
      name: suiteName,
      subtitle: selectedReportDetail.value?.scenarioContent || `${rows.length} 个测试用例`,
      counts: emptyAllureStatusCounts(),
      groups: new Map()
    };
    const groupName = row.groupName || '脚本节点';
    const group = suite.groups.get(groupName) || {
      id: row.groupId || `folder-${groupName}`,
      name: groupName,
      type: 'folder',
      subtitle: row.groupSubtitle || '执行脚本节点',
      counts: emptyAllureStatusCounts(),
      cases: []
    };
    group.cases.push(row);
    group.counts = countAllureStatuses(group.cases);
    suite.groups.set(groupName, group);
    suite.counts = countAllureStatuses(rows.filter((item) => item.suite === suiteName));
    suites.set(suiteName, suite);
  });

  return Array.from(suites.values()).map((suite) => ({
    ...suite,
    groups: Array.from(suite.groups.values())
  }));
});

const selectedAllureSuiteCase = computed(() => {
  return allureTestCaseRows.value.find((row) => row.id === selectedAllureSuiteCaseId.value)
    || allureTestCaseRows.value[0]
    || null;
});

const selectedAllureSuiteCaseParameters = computed(() => {
  const row = selectedAllureSuiteCase.value;
  if (!row) return [];
  if (Array.isArray(row.parameters) && row.parameters.length) {
    return row.parameters;
  }
  return [
    { name: 'scenario', value: row.name },
    { name: 'environment', value: row.envName },
    { name: 'executionTask', value: row.taskId || '-' },
    { name: 'reportId', value: row.reportId || '未生成' }
  ];
});

const selectedAllureSuiteCaseHistory = computed(() => {
  const row = selectedAllureSuiteCase.value;
  if (!row) return [];
  return [
    { label: '最近结果', value: row.statusText || '-' },
    { label: '耗时', value: row.duration || '-' },
    { label: '执行摘要', value: row.reason || '-' },
    { label: '报告 ID', value: row.reportId || '-' }
  ];
});

watch(allureTestCaseRows, (rows) => {
  if (!rows.some((row) => row.id === selectedAllureSuiteCaseId.value)) {
    selectedAllureSuiteCaseId.value = rows[0]?.id || '';
  }
}, { immediate: true });

function selectAllureSuiteCase(row) {
  selectedAllureSuiteCaseId.value = row?.id || '';
  allureSuiteDetailTab.value = 'overview';
}

function normalizeAllureTestCase(detail, suite, group, testCase, index) {
  const tone = normalizeAllureTone(testCase?.tone || testCase?.statusTone, testCase?.status);
  return {
    id: testCase?.id || `${group?.id || 'case'}-${index}`,
    name: testCase?.name || `Testcase ${index + 1}`,
    fullName: testCase?.fullName || `${suite?.name || detail?.scenarioName || 'suite'}#${testCase?.name || index + 1}`,
    suite: suite?.name || detail?.scenarioName || 'AI TestPilot suite',
    groupId: group?.id || '',
    groupName: group?.name || '脚本节点',
    groupSubtitle: group?.subtitle || '',
    taskId: detail?.executionTaskId || '-',
    reportId: detail?.reportId || '',
    envName: detail?.environmentName || detail?.envId || '-',
    duration: testCase?.duration || '-',
    reason: testCase?.reason || reportStatusLabel(testCase?.status, tone),
    status: testCase?.status || '',
    statusText: testCase?.statusText || reportStatusLabel(testCase?.status, tone),
    tone,
    steps: Array.isArray(testCase?.steps) ? testCase.steps : [],
    attachments: Array.isArray(testCase?.attachments) ? testCase.attachments : [],
    parameters: Array.isArray(testCase?.parameters) ? testCase.parameters : [],
    source: detail?.executionTaskId ? { executionTaskId: detail.executionTaskId, reportId: detail.reportId } : null
  };
}

function emptyAllureStatusCounts() {
  return { passed: 0, failed: 0, broken: 0, skipped: 0 };
}

function countAllureStatuses(rows) {
  return (rows || []).reduce((counts, row) => {
    const tone = normalizeAllureTone(row?.tone, row?.status);
    counts[tone] += 1;
    return counts;
  }, emptyAllureStatusCounts());
}

function normalizeAllureTone(tone, status = '') {
  if (['passed', 'failed', 'broken', 'skipped'].includes(tone)) return tone;
  if (status === 'success' || status === 'passed') return 'passed';
  if (status === 'failed') return 'failed';
  if (status === 'broken') return 'broken';
  return 'skipped';
}

function reportStatusLabel(status, tone = '') {
  if (status === 'success' || status === 'passed' || tone === 'passed') return 'Passed';
  if (status === 'failed' || tone === 'failed') return 'Failed';
  if (tone === 'broken') return 'Broken';
  return 'Skipped';
}

function reportListStatusLabel(row) {
  if (row?.statusLabel) return row.statusLabel;
  if (row?.status === 'success') return '通过';
  if (row?.status === 'failed') return '失败';
  if (row?.status === 'running') return '执行中';
  return '待执行';
}

function reportListStatusTone(row) {
  return normalizeAllureTone(row?.statusTone, row?.status);
}

function allureScenarioStatusText(item) {
  if (item?.statusTone === 'bad') {
    return toReportNumber(item.healthScore) < 70 ? 'Broken' : 'Failed';
  }
  if (item?.statusTone === 'ok') return 'Passed';
  if (item?.statusTone === 'run') return 'Running';
  return 'Skipped';
}

function allureScenarioTone(item) {
  if (item?.statusTone === 'bad') {
    return toReportNumber(item.healthScore) < 70 ? 'broken' : 'failed';
  }
  if (item?.statusTone === 'ok') return 'passed';
  if (item?.statusTone === 'run') return 'skipped';
  return 'skipped';
}

function allureScenarioReason(item) {
  if (item?.statusTone === 'warn') return item.status || '未执行';
  if (item?.statusTone === 'run') return item.status || '运行中';
  return item?.status || '全部通过';
}

function denyUnauthorizedAction() {
  authorizationMessage.value = '无权限执行此操作';
  return false;
}

function toReportNumber(value) {
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : 0;
  }
  const parsed = Number(String(value ?? '').replace(/[^\d.-]/g, ''));
  return Number.isFinite(parsed) ? parsed : 0;
}

function formatReportPercent(value, total) {
  if (!total) return '0%';
  return `${((toReportNumber(value) / total) * 100).toFixed(1)}%`;
}

function reportDistributionValueByColor(color) {
  const target = String(color || '').toLowerCase();
  const item = (reportCenter.value.resultDistribution || []).find((entry) => {
    return String(entry.color || '').toLowerCase() === target;
  });
  return toReportNumber(item?.value);
}

function reportMetricValueByTone(tone) {
  const item = (reportCenter.value.metrics || []).find((entry) => entry.tone === tone);
  return toReportNumber(item?.value);
}

function isAllureBrokenFailure(item) {
  return ['network_error', 'wait_timeout', 'script_error', 'system_error'].includes(item?.failureType);
}

function canRunRecordingAction(action) {
  return !RECORDING_MUTATION_ACTIONS.has(action) || canManageRecording.value;
}

function pagePermission(page) {
  return MENU_PERMISSION_MAP[page === 'recordingDetail' ? 'recording' : page];
}

function isAuthorizedPage(page) {
  const permission = pagePermission(page);
  return Boolean(permission) && !HIDDEN_NAV_KEYS.has(page) && hasPermission(permission);
}

function resetAuthenticatedSelections() {
  invalidateApiSession();
  activePage.value = '';
  loading.value = false;
  recordingLoading.value = false;
  recordingBusy.value = false;
  recordingError.value = '';
  dslLoading.value = false;
  dslBusy.value = false;
  dslError.value = '';
  dslMessage.value = '';
  scenarioLoading.value = false;
  scenarioBusy.value = false;
  scenarioError.value = '';
  scenarioMessage.value = '';
  settingsBusy.value = false;
  settingsError.value = '';
  settingsMessage.value = '';
  dataBusy.value = false;
  dataError.value = '';
  dataMessage.value = '';
  assertionBusy.value = false;
  assertionError.value = '';
  assertionMessage.value = '';
  executionBusy.value = false;
  executionError.value = '';
  executionMessage.value = '';
  healingBusy.value = false;
  healingError.value = '';
  healingMessage.value = '';
  reportBusy.value = false;
  reportError.value = '';
  reportMessage.value = '';
  detailActionMessage.value = '';
  executionLogs.value = [];
  healingAnalysis.value = null;
  useValidationAuthPrecondition.value = true;
  if (recordingVideoElement.value) {
    recordingVideoElement.value.pause();
  }
  revokeRecordingVideoUrl();
  recordingVideoPlayback.value = {
    recordingId: '',
    playing: false,
    startedAt: '',
    videoUrl: '',
    fallback: false,
    frames: []
  };
  summary.value = {
    navItems: fallbackWorkbenchSummary.navItems,
    processFlow: [],
    metrics: [],
    executionQueue: [],
    qualityRisk: { resultDistribution: [], failureTop5: [] },
    fromFallback: false
  };
  recordingCenter.value = {
    ...fallbackRecordingCenter,
    metrics: [],
    recordings: [],
    selectedRecording: null,
    fromFallback: false
  };
  dataCenter.value = {
    ...fallbackDataCenter,
    metrics: [],
    applications: [],
    executionEnvironments: [],
    authProfiles: [],
    accounts: [],
    environmentVariables: [],
    datasets: [],
    mockRules: [],
    fromFallback: false
  };
  executionCenter.value = { ...fallbackExecutionCenter, metrics: [], tasks: [], selectedTask: null, fromFallback: false };
  reportCenter.value = { ...fallbackReportCenter, metrics: [], qualityScenarios: [], failureTop5: [], fromFallback: false };
  reportTrends.value = { ...fallbackReportTrends, points: [] };
  reportFailures.value = { ...fallbackReportFailures, items: [] };
  reportList.value = { ...fallbackReportList, items: [], fromFallback: false };
  selectedReportDetail.value = null;
  selectedReportRow.value = null;
  reportViewMode.value = 'list';
  selectedRecording.value = null;
  selectedScenario.value = null;
  selectedExecutionTask.value = null;
  reportExportResult.value = null;
  expandedRecordingActionId.value = '';
  recordingDetailMode.value = 'view';
  nativeCodegenLaunch.value = null;
  showManualModal.value = false;
  showImportModal.value = false;
  showAiModal.value = false;
  showScriptAssistantModal.value = false;
  dataDrawerOpen.value = false;
  executionDrawerOpen.value = false;
  executionDetailDrawerOpen.value = false;
  revealedSecrets.value = {};
  selectedImportFile.value = null;
  selectedAiNaturalLanguageFile.value = null;
  selectedAuthStateScript.value = null;
  dataDrawerDraft.value = {};
  executionTaskDraft.value = {};
  detailDraft.value = {
    recordingName: '',
    startUrl: '',
    rawRecordingDraft: ''
  };
  scriptAssistantDraft.value = emptyScriptAssistantDraft();
  systemAiProviderForm.value.apiToken = '';
  aiProviderConfig.value.apiToken = '';
  aiForm.value.aiApiToken = '';
  aiForm.value.naturalLanguageScript = '';
  aiForm.value.naturalLanguageScriptYaml = '';
  importForm.value.rawRecordingDraft = '';
  manualForm.value = defaultManualForm();
  importForm.value = defaultImportForm();
  aiForm.value = defaultAiForm();
  datasetImportText.value = DEFAULT_DATASET_IMPORT_TEXT;
  latestAiTask.value = null;
  recordingValidation.value = {
    recordingId: '',
    running: false,
    executedAt: '',
    results: [],
    finalScreenshot: null,
    validationVideoPath: '',
    validationVideoUrl: ''
  };
  imagePreview.value = { open: false, src: '', title: '', target: '', ref: '' };
}

function enterAnonymousState(message = '') {
  currentUser.value = null;
  authenticationState.value = 'anonymous';
  authenticationMessage.value = message;
  authorizationMessage.value = '';
  loading.value = false;
  resetAuthenticatedSelections();
}

function handleUnauthorized() {
  if (authenticationState.value === 'checking' || authenticationState.value === 'anonymous') return;
  const message = authenticationState.value === 'authenticated'
    ? '登录状态已失效，请重新登录'
    : '';
  enterAnonymousState(message);
}

async function handleForbidden(response) {
  const sessionGuard = createApiSessionGuard();
  let message = '无权限执行此操作';
  try {
    const payload = await response?.clone?.().json();
    if (typeof payload?.message === 'string' && /[\u3400-\u9fff]/.test(payload.message)) {
      message = payload.message;
    }
  } catch {
    // The generic Chinese message remains when the response body is unavailable.
  }
  sessionGuard.commit(() => {
    authorizationMessage.value = message;
  });
}

async function loadDataWorkspace() {
  const requests = [loadDataCenter()];
  if (hasPermission('menu.recording.view')) {
    requests.push(loadRecordingCenter());
  }
  await Promise.all(requests);
}

async function loadRecordingDataOptions() {
  if (!hasPermission('menu.data.view')) return;
  await loadDataCenter();
}

async function loadAuthorizedBusinessData() {
  const sessionGuard = createApiSessionGuard();
  const firstAuthorizedPage = visibleNavItems.value[0]?.key || '';
  if (!isAuthorizedPage(activePage.value)) {
    activePage.value = firstAuthorizedPage;
  }

  loading.value = true;
  try {
    if (activePage.value === 'dashboard') {
      const workbenchSummary = await fetchWorkbenchSummary();
      sessionGuard.commit(() => {
        summary.value = workbenchSummary;
      });
    } else if (activePage.value === 'recording') {
      const recordingRequests = [loadRecordingCenter(), loadAiProviderConfig()];
      if (hasPermission('menu.data.view')) {
        recordingRequests.push(loadDataCenter());
      }
      await Promise.all(recordingRequests);
    } else if (activePage.value === 'data') {
      await loadDataWorkspace();
    } else if (activePage.value === 'execution') {
      await loadExecutionCenter();
    } else if (activePage.value === 'report') {
      await loadReportCenter();
    } else if (activePage.value === 'settings') {
      await loadAiProviderConfig();
    }
  } finally {
    sessionGuard.commit(() => {
      loading.value = false;
    });
  }
}

async function handleAuthenticated(user) {
  resetAuthenticatedSelections();
  currentUser.value = user;
  authenticationMessage.value = '';
  authorizationMessage.value = '';
  authenticationState.value = 'authenticated';
  activePage.value = visibleNavItems.value[0]?.key || '';
  await nextTick();
  await loadAuthorizedBusinessData();
}

async function handleLogout() {
  try {
    await logoutAuthentication();
  } finally {
    enterAnonymousState();
  }
}

async function bootstrapApplication() {
  try {
    const user = await bootstrapAuthentication();
    await handleAuthenticated(user);
  } catch (error) {
    if (error?.status === 401) {
      enterAnonymousState();
      return;
    }
    enterAnonymousState('认证服务暂不可用，请稍后重试');
  }
}

function scenarioCommandPermission(command) {
  if (!command) return '';
  if (command.closest?.('.scenario-module-add-card, .scenario-module-create-button, .scenario-node-handle')) return 'manage';
  if (command.closest?.('.scenario-v2-library-item')) return 'manage';
  const descriptor = `${command.textContent || ''} ${command.getAttribute?.('title') || ''}`.trim();
  if (SCENARIO_RUN_COMMAND.test(descriptor)) return 'run';
  if (SCENARIO_MANAGE_COMMAND.test(descriptor)) return 'manage';
  return '';
}

function guardScenarioWorkspaceCommand(event) {
  const command = event.target?.closest?.('button');
  const permission = event.type === 'submit' ? 'manage' : scenarioCommandPermission(command);
  const allowed = permission === 'run'
    ? canRunScenario.value
    : permission === 'manage'
      ? canManageScenario.value
      : true;
  if (allowed) return;
  event.preventDefault();
  event.stopImmediatePropagation?.();
  denyUnauthorizedAction();
}

function guardScenarioWorkspaceMutation(event) {
  if (canManageScenario.value) return;
  event.preventDefault();
  event.stopImmediatePropagation?.();
  denyUnauthorizedAction();
}

function guardScenarioWorkspacePointerMutation(event) {
  if (canManageScenario.value || !event.target?.closest?.('.scenario-flow-node')) return;
  event.preventDefault();
  event.stopImmediatePropagation?.();
  denyUnauthorizedAction();
}

function syncScenarioCommandPermissions() {
  const root = scenarioWorkspace.value;
  if (!root) return;
  root.querySelectorAll('button').forEach((command) => {
    const permission = scenarioCommandPermission(command);
    if ((permission === 'run' && !canRunScenario.value)
      || (permission === 'manage' && !canManageScenario.value)) {
      command.disabled = true;
      command.setAttribute('aria-disabled', 'true');
    }
  });
}

async function observeScenarioCommands() {
  scenarioCommandObserver?.disconnect();
  scenarioCommandObserver = null;
  await nextTick();
  syncScenarioCommandPermissions();
  if (scenarioWorkspace.value && typeof MutationObserver !== 'undefined') {
    scenarioCommandObserver = new MutationObserver(syncScenarioCommandPermissions);
    scenarioCommandObserver.observe(scenarioWorkspace.value, { childList: true, subtree: true });
  }
}

watch([activePage, canManageScenario, canRunScenario], observeScenarioCommands);
watch(visibleNavItems, (items) => {
  if (authenticationState.value !== 'authenticated') return;
  if (!items.some((item) => item.key === activePage.value)) {
    activePage.value = items[0]?.key || '';
  }
});

function switchPage(page) {
  if (!isAuthorizedPage(page)) {
    denyUnauthorizedAction();
    return;
  }
  authorizationMessage.value = '';
  activePage.value = page;
  if (page === 'recording' && !selectedRecording.value) {
    loadRecordingCenter();
    loadRecordingDataOptions();
  }
  if (page === 'dsl') {
    loadDslDesigner();
  }
  if (page === 'data') {
    loadDataWorkspace();
  }
  if (page === 'assertion') {
    loadAssertionCenter();
  }
  if (page === 'execution') {
    loadExecutionCenter();
  }
  if (page === 'healing') {
    loadHealingCenter();
  }
  if (page === 'report') {
    loadReportCenter();
  }
  if (page === 'settings') {
    loadAiProviderConfig();
  }
}

function openScenarioAuthManagement() {
  activeDataTab.value = 'authStates';
  switchPage('data');
}

function applyAiProviderConfig(config) {
  if (!config) {
    return;
  }
  const tokenConfigured = config.tokenConfigured ?? Boolean(config.apiToken);
  aiProviderConfig.value = {
    ...aiProviderConfig.value,
    ...config,
    tokenConfigured
  };
  systemAiProviderForm.value = {
    apiEndpoint: aiProviderConfig.value.apiEndpoint || '',
    apiToken: '',
    modelName: aiProviderConfig.value.modelName || 'gpt-4o-mini',
    timeoutSeconds: aiProviderConfig.value.timeoutSeconds || 60,
    visionEnabled: aiProviderConfig.value.visionEnabled !== false
  };
}

async function loadAiProviderConfig() {
  const sessionGuard = createApiSessionGuard();
  settingsError.value = '';
  try {
    const config = await fetchAiProviderConfig();
    return sessionGuard.commit(() => {
      applyAiProviderConfig(config);
    }) ? config : null;
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return null;
    settingsError.value = error.message || '读取 AI 配置失败，请检查后端服务。';
    return aiProviderConfig.value;
  }
}

function applyProviderConfigToAiForm() {
  aiForm.value.aiApiEndpoint = aiProviderConfig.value.apiEndpoint || aiForm.value.aiApiEndpoint;
  if (!aiForm.value.aiApiToken || aiForm.value.aiApiToken === '******') {
    aiForm.value.aiApiToken = '';
  }
}

function providerFormPayload(form) {
  return {
    apiEndpoint: form.apiEndpoint,
    apiToken: form.apiToken,
    modelName: form.modelName,
    timeoutSeconds: form.timeoutSeconds,
    visionEnabled: form.visionEnabled
  };
}

async function saveSystemAiProviderConfig() {
  const sessionGuard = createApiSessionGuard();
  if (!canManageSettings.value) return denyUnauthorizedAction();
  const payload = providerFormPayload(systemAiProviderForm.value);
  settingsBusy.value = true;
  settingsError.value = '';
  settingsMessage.value = '';
  try {
    const config = await saveAiProviderConfig(payload);
    sessionGuard.commit(() => {
      applyAiProviderConfig(config);
      settingsMessage.value = 'AI 模型配置已保存。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    settingsError.value = error.message || '保存 AI 配置失败，请检查 API 地址。';
  } finally {
    sessionGuard.commit(() => {
      settingsBusy.value = false;
    });
  }
}

function distributionStyle(items) {
  const values = items.map((item) => Number(item.value) || 0);
  const valueTotal = values.reduce((sum, value) => sum + value, 0);
  const total = valueTotal || items.reduce((sum, item) => sum + (Number(item.percentage) || 0), 0);
  if (!total) {
    return { background: '#e2e8f0' };
  }

  let cursor = 0;
  const stops = items.map((item, index) => {
    const amount = valueTotal ? values[index] : Number(item.percentage) || 0;
    const start = cursor;
    cursor += (amount / total) * 100;
    return `${item.color || '#64748b'} ${start}% ${cursor}%`;
  });
  return { background: `conic-gradient(${stops.join(', ')})` };
}

function reportQueryParams() {
  return { ...reportFilters.value };
}

function healingRecordMatchesTab(record, tabKey) {
  if (tabKey === 'history') {
    return ['applied', 'auto_repaired', 'verified'].includes(record.status)
      || Boolean(record.verifyExecutionTaskId || record.createdDslVersion);
  }
  if (tabKey === 'suggestions') {
    return (record.suggestions || []).length > 0;
  }
  return record.status === 'analyzed' || !record.appliedSuggestionId;
}

function healingStatusText(status) {
  const labels = {
    analyzed: '待修复',
    applied: '已应用',
    auto_repaired: '已自愈',
    verified: '验证通过'
  };
  return labels[status] || status || '未知';
}

function healingVerifyStatusText(status) {
  const labels = {
    not_started: '未验证',
    queued: '验证排队',
    passed: '验证通过',
    blocked: '已阻断',
    failed: '验证失败'
  };
  return labels[status] || status || '未验证';
}

function healingSuggestionStatusText(status) {
  const labels = {
    pending: '待应用',
    applied: '已应用',
    auto_repaired: '自动应用'
  };
  return labels[status] || status || '待应用';
}

function syncHealingSelection(center) {
  const records = center.records || [];
  const currentId = selectedHealingRecord.value?.id;
  selectedHealingRecord.value = records.find((record) => record.id === currentId)
    || center.selectedRecord
    || records[0]
    || null;
  selectedHealingSuggestionId.value = selectedHealingRecord.value?.appliedSuggestionId
    || selectedHealingRecord.value?.suggestions?.[0]?.id
    || '';
}

function upsertHealingRecord(record) {
  const records = healingCenter.value.records || [];
  const index = records.findIndex((item) => item.id === record.id);
  if (index >= 0) {
    records.splice(index, 1, record);
  } else {
    records.unshift(record);
  }
  healingCenter.value.records = records;
  healingCenter.value.selectedRecord = record;
  selectedHealingRecord.value = record;
  selectedHealingSuggestionId.value = record.appliedSuggestionId
    || record.suggestions?.[0]?.id
    || '';
}

async function loadHealingCenter() {
  const sessionGuard = createApiSessionGuard();
  healingBusy.value = true;
  healingError.value = '';
  try {
    const center = await fetchHealingCenter();
    sessionGuard.commit(() => {
      healingCenter.value = center;
      syncHealingSelection(center);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    healingError.value = error.message || '加载 AI 自愈中心失败。';
  } finally {
    sessionGuard.commit(() => {
      healingBusy.value = false;
    });
  }
}

async function loadReportCenter() {
  const sessionGuard = createApiSessionGuard();
  reportBusy.value = true;
  reportError.value = '';
  try {
    const params = reportQueryParams();
    const [list, overview, trends, failures] = await Promise.all([
      fetchReportList(params),
      fetchReportOverview(params),
      fetchReportTrends(params),
      fetchReportFailures(params)
    ]);
    sessionGuard.commit(() => {
      reportList.value = list;
      reportCenter.value = overview;
      reportTrends.value = trends;
      reportFailures.value = failures;
      if (!overview.tabs?.some((tab) => tab.key === activeReportTab.value)) {
        activeReportTab.value = overview.tabs?.[0]?.key || 'overview';
      }
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    reportError.value = error.message || '加载报告中心失败。';
  } finally {
    sessionGuard.commit(() => {
      reportBusy.value = false;
    });
  }
}

async function openReportDetail(row) {
  const sessionGuard = createApiSessionGuard();
  if (!row?.reportId) return;
  reportBusy.value = true;
  reportError.value = '';
  reportMessage.value = '';
  try {
    const detail = await fetchReportDetail(row.reportId);
    sessionGuard.commit(() => {
      selectedReportRow.value = row;
      selectedReportDetail.value = detail;
      reportViewMode.value = 'detail';
      selectedAllureSuiteCaseId.value = firstAllureCaseId(detail);
      allureSuiteDetailTab.value = 'overview';
      allureSuiteSearch.value = '';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    reportError.value = error.message || '加载报告详情失败。';
  } finally {
    sessionGuard.commit(() => {
      reportBusy.value = false;
    });
  }
}

function backToReportList() {
  reportViewMode.value = 'list';
  selectedReportDetail.value = null;
  selectedReportRow.value = null;
  selectedAllureSuiteCaseId.value = '';
  allureSuiteSearch.value = '';
  allureSuiteDetailTab.value = 'overview';
}

async function refreshSelectedReportDetail() {
  if (selectedReportRow.value?.reportId) {
    await openReportDetail(selectedReportRow.value);
  } else {
    await refreshReportCenter();
  }
}

function firstAllureCaseId(detail) {
  const suites = detail?.suites || [];
  for (const suite of suites) {
    for (const group of suite.groups || []) {
      const firstCase = group.cases?.[0];
      if (firstCase?.id) return firstCase.id;
    }
  }
  return '';
}

function switchReportTab(tabKey) {
  activeReportTab.value = tabKey;
  reportError.value = '';
  reportMessage.value = '';
}

async function refreshReportCenter() {
  const sessionGuard = createApiSessionGuard();
  reportMessage.value = '';
  await loadReportCenter();
  sessionGuard.commit(() => {
    if (!reportError.value) {
      reportMessage.value = '报告数据已刷新。';
    }
  });
}

async function exportSelectedReport(format) {
  const sessionGuard = createApiSessionGuard();
  if (!canExportReport.value) return denyUnauthorizedAction();
  const payload = {
    ...reportQueryParams(),
    format,
    activeTab: activeReportTab.value
  };
  reportBusy.value = true;
  reportError.value = '';
  reportMessage.value = '';
  try {
    const result = await exportReport(payload);
    const labelMap = {
      daily: '日报',
      pdf: 'PDF',
      excel: 'Excel',
      html: 'HTML',
      image: '图片'
    };
    sessionGuard.commit(() => {
      reportExportResult.value = result;
      reportMessage.value = `${labelMap[format] || format} 报告已生成，可从导出记录下载。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    reportError.value = error.message || '导出报告失败。';
  } finally {
    sessionGuard.commit(() => {
      reportBusy.value = false;
    });
  }
}

async function openFailureExecutionTask(failure) {
  const sessionGuard = createApiSessionGuard();
  if (!failure?.executionTaskId) {
    return;
  }
  const executionTaskId = failure.executionTaskId;
  if (!isAuthorizedPage('execution')) return denyUnauthorizedAction();
  switchPage('execution');
  executionMessage.value = '';
  executionError.value = '';
  await loadExecutionCenter();
  if (!sessionGuard.isCurrent()) return;
  const task = (executionCenter.value.tasks || []).find((item) => item.id === executionTaskId);
  if (task) {
    activeExecutionTab.value = task.taskType || activeExecutionTab.value;
    await selectExecutionTask(task);
    sessionGuard.commit(() => {
      executionMessage.value = `已从报告定位到失败任务：${task.name}`;
    });
  } else {
    sessionGuard.commit(() => {
      executionFilters.value.status = 'failed';
      executionMessage.value = `未找到执行任务 ${executionTaskId}，已打开执行中心。`;
    });
  }
}

async function openReportExecutionTask(row) {
  if (!row?.taskId || row.taskId === '-') {
    return;
  }
  await openFailureExecutionTask({ executionTaskId: row.taskId, reportId: row.reportId });
}

function reportAttachmentImageSrc(attachment) {
  if (!attachment || attachment.type !== 'image') return '';
  if (attachment.url) return attachment.url;
  return isRealValidationScreenshotDataUrl(attachment.content) ? attachment.content : '';
}

function canPreviewReportAttachment(attachment) {
  return Boolean(reportAttachmentImageSrc(attachment));
}

function openReportAttachmentPreview(attachment) {
  const src = reportAttachmentImageSrc(attachment);
  if (!src) return;
  imagePreview.value = {
    open: true,
    src,
    title: attachment.name || '报告截图',
    target: selectedAllureSuiteCase.value?.name || selectedReportDetail.value?.scenarioName || '',
    ref: attachment.ref || attachment.url || ''
  };
}

function switchHealingTab(tabKey) {
  activeHealingTab.value = tabKey;
  healingSearch.value = '';
  healingError.value = '';
  healingMessage.value = '';
  const firstRecord = (healingCenter.value.records || []).find((record) => healingRecordMatchesTab(record, tabKey));
  if (firstRecord) {
    selectedHealingRecord.value = firstRecord;
    selectedHealingSuggestionId.value = firstRecord.appliedSuggestionId || firstRecord.suggestions?.[0]?.id || '';
  }
}

async function selectHealingRecord(record) {
  const sessionGuard = createApiSessionGuard();
  if (!record) {
    return;
  }
  const recordId = record.id;
  const fallbackSuggestionId = record.appliedSuggestionId || record.suggestions?.[0]?.id || '';
  healingBusy.value = true;
  healingError.value = '';
  try {
    const detail = await fetchHealingRecord(recordId);
    sessionGuard.commit(() => {
      upsertHealingRecord(detail);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    sessionGuard.commit(() => {
      selectedHealingRecord.value = record;
      selectedHealingSuggestionId.value = fallbackSuggestionId;
      healingError.value = error.message || '加载自愈记录详情失败。';
    });
  } finally {
    sessionGuard.commit(() => {
      healingBusy.value = false;
    });
  }
}

async function analyzeHealingFailure() {
  const sessionGuard = createApiSessionGuard();
  const payload = {
    executionTaskId: selectedExecutionTask.value?.status === 'failed'
      ? selectedExecutionTask.value.id
      : selectedHealingRecord.value?.executionTaskId,
    failedStepId: failedExecutionStep.value?.id || selectedHealingRecord.value?.failedStepId || '',
    failureSummary: selectedExecutionTask.value?.failureReason || selectedHealingRecord.value?.failureSummary || ''
  };
  healingBusy.value = true;
  healingError.value = '';
  try {
    const record = await analyzeFailure(payload);
    sessionGuard.commit(() => {
      activeHealingTab.value = 'analysis';
      upsertHealingRecord(record);
      healingMessage.value = `已生成自愈分析 ${record.healingRecordId || record.id}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    healingError.value = error.message || '生成失败分析失败。';
  } finally {
    sessionGuard.commit(() => {
      healingBusy.value = false;
    });
  }
}

async function applySelectedHealingSuggestion() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedHealingRecord.value || !selectedHealingSuggestion.value) {
    return;
  }
  const recordId = selectedHealingRecord.value.id;
  const suggestionId = selectedHealingSuggestion.value.id;
  healingBusy.value = true;
  healingError.value = '';
  try {
    const record = await applyHealingSuggestion(recordId, {
      suggestionId,
      operator: currentUser.value?.name || ''
    });
    sessionGuard.commit(() => {
      activeHealingTab.value = 'suggestions';
      upsertHealingRecord(record);
      healingMessage.value = `已应用建议并创建 ${record.createdDslVersion || '新的 DSL 修复版本'}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    healingError.value = error.message || '应用修复建议失败。';
  } finally {
    sessionGuard.commit(() => {
      healingBusy.value = false;
    });
  }
}

async function autoRepairSelectedHealingRecord() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedHealingRecord.value) {
    return;
  }
  const recordId = selectedHealingRecord.value.id;
  const autoVerify = healingAutoRepairEnabled.value;
  healingBusy.value = true;
  healingError.value = '';
  try {
    const record = await autoRepairHealingRecord(recordId, {
      minConfidence: 85,
      autoVerify,
      operator: currentUser.value?.name || ''
    });
    sessionGuard.commit(() => {
      activeHealingTab.value = 'suggestions';
      upsertHealingRecord(record);
      healingMessage.value = record.verifyStatus === 'blocked'
        ? '未找到满足置信度阈值的自动修复建议，请人工确认。'
        : `已自动应用建议 ${record.appliedSuggestionId || ''}，${autoVerify ? '验证任务已排队。' : '等待人工发起验证。'}`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    healingError.value = error.message || '自动修复失败。';
  } finally {
    sessionGuard.commit(() => {
      healingBusy.value = false;
    });
  }
}

async function verifySelectedHealingRecord() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedHealingRecord.value) {
    return;
  }
  const recordId = selectedHealingRecord.value.id;
  const envId = selectedHealingRecord.value.envName || 'test';
  healingBusy.value = true;
  healingError.value = '';
  try {
    const record = await verifyHealingRecord(recordId, {
      envId,
      browser: 'chromium',
      operator: currentUser.value?.name || ''
    });
    sessionGuard.commit(() => {
      activeHealingTab.value = 'history';
      upsertHealingRecord(record);
      healingMessage.value = `验证通过，执行任务 ${record.verifyExecutionTaskId} 已生成。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    healingError.value = error.message || '验证修复结果失败。';
  } finally {
    sessionGuard.commit(() => {
      healingBusy.value = false;
    });
  }
}

function syncExecutionSelection(center) {
  const tasks = center.tasks || [];
  const currentId = selectedExecutionTask.value?.id;
  selectedExecutionTask.value = tasks.find((task) => task.id === currentId)
    || center.selectedTask
    || tasks[0]
    || null;
  executionLogs.value = selectedExecutionTask.value?.logs || [];
}

async function applyScenarioRowsToExecutionCenter(center) {
  try {
    const scenarioCenter = await fetchScenarioDesigner();
    const scenarioRows = buildScenarioExecutionTasks(scenarioCenter.scenarios || [], center.tasks || [], center);
    if (!scenarioRows.length) {
      return center;
    }
    return {
      ...center,
      tasks: scenarioRows,
      selectedTask: scenarioRows.find((task) => task.executionTaskId === center.selectedTask?.id)
        || scenarioRows[0]
        || null,
      scenarioOptions: scenarioRows.map((task) => ({ value: task.scenarioId, label: task.scenarioName }))
    };
  } catch (error) {
    return center;
  }
}

function executionTaskIdForScenarioRow(task) {
  if (!task) return '';
  if (task.executionTaskId) return task.executionTaskId;
  return task.sourceType === 'scenario' ? '' : task.id;
}

function mergeScenarioRowWithExecutionTask(row, detail) {
  if (!row?.sourceType || row.sourceType !== 'scenario') {
    return detail;
  }
  return {
    ...row,
    ...detail,
    sourceType: 'scenario',
    name: row.name,
    scenarioId: row.scenarioId,
    scenarioName: row.scenarioName,
    scenarioDescription: row.scenarioDescription,
    executionTaskId: detail.id || row.executionTaskId,
    totalSteps: row.totalSteps || detail.totalSteps,
    currentStepName: row.currentStepName || detail.currentStepName,
    screenshot: row.screenshot || detail.screenshot || '',
    videoPath: row.videoPath || detail.videoPath || detail.video || '',
    reportId: row.reportId || detail.reportId || '',
    steps: row.steps?.length ? row.steps : (detail.steps || []),
    logs: row.logs?.length ? row.logs : (detail.logs || []),
    canExecuteScenario: true,
    canPauseScenario: detail.status === 'running'
  };
}

function markScenarioTaskAsRunning(task, executionTaskId = '') {
  const nextTaskId = executionTaskId || task?.executionTaskId || '';
  return {
    ...task,
    executionTaskId: nextTaskId,
    status: 'running',
    statusLabel: '运行中',
    statusTone: 'run',
    progress: Math.max(Number(task?.progress) || 0, 1),
    currentStepName: task?.currentStepName || '场景已进入 Worker 队列',
    canPauseScenario: Boolean(executionTaskId)
  };
}

function shouldKeepScenarioTaskRunning(task) {
  return !['success', 'failed', 'canceled'].includes(task?.status);
}

async function loadExecutionCenter() {
  const sessionGuard = createApiSessionGuard();
  executionBusy.value = true;
  executionError.value = '';
  try {
    const center = await applyScenarioRowsToExecutionCenter(await fetchExecutionCenter());
    sessionGuard.commit(() => {
      executionCenter.value = center;
      syncExecutionSelection(center);
      healingAnalysis.value = null;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '加载执行中心失败。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

function switchExecutionTab(tabKey) {
  activeExecutionTab.value = tabKey;
  executionSearch.value = '';
  executionFilters.value.status = 'all';
  executionMessage.value = '';
  executionError.value = '';
  const firstTask = (executionCenter.value.tasks || []).find((task) => task.taskType === tabKey);
  if (firstTask) {
    selectedExecutionTask.value = firstTask;
    executionLogs.value = firstTask.logs || [];
  }
}

function defaultExecutionTaskDraft() {
  return {
    name: `执行任务_${Date.now().toString().slice(-4)}`,
    taskType: activeExecutionTab.value === 'scheduled' ? 'scheduled' : 'immediate',
    appId: executionCenter.value.appOptions?.[0]?.value || 'app_shop',
    scenarioId: executionCenter.value.scenarioOptions?.[0]?.value || 'scn_login_smoke',
    envId: executionCenter.value.environmentOptions?.[0]?.value || 'env_test',
    datasetId: 'dataset_login',
    executor: executionCurrentExecutor.value || executionCenter.value.executorOptions?.[0]?.value || 'admin',
    browser: 'chromium',
    retryCount: 1,
    notifyOnFailure: true,
    scheduleCron: activeExecutionTab.value === 'scheduled' ? '0 0 9 * * ?' : ''
  };
}

function openExecutionCreateDrawer() {
  if (!canRunExecution.value) return denyUnauthorizedAction();
  executionTaskDraft.value = defaultExecutionTaskDraft();
  executionDrawerOpen.value = true;
  executionError.value = '';
  executionMessage.value = '';
}

function closeExecutionDrawer() {
  if (!executionBusy.value) {
    executionDrawerOpen.value = false;
  }
}

function closeExecutionDetailDrawer() {
  executionDetailDrawerOpen.value = false;
}

function upsertExecutionTask(task) {
  const tasks = executionCenter.value.tasks || [];
  const index = task.sourceType === 'scenario'
    ? tasks.findIndex((item) => item.sourceType === 'scenario' && item.scenarioId === task.scenarioId)
    : tasks.findIndex((item) => item.id === task.id);
  if (index >= 0) {
    tasks.splice(index, 1, task);
  } else {
    tasks.unshift(task);
  }
  executionCenter.value.tasks = tasks;
  selectedExecutionTask.value = task;
  executionLogs.value = task.logs || executionLogs.value;
}

async function createExecutionTaskFromDrawer() {
  if (!canRunExecution.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  const taskDraft = {
    ...executionTaskDraft.value,
    executor: executionCurrentExecutor.value || executionTaskDraft.value.executor || 'admin'
  };
  executionBusy.value = true;
  executionError.value = '';
  try {
    const task = await createExecutionTask({
      ...taskDraft,
      retryCount: Number(taskDraft.retryCount) || 0,
      notifyOnFailure: Boolean(taskDraft.notifyOnFailure)
    });
    sessionGuard.commit(() => {
      upsertExecutionTask(task);
      activeExecutionTab.value = task.taskType || 'immediate';
      executionDrawerOpen.value = false;
      executionMessage.value = `${task.name} 已创建，等待执行引擎接收。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '创建执行任务失败。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

async function selectExecutionTask(task) {
  if (!task) {
    return;
  }
  selectedExecutionTask.value = task;
  executionLogs.value = task.logs || [];
  healingAnalysis.value = null;
  executionDetailDrawerOpen.value = true;
  const executionTaskId = executionTaskIdForScenarioRow(task);
  if (!executionTaskId) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  executionBusy.value = true;
  executionError.value = '';
  try {
    const detail = mergeScenarioRowWithExecutionTask(task, await fetchExecutionTask(executionTaskId));
    sessionGuard.commit(() => {
      selectedExecutionTask.value = detail;
      executionLogs.value = detail.logs || [];
      upsertExecutionTask(detail);
      healingAnalysis.value = null;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    sessionGuard.commit(() => {
      selectedExecutionTask.value = task;
      executionLogs.value = task.logs || [];
      executionError.value = error.message || '加载执行任务详情失败。';
    });
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

async function runExecutionScenario(task) {
  if (!canRunExecution.value) return denyUnauthorizedAction();
  if (!task?.scenarioId) return;
  const sessionGuard = createApiSessionGuard();
  const taskWithExecutor = {
    ...task,
    executor: executionExecutorName(task)
  };
  const pendingTask = markScenarioTaskAsRunning(taskWithExecutor);
  upsertExecutionTask(pendingTask);
  executionBusy.value = true;
  executionError.value = '';
  executionMessage.value = '';
  try {
    const scenario = await runScenario(task.scenarioId, {
      envId: task.envId || 'env_test',
      datasetId: task.datasetId || 'loginData',
      executor: executionExecutorName(task)
    });
    const executionTaskId = scenario.executionTaskId;
    let updatedTask = markScenarioTaskAsRunning({
      ...taskWithExecutor,
      executionTaskId
    }, executionTaskId);
    if (executionTaskId) {
      const detail = await fetchExecutionTask(executionTaskId);
      const scenarioRows = buildScenarioExecutionTasks([scenario], [detail], {
        environmentOptions: executionCenter.value.environmentOptions
      });
      updatedTask = mergeScenarioRowWithExecutionTask(scenarioRows[0] || task, detail);
      updatedTask.executor = executionExecutorName(updatedTask);
      if (shouldKeepScenarioTaskRunning(updatedTask)) {
        updatedTask = markScenarioTaskAsRunning(updatedTask, executionTaskId);
      }
    }
    sessionGuard.commit(() => {
      upsertExecutionTask(updatedTask);
      activeExecutionTab.value = 'immediate';
      healingAnalysis.value = null;
      executionMessage.value = shouldKeepScenarioTaskRunning(updatedTask)
        ? `${task.scenarioName || task.name} 已开始执行。`
        : `${task.scenarioName || task.name} 执行完成，结果：${updatedTask.statusLabel || updatedTask.status}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '执行场景失败，请先确认场景已校验通过。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

async function pauseExecutionScenario(task) {
  if (!canRunExecution.value) return denyUnauthorizedAction();
  const executionTaskId = executionTaskIdForScenarioRow(task);
  if (!executionTaskId) return;
  const sessionGuard = createApiSessionGuard();
  executionBusy.value = true;
  executionError.value = '';
  executionMessage.value = '';
  try {
    await cancelExecutionTask(executionTaskId, { reason: '人工暂停场景执行' });
    const detail = mergeScenarioRowWithExecutionTask(task, await fetchExecutionTask(executionTaskId));
    sessionGuard.commit(() => {
      upsertExecutionTask(detail);
      executionMessage.value = `${task.scenarioName || task.name} 已暂停。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '暂停场景失败。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

async function refreshExecutionLogs() {
  if (!selectedExecutionTask.value) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  const taskId = executionTaskIdForScenarioRow(selectedExecutionTask.value);
  if (!taskId) {
    executionMessage.value = '该场景尚未执行，暂无实时日志。';
    return;
  }
  executionBusy.value = true;
  executionError.value = '';
  try {
    const logs = await fetchExecutionLogs(taskId);
    sessionGuard.commit(() => {
      executionLogs.value = logs;
      if (selectedExecutionTask.value?.id === taskId) {
        selectedExecutionTask.value.logs = logs;
      }
      executionMessage.value = '实时日志已刷新。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '刷新执行日志失败。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

async function cancelSelectedExecutionTask() {
  if (!canRunExecution.value) return denyUnauthorizedAction();
  if (!selectedExecutionTask.value) {
    return;
  }
  const taskId = executionTaskIdForScenarioRow(selectedExecutionTask.value);
  if (!taskId) {
    executionMessage.value = '该场景尚未执行，无需暂停。';
    return;
  }
  const sessionGuard = createApiSessionGuard();
  executionBusy.value = true;
  executionError.value = '';
  try {
    await cancelExecutionTask(taskId, { reason: '人工取消' });
    const detail = mergeScenarioRowWithExecutionTask(selectedExecutionTask.value, await fetchExecutionTask(taskId));
    sessionGuard.commit(() => {
      upsertExecutionTask(detail);
      executionMessage.value = `${detail.name} 已取消。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '取消执行任务失败。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

async function rerunSelectedExecutionTask() {
  if (!canRunExecution.value) return denyUnauthorizedAction();
  if (!selectedExecutionTask.value) {
    return;
  }
  if (selectedExecutionTask.value.sourceType === 'scenario') {
    await runExecutionScenario(selectedExecutionTask.value);
    return;
  }
  const sessionGuard = createApiSessionGuard();
  const selectedTask = { ...selectedExecutionTask.value };
  executionBusy.value = true;
  executionError.value = '';
  try {
    const task = await rerunExecutionTask(selectedTask.id, {
      envId: selectedTask.envId,
      executor: executionExecutorName(selectedTask)
    });
    sessionGuard.commit(() => {
      upsertExecutionTask(task);
      activeExecutionTab.value = task.taskType || 'immediate';
      healingAnalysis.value = null;
      executionMessage.value = `${task.name} 已进入重跑队列。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '重跑执行任务失败。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

async function analyzeSelectedExecutionFailure() {
  if (!canRunExecution.value) return denyUnauthorizedAction();
  if (!selectedExecutionTask.value) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  const executionTaskId = executionTaskIdForScenarioRow(selectedExecutionTask.value);
  if (!executionTaskId) {
    executionMessage.value = '该场景尚未执行，暂无失败分析入口。';
    return;
  }
  const failedStepId = failedExecutionStep.value?.id || '';
  executionBusy.value = true;
  executionError.value = '';
  try {
    const analysis = await analyzeExecutionFailure({
      executionTaskId,
      failedStepId
    });
    sessionGuard.commit(() => {
      healingAnalysis.value = analysis;
      executionMessage.value = `已生成失败分析 ${analysis.healingRecordId}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    executionError.value = error.message || '分析失败原因失败。';
  } finally {
    sessionGuard.commit(() => {
      executionBusy.value = false;
    });
  }
}

function filterDataItems(items, keys) {
  const keyword = dataSearch.value.trim().toLowerCase();
  return items.filter((item) => {
    const statusMatched = dataStatusFilter.value === 'all' || item.status === dataStatusFilter.value;
    if (!statusMatched) {
      return false;
    }
    if (!keyword) {
      return true;
    }
    return keys.some((key) => String(item[key] || '').toLowerCase().includes(keyword));
  });
}

function syncDataSelections(center) {
  const applicationOptions = (center.applications || []).filter((item) => item.status !== 'disabled');
  const environmentOptions = (center.executionEnvironments || []).filter((item) => item.status !== 'disabled');
  const firstApplication = applicationOptions[0]?.value || 'app_001';
  const firstEnvironment = environmentOptions[0]?.value || 'env_test';
  [manualForm.value, importForm.value, aiForm.value].forEach((form) => {
    if (!applicationOptions.some((item) => item.value === form.appId)) {
      form.appId = firstApplication;
    }
    if (!environmentOptions.some((item) => item.value === form.envId)) {
      form.envId = firstEnvironment;
    }
  });

  const datasets = center.datasets || [];
  if (!datasets.find((dataset) => dataset.id === selectedDatasetId.value)) {
    selectedDatasetId.value = datasets[0]?.id || '';
  }
  if (!datasets.find((dataset) => dataset.id === aiDataForm.value.targetDatasetId)) {
    aiDataForm.value.targetDatasetId = selectedDatasetId.value;
  }
  const preset = center.aiGenerationPresets?.[0];
  if (preset && !dataMessage.value) {
    aiDataForm.value = {
      targetDatasetId: aiDataForm.value.targetDatasetId || preset.targetDatasetId,
      businessObject: aiDataForm.value.businessObject || preset.businessObject,
      generateCount: aiDataForm.value.generateCount || preset.generateCount,
      dataType: aiDataForm.value.dataType || preset.dataType,
      fieldDescription: aiDataForm.value.fieldDescription || preset.fieldDescription
    };
  }
}

async function loadDataCenter() {
  const sessionGuard = createApiSessionGuard();
  dataBusy.value = true;
  dataError.value = '';
  try {
    const [center, authProfiles] = await Promise.all([
      fetchDataCenter(),
      fetchAuthStates().catch((error) => {
        if (sessionGuard.shouldIgnore(error)) throw error;
        return [];
      })
    ]);
    sessionGuard.commit(() => {
      const combined = { ...center, authProfiles };
      dataCenter.value = combined;
      syncDataSelections(combined);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '加载数据中心失败。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

function switchDataTab(tabKey) {
  activeDataTab.value = tabKey;
  dataSearch.value = '';
  dataStatusFilter.value = 'all';
  resetDataPage();
  dataMessage.value = '';
  dataError.value = '';
}

function resetDataPage() {
  dataPage.value = 1;
}

function setDataPage(page) {
  dataPage.value = paginateItems(
    activeDataListItems.value,
    page,
    dataPageSize.value
  ).currentPage;
}

watch([dataSearch, dataStatusFilter], resetDataPage);
watch(activeDataListItems, () => {
  dataPage.value = dataPagination.value.currentPage;
});

function defaultDataDrawerDraft(tab = activeDataTab.value) {
  if (tab === 'applications') {
    return {
      value: `app_${Date.now().toString().slice(-4)}`,
      label: '新被测应用',
      owner: 'QA Lead',
      description: '用于录制和执行任务选择',
      status: 'enabled'
    };
  }
  if (tab === 'environments') {
    return {
      value: `env_${Date.now().toString().slice(-4)}`,
      label: 'uat',
      baseUrl: 'https://uat.example.com',
      description: '用于录制和执行任务选择',
      status: 'enabled'
    };
  }
  if (tab === 'authStates') {
    return {
      name: '测试买家登录态',
      appId: recordingApplicationOptions.value[0]?.value || 'app_001',
      envId: recordingEnvironmentOptions.value[0]?.value || 'env_test',
      role: '普通用户',
      loginUrl: 'https://test.shop.com/login',
      validateUrl: 'https://test.shop.com/home',
      captureMode: 'browser',
      successSelector: '',
      timeoutSeconds: 60,
      scriptFileName: ''
    };
  }
  if (tab === 'variables') {
    return {
      envId: 'env_test',
      key: 'featureFlag.checkout',
      value: 'true',
      type: 'string',
      secret: false,
      status: 'enabled'
    };
  }
  if (tab === 'datasets') {
    return {
      name: `dataset_${Date.now().toString().slice(-4)}`,
      type: '用户数据',
      owner: 'QA Lead',
      status: 'draft'
    };
  }
  if (tab === 'mock') {
    return {
      method: 'GET',
      path: '/api/mock/example',
      matchRule: 'always',
      responseCode: 200,
      responseBody: '{"success":true}',
      delayMs: 80,
      status: 'enabled'
    };
  }
  return {
    username: `tester_${Date.now().toString().slice(-4)}`,
    password: 'Strong123!',
    role: '普通用户',
    tags: 'buyer,smoke',
    status: 'enabled'
  };
}

function openDataCreateDrawer() {
  if (!canManageData.value) return denyUnauthorizedAction();
  dataDrawerMode.value = 'create';
  dataDrawerDraft.value = defaultDataDrawerDraft(activeDataTab.value);
  selectedAuthStateScript.value = null;
  if (authStateScriptInput.value) {
    authStateScriptInput.value.value = '';
  }
  dataDrawerOpen.value = true;
  dataError.value = '';
  dataMessage.value = '';
}

function openDataEditDrawer(tab, item) {
  if (!canManageData.value) return denyUnauthorizedAction();
  activeDataTab.value = tab;
  dataDrawerMode.value = 'edit';
  dataDrawerDraft.value = { ...item };
  dataDrawerOpen.value = true;
  dataError.value = '';
  dataMessage.value = '';
}

function openDataDeleteDialog(tab, item) {
  if (!canManageData.value) return denyUnauthorizedAction();
  dataDeleteDialog.value = { open: true, tab, item };
  dataError.value = '';
  dataMessage.value = '';
}

function closeDataDeleteDialog() {
  if (!dataBusy.value) {
    dataDeleteDialog.value = { open: false, tab: '', item: null };
  }
}

function closeDataDrawer() {
  if (!dataBusy.value) {
    dataDrawerOpen.value = false;
    selectedAuthStateScript.value = null;
  }
}

function triggerAuthStateScriptPicker() {
  if (!canManageData.value) return denyUnauthorizedAction();
  authStateScriptInput.value?.click();
}

function selectAuthStateScript(event) {
  const file = event?.target?.files?.[0];
  if (!file) {
    selectedAuthStateScript.value = null;
    return;
  }
  if (!file.name.toLowerCase().endsWith('.py')) {
    dataError.value = '登录脚本仅支持 .py 文件。';
    selectedAuthStateScript.value = null;
    event.target.value = '';
    return;
  }
  if (file.size > 1024 * 1024) {
    dataError.value = '登录脚本不能超过 1 MB。';
    selectedAuthStateScript.value = null;
    event.target.value = '';
    return;
  }
  dataError.value = '';
  selectedAuthStateScript.value = file;
  dataDrawerDraft.value.scriptFileName = file.name;
}

function upsertDataItem(collectionName, item) {
  const collection = dataCenter.value[collectionName] || [];
  const index = collection.findIndex((candidate) => candidate.id === item.id);
  if (index >= 0) {
    collection.splice(index, 1, item);
  } else {
    collection.unshift(item);
  }
  dataCenter.value[collectionName] = collection;
}

function removeDataItem(collectionName, itemId) {
  dataCenter.value[collectionName] = (dataCenter.value[collectionName] || []).filter((item) => item.id !== itemId);
}

async function submitDataDrawer(runAfterSave = false) {
  if (!canManageData.value) return denyUnauthorizedAction();
  if (activeDataTab.value === 'authStates'
      && dataDrawerDraft.value.captureMode === 'script'
      && !selectedAuthStateScript.value) {
    dataError.value = '请选择完整的 Playwright Python 登录脚本。';
    return;
  }
  const sessionGuard = createApiSessionGuard();
  dataBusy.value = true;
  dataError.value = '';
  try {
    let created;
    if (activeDataTab.value === 'applications') {
      created = dataDrawerMode.value === 'edit'
        ? await updateTestApplication(dataDrawerDraft.value.id, dataDrawerDraft.value)
        : await createTestApplication(dataDrawerDraft.value);
      if (!sessionGuard.isCurrent()) return;
      upsertDataItem('applications', created);
      dataMessage.value = `被测应用 ${created.label} 已保存。`;
    } else if (activeDataTab.value === 'environments') {
      created = dataDrawerMode.value === 'edit'
        ? await updateExecutionEnvironment(dataDrawerDraft.value.id, dataDrawerDraft.value)
        : await createExecutionEnvironment(dataDrawerDraft.value);
      if (!sessionGuard.isCurrent()) return;
      upsertDataItem('executionEnvironments', created);
      dataMessage.value = `执行环境 ${created.label} 已保存。`;
    } else if (activeDataTab.value === 'authStates') {
      const payload = {
        ...dataDrawerDraft.value,
        timeoutSeconds: Number(dataDrawerDraft.value.timeoutSeconds) || 60
      };
      created = await createAuthState(payload);
      if (!sessionGuard.isCurrent()) return;
      if (payload.captureMode === 'script') {
        created = await uploadAuthStateScript(created.id, selectedAuthStateScript.value);
        if (!sessionGuard.isCurrent()) return;
      }
      if (runAfterSave) {
        created = await captureAuthState(created.id);
        if (!sessionGuard.isCurrent()) return;
      }
      upsertDataItem('authProfiles', created);
      dataMessage.value = runAfterSave
        ? created.captureMessage || `登录态 ${created.name} 已开始获取。`
        : payload.captureMode === 'script'
          ? `登录态 ${created.name} 和脚本已保存。`
          : `登录态 ${created.name} 已创建，请点击“获取登录态”。`;
    } else if (activeDataTab.value === 'variables') {
      const { envId, ...payload } = dataDrawerDraft.value;
      created = await createEnvironmentVariable(envId || 'env_test', payload);
      if (!sessionGuard.isCurrent()) return;
      upsertDataItem('environmentVariables', created);
      dataMessage.value = `环境变量 ${created.key} 已保存。`;
    } else if (activeDataTab.value === 'datasets' || activeDataTab.value === 'ai') {
      created = await createDataset(dataDrawerDraft.value);
      if (!sessionGuard.isCurrent()) return;
      upsertDataItem('datasets', created);
      selectedDatasetId.value = created.id;
      aiDataForm.value.targetDatasetId = created.id;
      dataMessage.value = `数据集 ${created.name} 已创建。`;
    } else if (activeDataTab.value === 'mock') {
      created = await createMockRule({
        ...dataDrawerDraft.value,
        responseCode: Number(dataDrawerDraft.value.responseCode) || 200,
        delayMs: Number(dataDrawerDraft.value.delayMs) || 0
      });
      if (!sessionGuard.isCurrent()) return;
      upsertDataItem('mockRules', created);
      dataMessage.value = `Mock 规则 ${created.path} 已保存。`;
    } else {
      created = await createTestAccount(dataDrawerDraft.value);
      if (!sessionGuard.isCurrent()) return;
      upsertDataItem('accounts', created);
      dataMessage.value = `账号 ${created.username} 已加入账号池。`;
    }
    dataDrawerOpen.value = false;
    await loadDataCenter();
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '保存数据失败，请检查表单。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

async function saveAndRunAuthState() {
  if (!canManageData.value) return denyUnauthorizedAction();
  await submitDataDrawer(true);
}

async function deleteDataItem(tab, item) {
  if (!canManageData.value) return denyUnauthorizedAction();
  if (!item) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  dataBusy.value = true;
  dataError.value = '';
  dataMessage.value = '';
  try {
    if (tab === 'applications') {
      await deleteTestApplication(item.id);
      if (!sessionGuard.isCurrent()) return;
      removeDataItem('applications', item.id);
    } else if (tab === 'environments') {
      await deleteExecutionEnvironment(item.id);
      if (!sessionGuard.isCurrent()) return;
      removeDataItem('executionEnvironments', item.id);
    } else if (tab === 'authStates') {
      await deleteAuthState(item.id);
      if (!sessionGuard.isCurrent()) return;
      removeDataItem('authProfiles', item.id);
    }
    dataMessage.value = `${item.label || item.value || item.id} 已删除。`;
    dataDeleteDialog.value = { open: false, tab: '', item: null };
    await loadDataCenter();
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '删除失败，请稍后重试。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

async function captureDataAuthState(profile) {
  if (!canManageData.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  dataBusy.value = true;
  dataError.value = '';
  try {
    const updated = await captureAuthState(profile.id);
    sessionGuard.commit(() => {
      upsertDataItem('authProfiles', updated);
      dataMessage.value = updated.captureMessage || '登录窗口已启动，请登录后关闭窗口。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '启动登录态获取窗口失败。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

async function validateDataAuthState(profile) {
  if (!canManageData.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  dataBusy.value = true;
  dataError.value = '';
  try {
    const updated = await validateAuthState(profile.id);
    sessionGuard.commit(() => {
      upsertDataItem('authProfiles', updated);
      dataMessage.value = updated.captureMessage || '登录态验证完成。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '登录态验证失败。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

function openScriptVariableRecording(recordingId) {
  const recording = recordingCenter.value.recordings?.find((item) => item.id === recordingId);
  if (!recording) {
    dataError.value = '未找到关联的录制任务，请刷新录制中心后重试。';
    return;
  }
  openRecordingDetailPage(recording, 'view');
}

async function executeScriptVariableRecording({ recordingId, runtimeValues = {} }) {
  if (!canManageData.value) return denyUnauthorizedAction();
  const recording = recordingCenter.value.recordings?.find((item) => item.id === recordingId);
  if (!recording) {
    dataError.value = '未找到关联的录制任务，请刷新录制中心后重试。';
    return;
  }
  openRecordingDetailPage(recording, 'view');
  await executeRecordingValidation(recording, runtimeValues);
}

async function toggleDataAuthState(profile) {
  if (!canManageData.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  dataBusy.value = true;
  dataError.value = '';
  try {
    const status = profile.status === 'disabled' ? 'enabled' : 'disabled';
    const updated = await updateAuthStateStatus(profile.id, status);
    sessionGuard.commit(() => {
      upsertDataItem('authProfiles', updated);
      dataMessage.value = `${profile.name} 已${status === 'disabled' ? '停用' : '启用'}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '更新登录态状态失败。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

async function confirmDeleteDataItem() {
  if (!canManageData.value) return denyUnauthorizedAction();
  const { tab, item } = dataDeleteDialog.value;
  await deleteDataItem(tab, item);
}

function sensitiveRevealKey(type, item) {
  return `${type}:${item.id}`;
}

function revealedSensitiveValue(type, item, fallback = '******') {
  return revealedSecrets.value[sensitiveRevealKey(type, item)]?.secretValue || fallback;
}

async function revealSensitiveValue(type, item) {
  if (!canManageData.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  dataBusy.value = true;
  dataError.value = '';
  try {
    const reason = '测试工程师短时查看敏感值';
    const result = type === 'variable'
      ? await revealEnvironmentVariable(item.environmentId || 'env_test', item.id, { reason })
      : await revealTestAccountSecret(item.id, { reason });
    if (!sessionGuard.commit(() => {
      revealedSecrets.value = {
        ...revealedSecrets.value,
        [sensitiveRevealKey(type, item)]: result
      };
      dataMessage.value = `敏感值已短时显示，审计号 ${result.auditLogId}。`;
    })) return;
    await loadDataCenter();
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '查看敏感值失败，请确认权限。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

function parseDatasetRows(value) {
  const text = String(value || '').trim();
  if (!text) {
    return [];
  }
  if (text.startsWith('[')) {
    try {
      const parsed = JSON.parse(text);
      return Array.isArray(parsed) ? parsed : [];
    } catch (error) {
      return [];
    }
  }
  const lines = text.split(/\r?\n/).map((line) => line.trim()).filter(Boolean);
  if (!lines.length) {
    return [];
  }
  const headers = lines[0].split(',').map((header) => header.trim()).filter(Boolean);
  return lines.slice(1).map((line) => {
    const values = line.split(',').map((part) => part.trim());
    return headers.reduce((record, header, index) => ({
      ...record,
      [header]: values[index] || ''
    }), {});
  });
}

function applyDatasetUpdate(dataset) {
  upsertDataItem('datasets', dataset);
  selectedDatasetId.value = dataset.id;
  aiDataForm.value.targetDatasetId = dataset.id;
}

async function importDatasetPreview() {
  if (!canManageData.value) return denyUnauthorizedAction();
  if (!selectedDataset.value) {
    dataError.value = '请先选择一个数据集。';
    return;
  }
  const records = parsedDatasetImportRows.value;
  if (!records.length) {
    dataError.value = '导入内容为空或格式不正确。';
    return;
  }
  const sessionGuard = createApiSessionGuard();
  const datasetId = selectedDataset.value.id;
  dataBusy.value = true;
  dataError.value = '';
  try {
    const dataset = await importDatasetRecords(datasetId, {
      sourceType: 'csv',
      records
    });
    sessionGuard.commit(() => {
      applyDatasetUpdate(dataset);
      dataMessage.value = `已导入 ${records.length} 行数据到 ${dataset.name}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || '导入数据集失败。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

async function generateAiDataRows() {
  if (!canManageData.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  const datasetId = aiDataForm.value.targetDatasetId || selectedDataset.value?.id;
  if (!datasetId) {
    dataError.value = '请先选择写入的数据集。';
    return;
  }
  dataBusy.value = true;
  dataError.value = '';
  try {
    const dataset = await generateAiDatasetRecords(datasetId, {
      ...aiDataForm.value,
      generateCount: Number(aiDataForm.value.generateCount) || 10
    });
    sessionGuard.commit(() => {
      applyDatasetUpdate(dataset);
      switchDataTab('datasets');
      dataMessage.value = `AI 已生成 ${dataset.generatedCount || aiDataForm.value.generateCount} 行并写入 ${dataset.name}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dataError.value = error.message || 'AI 数据生成失败。';
  } finally {
    sessionGuard.commit(() => {
      dataBusy.value = false;
    });
  }
}

function exportDataCenterSnapshot() {
  const tabLabel = activeDataTabConfig.value?.label || '数据';
  dataMessage.value = `${tabLabel} 已生成导出快照，可交给后续下载接口接管。`;
}

function dataStatusText(status) {
  const labels = {
    enabled: '启用',
    disabled: '停用',
    draft: '草稿',
    reviewing: '待审核',
    rotation_due: '待轮换',
    scenario: '异常场景',
    capturing: '获取中',
    valid: '有效',
    invalid: '已失效'
  };
  return labels[status] || status || '-';
}

function environmentLabel(envId) {
  const environment = (dataCenter.value.executionEnvironments || []).find((item) => item.value === envId);
  if (environment) {
    return environment.label;
  }
  const labels = {
    env_test: 'test',
    env_staging: 'staging',
    env_prod: 'prod',
    all: 'all'
  };
  return labels[envId] || envId || '-';
}

async function loadAssertionCenter() {
  const sessionGuard = createApiSessionGuard();
  assertionBusy.value = true;
  assertionError.value = '';
  try {
    const center = await fetchAssertionCenter();
    sessionGuard.commit(() => {
      assertionCenter.value = center;
      selectedAssertionRule.value = center.selectedRule || center.rules?.[0] || null;
      assertionValidation.value = null;
      assertionReferences.value = null;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    assertionError.value = error.message || '加载断言中心失败。';
  } finally {
    sessionGuard.commit(() => {
      assertionBusy.value = false;
    });
  }
}

function switchAssertionTab(tabKey) {
  activeAssertionTab.value = tabKey;
  assertionSearch.value = '';
  assertionTypeFilter.value = 'all';
  assertionMessage.value = '';
  assertionError.value = '';
}

function defaultAssertionDraft(seed = null) {
  return {
    id: seed?.id || '',
    name: seed?.name || '页面标题断言',
    type: seed?.type || 'page_title',
    description: seed?.description || '验证页面标题是否正确',
    expression: seed?.expression || 'page.title == "首页"',
    expected: seed?.expected || '首页',
    selector: seed?.selector || '#loginBtn',
    responsePath: seed?.responsePath || 'success',
    failureMessage: seed?.failureMessage || '页面标题不匹配',
    severity: seed?.severity || 'medium',
    shared: Boolean(seed?.shared),
    status: seed?.status || 'enabled'
  };
}

function openAssertionCreateDrawer() {
  assertionDrawerMode.value = 'create';
  assertionDraft.value = defaultAssertionDraft();
  assertionValidation.value = null;
  assertionReferences.value = null;
  assertionDrawerOpen.value = true;
  assertionError.value = '';
  assertionMessage.value = '';
}

function editAssertionRule(rule = selectedAssertionRule.value) {
  if (!rule) return;
  selectedAssertionRule.value = rule;
  assertionDrawerMode.value = 'edit';
  assertionDraft.value = defaultAssertionDraft(rule);
  assertionValidation.value = null;
  assertionReferences.value = null;
  assertionDrawerOpen.value = true;
}

function copyAssertionRule(rule = selectedAssertionRule.value) {
  if (!rule) return;
  selectedAssertionRule.value = rule;
  assertionDrawerMode.value = 'copy';
  assertionDraft.value = {
    ...defaultAssertionDraft(rule),
    id: '',
    name: `${rule.name} 副本`,
    shared: false
  };
  assertionValidation.value = null;
  assertionReferences.value = null;
  assertionDrawerOpen.value = true;
}

function closeAssertionDrawer() {
  if (!assertionBusy.value) {
    assertionDrawerOpen.value = false;
  }
}

function upsertAssertionRule(rule) {
  const rules = assertionCenter.value.rules || [];
  const index = rules.findIndex((item) => item.id === rule.id);
  if (index >= 0) {
    rules.splice(index, 1, rule);
  } else {
    rules.unshift(rule);
  }
  assertionCenter.value.rules = rules;
  selectedAssertionRule.value = rule;
}

async function saveAssertionRule() {
  const sessionGuard = createApiSessionGuard();
  const payload = {
    ...assertionDraft.value,
    shared: Boolean(assertionDraft.value.shared)
  };
  const editingRuleId = assertionDrawerMode.value === 'edit' ? assertionDraft.value.id : '';
  assertionBusy.value = true;
  assertionError.value = '';
  try {
    const rule = editingRuleId
      ? await updateAssertionRule(editingRuleId, payload)
      : await createAssertionRule(payload);
    sessionGuard.commit(() => {
      upsertAssertionRule(rule);
      assertionDrawerOpen.value = false;
      assertionValidation.value = null;
      assertionMessage.value = `${rule.name} 已保存。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    assertionError.value = error.message || '保存断言失败，请检查表单。';
  } finally {
    sessionGuard.commit(() => {
      assertionBusy.value = false;
    });
  }
}

async function validateAssertionDraft() {
  const sessionGuard = createApiSessionGuard();
  const payload = {
    type: assertionDraft.value.type,
    expression: assertionDraft.value.expression,
    expected: assertionDraft.value.expected,
    selector: assertionDraft.value.selector,
    responsePath: assertionDraft.value.responsePath
  };
  assertionBusy.value = true;
  assertionError.value = '';
  try {
    const validation = await validateAssertionExpression(payload);
    sessionGuard.commit(() => {
      assertionValidation.value = validation;
      assertionMessage.value = validation.valid ? '表达式校验通过。' : '表达式校验未通过，请查看错误。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    assertionError.value = error.message || '校验断言表达式失败。';
  } finally {
    sessionGuard.commit(() => {
      assertionBusy.value = false;
    });
  }
}

async function selectAssertionRule(rule) {
  const sessionGuard = createApiSessionGuard();
  const ruleId = rule.id;
  selectedAssertionRule.value = rule;
  assertionReferences.value = null;
  assertionError.value = '';
  try {
    const detail = await fetchAssertionRule(ruleId);
    sessionGuard.commit(() => {
      selectedAssertionRule.value = detail;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    assertionError.value = error.message || '打开断言详情失败。';
  }
}

async function inspectAssertionReferences() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedAssertionRule.value) return;
  const ruleId = selectedAssertionRule.value.id;
  assertionBusy.value = true;
  assertionError.value = '';
  try {
    const references = await fetchAssertionReferences(ruleId);
    sessionGuard.commit(() => {
      assertionReferences.value = references;
      assertionMessage.value = references.deletable
        ? '当前断言暂无引用，可以删除。'
        : references.warning;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    assertionError.value = error.message || '查询引用影响失败。';
  } finally {
    sessionGuard.commit(() => {
      assertionBusy.value = false;
    });
  }
}

async function deleteSelectedAssertion() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedAssertionRule.value) return;
  const ruleId = selectedAssertionRule.value.id;
  assertionBusy.value = true;
  assertionError.value = '';
  try {
    const result = await deleteAssertionRule(ruleId);
    sessionGuard.commit(() => {
      if (result.deleted) {
        assertionCenter.value.rules = (assertionCenter.value.rules || [])
          .filter((rule) => rule.id !== result.ruleId);
        selectedAssertionRule.value = assertionCenter.value.rules[0] || null;
        assertionReferences.value = null;
      }
      assertionMessage.value = result.message || (result.deleted ? '断言已删除。' : '断言存在引用，无法删除。');
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    assertionError.value = error.message || '删除断言失败，请先检查引用影响。';
  } finally {
    sessionGuard.commit(() => {
      assertionBusy.value = false;
    });
  }
}

function assertionTypeLabel(type) {
  return assertionCenter.value.typeOptions?.find((item) => item.value === type)?.label || type || '-';
}

function assertionSeverityLabel(severity) {
  const labels = {
    low: '低',
    medium: '中',
    high: '高',
    critical: '严重'
  };
  return labels[severity] || severity || '-';
}

function assertionValidationTone(status) {
  if (status === 'passed') return 'ok';
  if (status === 'failed') return 'bad';
  return 'warn';
}

function resetRecordingPage() {
  recordingPage.value = 1;
  expandedRecordingActionId.value = '';
}

function setRecordingPage(page) {
  recordingPage.value = paginateItems(
    filteredRecordings.value,
    page,
    recordingPageSize.value
  ).currentPage;
  expandedRecordingActionId.value = '';
}

function toggleRecordingMoreActions(recording) {
  expandedRecordingActionId.value = expandedRecordingActionId.value === recording.id ? '' : recording.id;
}

async function loadRecordingCenter() {
  const sessionGuard = createApiSessionGuard();
  recordingLoading.value = true;
  expandedRecordingActionId.value = '';
  try {
    const center = await fetchRecordingCenter();
    sessionGuard.commit(() => {
      recordingCenter.value = center;
      selectedRecording.value = center.selectedRecording || center.recordings?.[0] || null;
      setRecordingPage(recordingPage.value);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    throw error;
  } finally {
    sessionGuard.commit(() => {
      recordingLoading.value = false;
    });
  }
}

function syncDslDraft(script) {
  selectedDslScript.value = script;
  dslEditorDraft.value = {
    format: script?.format || 'json',
    content: script?.content || ''
  };
}

function applyDslUpdate(script) {
  const scripts = dslDesigner.value.scripts || [];
  const index = scripts.findIndex((item) => item.id === script.id);
  if (index >= 0) {
    scripts.splice(index, 1, script);
  } else {
    scripts.unshift(script);
  }
  syncDslDraft(script);
}

async function loadDslDesigner() {
  const sessionGuard = createApiSessionGuard();
  dslLoading.value = true;
  dslError.value = '';
  try {
    const designer = await fetchDslDesigner();
    sessionGuard.commit(() => {
      dslDesigner.value = designer;
      syncDslDraft(designer.selectedScript || designer.scripts?.[0] || null);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '加载 DSL 设计器失败。';
  } finally {
    sessionGuard.commit(() => {
      dslLoading.value = false;
    });
  }
}

async function selectDslScript(script) {
  const sessionGuard = createApiSessionGuard();
  const scriptId = script.id;
  dslBusy.value = true;
  dslError.value = '';
  try {
    const detail = await fetchDslScript(scriptId);
    sessionGuard.commit(() => {
      applyDslUpdate(detail);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '打开 DSL 脚本失败。';
  } finally {
    sessionGuard.commit(() => {
      dslBusy.value = false;
    });
  }
}

function appendDslSnippet(snippet) {
  const insertion = dslEditorDraft.value.format === 'yaml'
    ? `\n  - ${snippet}`
    : `\n    ${snippet}`;
  dslEditorDraft.value.content = `${dslEditorDraft.value.content.trimEnd()}${insertion}\n`;
  dslMessage.value = '组件片段已插入编辑器。';
}

function switchDslFormat(format) {
  dslEditorDraft.value.format = format;
  dslMessage.value = `已切换为 ${format.toUpperCase()} 草稿格式。`;
}

function currentDslPayload() {
  return {
    name: selectedDslScript.value?.name,
    format: dslEditorDraft.value.format,
    content: dslEditorDraft.value.content
  };
}

async function formatSelectedDsl() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedDslScript.value) return;
  const scriptId = selectedDslScript.value.id;
  const payload = currentDslPayload();
  dslBusy.value = true;
  dslError.value = '';
  try {
    const script = await formatDslScript(scriptId, payload);
    sessionGuard.commit(() => {
      applyDslUpdate(script);
      dslMessage.value = 'DSL 已格式化。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '格式化 DSL 失败。';
  } finally {
    sessionGuard.commit(() => {
      dslBusy.value = false;
    });
  }
}

async function validateSelectedDsl() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedDslScript.value) return;
  const scriptId = selectedDslScript.value.id;
  const payload = currentDslPayload();
  dslBusy.value = true;
  dslError.value = '';
  try {
    const script = await validateDslScript(scriptId, payload);
    sessionGuard.commit(() => {
      applyDslUpdate(script);
      dslMessage.value = script.validationStatus === 'passed' ? 'DSL 校验通过。' : 'DSL 校验未通过，请查看错误行。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '校验 DSL 失败。';
  } finally {
    sessionGuard.commit(() => {
      dslBusy.value = false;
    });
  }
}

async function debugSelectedDsl() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedDslScript.value) return;
  const scriptId = selectedDslScript.value.id;
  dslBusy.value = true;
  dslError.value = '';
  try {
    const script = await debugDslScript(scriptId, { environment: 'test' });
    sessionGuard.commit(() => {
      applyDslUpdate(script);
      dslDebugDrawerOpen.value = true;
      dslMessage.value = '调试完成，已生成日志和证据。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '调试 DSL 失败。';
  } finally {
    sessionGuard.commit(() => {
      dslBusy.value = false;
    });
  }
}

async function saveSelectedDsl() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedDslScript.value) return;
  const scriptId = selectedDslScript.value.id;
  const payload = currentDslPayload();
  dslBusy.value = true;
  dslError.value = '';
  try {
    const script = await saveDslScript(scriptId, payload);
    sessionGuard.commit(() => {
      applyDslUpdate(script);
      dslMessage.value = 'DSL 草稿已保存。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '保存 DSL 失败。';
  } finally {
    sessionGuard.commit(() => {
      dslBusy.value = false;
    });
  }
}

async function publishSelectedDsl() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedDslScript.value) return;
  const scriptId = selectedDslScript.value.id;
  dslBusy.value = true;
  dslError.value = '';
  try {
    const script = await publishDslScript(scriptId, { comment: '测试工程师发布 DSL 版本' });
    sessionGuard.commit(() => {
      applyDslUpdate(script);
      dslVersions.value = script.versions || [];
      dslMessage.value = `DSL 已发布为 ${script.currentVersion || '新版本'}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '发布 DSL 失败，请先完成校验。';
  } finally {
    sessionGuard.commit(() => {
      dslBusy.value = false;
    });
  }
}

async function openDslVersions() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedDslScript.value) return;
  const scriptId = selectedDslScript.value.id;
  dslBusy.value = true;
  dslError.value = '';
  try {
    const versions = await fetchDslVersions(scriptId);
    sessionGuard.commit(() => {
      dslVersions.value = versions;
      dslVersionsOpen.value = true;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    dslError.value = error.message || '查询 DSL 版本失败。';
  } finally {
    sessionGuard.commit(() => {
      dslBusy.value = false;
    });
  }
}

function syncScenarioSelection(scenario) {
  selectedScenario.value = scenario;
  selectedScenarioNode.value = scenario?.nodes?.find((node) => node.type === 'dsl') || scenario?.nodes?.[0] || null;
  selectedScenarioEdge.value = null;
}

function applyScenarioUpdate(scenario) {
  const scenarios = scenarioDesigner.value.scenarios || [];
  const index = scenarios.findIndex((item) => item.id === scenario.id);
  if (index >= 0) {
    scenarios.splice(index, 1, scenario);
  } else {
    scenarios.unshift(scenario);
  }
  syncScenarioSelection(scenario);
}

async function loadScenarioDesigner() {
  const sessionGuard = createApiSessionGuard();
  scenarioLoading.value = true;
  scenarioError.value = '';
  try {
    const designer = await fetchScenarioDesigner();
    sessionGuard.commit(() => {
      scenarioDesigner.value = designer;
      syncScenarioSelection(designer.selectedScenario || designer.scenarios?.[0] || null);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '加载场景编排失败。';
  } finally {
    sessionGuard.commit(() => {
      scenarioLoading.value = false;
    });
  }
}

async function selectScenario(scenario) {
  const sessionGuard = createApiSessionGuard();
  const scenarioId = scenario.id;
  scenarioBusy.value = true;
  scenarioError.value = '';
  scenarioMessage.value = '';
  try {
    const detail = await fetchScenario(scenarioId);
    sessionGuard.commit(() => {
      applyScenarioUpdate(detail);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '打开场景失败。';
  } finally {
    sessionGuard.commit(() => {
      scenarioBusy.value = false;
    });
  }
}

function selectScenarioNode(node) {
  selectedScenarioNode.value = node;
  selectedScenarioEdge.value = null;
}

function selectScenarioEdge(edge) {
  selectedScenarioEdge.value = edge;
  selectedScenarioNode.value = null;
}

function scenarioNodeTypeLabel(type) {
  return scenarioDesigner.value.nodeLibrary?.find((item) => item.type === type)?.label || type || '-';
}

function scenarioStatusText(status) {
  const labels = {
    draft: '草稿',
    published: '已发布',
    archived: '已归档'
  };
  return labels[status] || status || '未保存';
}

function scenarioValidationText(status) {
  const labels = {
    passed: '通过',
    failed: '失败',
    not_validated: '未校验'
  };
  return labels[status] || status || '未校验';
}

function scenarioNodeStyle(node) {
  return {
    left: `${node.x}px`,
    top: `${node.y}px`
  };
}

function scenarioEdgeStyle(edge) {
  const source = scenarioNodes.value.find((node) => node.id === edge.sourceNodeId);
  const target = scenarioNodes.value.find((node) => node.id === edge.targetNodeId);
  if (!source || !target) {
    return { display: 'none' };
  }
  const x1 = source.x + 82;
  const y1 = source.y + 32;
  const x2 = target.x + 82;
  const y2 = target.y + 32;
  const dx = x2 - x1;
  const dy = y2 - y1;
  return {
    left: `${x1}px`,
    top: `${y1}px`,
    width: `${Math.sqrt((dx * dx) + (dy * dy))}px`,
    transform: `rotate(${Math.atan2(dy, dx)}rad)`
  };
}

function scenarioEdgeLabelStyle(edge) {
  const source = scenarioNodes.value.find((node) => node.id === edge.sourceNodeId);
  const target = scenarioNodes.value.find((node) => node.id === edge.targetNodeId);
  if (!source || !target) {
    return { display: 'none' };
  }
  return {
    left: `${((source.x + target.x) / 2) + 70}px`,
    top: `${((source.y + target.y) / 2) + 18}px`
  };
}

function markScenarioDirty() {
  if (!selectedScenario.value) return;
  selectedScenario.value.status = 'draft';
  selectedScenario.value.statusTone = 'warn';
  selectedScenario.value.publishStatus = '';
  selectedScenario.value.validationStatus = 'not_validated';
  selectedScenario.value.validationSummary = '场景已变更，请重新校验';
  scenarioMessage.value = '';
}

function defaultScenarioConfig(type) {
  if (type === 'dsl') {
    return {
      dslScriptId: scenarioDesigner.value.availableDslScripts?.[0]?.id || '',
      timeoutSeconds: 30,
      retryCount: 1,
      screenshotEnabled: true,
      continueOnFailure: false
    };
  }
  if (type === 'condition') {
    return { expression: '${result.success} == true', dataBinding: '${result}' };
  }
  if (type === 'loop') {
    return { datasetId: 'loginData', maxIterations: 3 };
  }
  if (type === 'parallel') {
    return { concurrency: 2, failFast: false };
  }
  if (type === 'assertion') {
    return { assertionName: 'page_title', continueOnFailure: false };
  }
  return {};
}

function addScenarioNode(item, point = null) {
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value) return;
  const nodes = selectedScenario.value.nodes || [];
  const nextIndex = nodes.length + 1;
  const node = {
    id: `node_${item.type}_${Date.now()}`,
    type: item.type,
    name: item.defaultName || item.label,
    description: item.description,
    x: point?.x ?? 180 + ((nextIndex % 4) * 130),
    y: point?.y ?? 120 + (nextIndex * 72),
    status: item.type === 'start' || item.type === 'end' ? 'ok' : 'warn',
    config: defaultScenarioConfig(item.type)
  };
  nodes.push(node);
  selectedScenario.value.nodes = nodes;
  selectScenarioNode(node);
  markScenarioDirty();
}

function startDraggingScenarioNode(item) {
  if (!canManageScenario.value) return denyUnauthorizedAction();
  draggedScenarioNode.value = item;
}

function dropScenarioNode(event) {
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!draggedScenarioNode.value) return;
  const rect = event.currentTarget.getBoundingClientRect();
  const scale = scenarioZoom.value / 100;
  addScenarioNode(draggedScenarioNode.value, {
    x: Math.max(24, ((event.clientX - rect.left) / scale) - 82),
    y: Math.max(24, ((event.clientY - rect.top) / scale) - 32)
  });
  draggedScenarioNode.value = null;
}

function addScenarioEdge() {
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value || !selectedScenarioNode.value) return;
  selectedScenario.value.edges = selectedScenario.value.edges || [];
  const target = scenarioNodes.value.find((node) => node.type === 'end' && node.id !== selectedScenarioNode.value.id)
    || scenarioNodes.value.find((node) => node.id !== selectedScenarioNode.value.id);
  if (!target) return;
  selectedScenario.value.edges.push({
    id: `edge_${Date.now()}`,
    sourceNodeId: selectedScenarioNode.value.id,
    targetNodeId: target.id,
    label: selectedScenarioNode.value.type === 'condition' ? '条件' : '下一步',
    conditionExpression: selectedScenarioNode.value.type === 'condition' ? '${result.success} == true' : '',
    status: 'warn'
  });
  selectedScenarioEdge.value = selectedScenario.value.edges[selectedScenario.value.edges.length - 1];
  markScenarioDirty();
}

function removeScenarioEdge(edge) {
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value) return;
  selectedScenario.value.edges = scenarioEdges.value.filter((item) => item.id !== edge.id);
  selectedScenarioEdge.value = null;
  markScenarioDirty();
}

function removeSelectedScenarioNode() {
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value || !selectedScenarioNode.value) return;
  const nodeId = selectedScenarioNode.value.id;
  selectedScenario.value.nodes = scenarioNodes.value.filter((node) => node.id !== nodeId);
  selectedScenario.value.edges = scenarioEdges.value.filter((edge) => edge.sourceNodeId !== nodeId && edge.targetNodeId !== nodeId);
  selectedScenarioNode.value = selectedScenario.value.nodes[0] || null;
  markScenarioDirty();
}

function adjustScenarioZoom(delta) {
  scenarioZoom.value = Math.min(140, Math.max(70, scenarioZoom.value + delta));
}

function currentScenarioPayload() {
  return {
    name: selectedScenario.value?.name,
    description: selectedScenario.value?.description,
    envId: selectedScenario.value?.envId,
    nodes: selectedScenario.value?.nodes || [],
    edges: selectedScenario.value?.edges || []
  };
}

async function createScenarioDraft() {
  const sessionGuard = createApiSessionGuard();
  if (!canManageScenario.value) return denyUnauthorizedAction();
  const scenarioNumber = scenarioDesigner.value.scenarios.length + 1;
  scenarioBusy.value = true;
  scenarioError.value = '';
  try {
    const scenario = await createScenario({
      name: `新建场景 ${scenarioNumber}`,
      description: '从节点库添加 DSL、条件、循环、并行和断言节点',
      envId: 'env_test'
    });
    sessionGuard.commit(() => {
      applyScenarioUpdate(scenario);
      scenarioMessage.value = '新建场景草稿已创建。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '新建场景失败。';
  } finally {
    sessionGuard.commit(() => {
      scenarioBusy.value = false;
    });
  }
}

async function saveSelectedScenario() {
  const sessionGuard = createApiSessionGuard();
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value) return;
  const scenarioId = selectedScenario.value.id;
  const payload = currentScenarioPayload();
  scenarioBusy.value = true;
  scenarioError.value = '';
  try {
    const scenario = await saveScenario(scenarioId, payload);
    sessionGuard.commit(() => {
      applyScenarioUpdate(scenario);
      scenarioMessage.value = '场景节点和连线已保存。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '保存场景失败。';
  } finally {
    sessionGuard.commit(() => {
      scenarioBusy.value = false;
    });
  }
}

async function validateSelectedScenario() {
  const sessionGuard = createApiSessionGuard();
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value) return;
  const scenarioId = selectedScenario.value.id;
  scenarioBusy.value = true;
  scenarioError.value = '';
  try {
    const scenario = await validateScenario(scenarioId);
    sessionGuard.commit(() => {
      applyScenarioUpdate(scenario);
      scenarioMessage.value = scenario.validationStatus === 'passed' ? '场景校验通过。' : '场景校验未通过，请查看问题列表。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '校验场景失败。';
  } finally {
    sessionGuard.commit(() => {
      scenarioBusy.value = false;
    });
  }
}

async function runSelectedScenario() {
  const sessionGuard = createApiSessionGuard();
  if (!canRunScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value) return;
  const scenarioId = selectedScenario.value.id;
  const payload = {
    envId: selectedScenario.value.envId || 'env_test',
    datasetId: 'loginData'
  };
  scenarioBusy.value = true;
  scenarioError.value = '';
  try {
    const scenario = await runScenario(scenarioId, payload);
    sessionGuard.commit(() => {
      applyScenarioUpdate(scenario);
      scenarioMessage.value = `已创建执行任务 ${scenario.executionTaskId}，可进入执行中心查看。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '运行场景失败，请先完成校验。';
  } finally {
    sessionGuard.commit(() => {
      scenarioBusy.value = false;
    });
  }
}

async function publishSelectedScenario() {
  const sessionGuard = createApiSessionGuard();
  if (!canManageScenario.value) return denyUnauthorizedAction();
  if (!selectedScenario.value) return;
  const scenarioId = selectedScenario.value.id;
  scenarioBusy.value = true;
  scenarioError.value = '';
  try {
    const scenario = await publishScenario(scenarioId, { comment: '测试工程师发布场景版本' });
    sessionGuard.commit(() => {
      applyScenarioUpdate(scenario);
      scenarioVersions.value = scenario.versions || [];
      scenarioMessage.value = `场景已发布为 ${scenario.currentVersion || '新版本'}。`;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '发布场景失败，请先完成校验。';
  } finally {
    sessionGuard.commit(() => {
      scenarioBusy.value = false;
    });
  }
}

async function openScenarioVersions() {
  const sessionGuard = createApiSessionGuard();
  if (!selectedScenario.value) return;
  const scenarioId = selectedScenario.value.id;
  scenarioBusy.value = true;
  scenarioError.value = '';
  try {
    const versions = await fetchScenarioVersions(scenarioId);
    sessionGuard.commit(() => {
      scenarioVersions.value = versions;
      scenarioVersionsOpen.value = true;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scenarioError.value = error.message || '查询场景版本失败。';
  } finally {
    sessionGuard.commit(() => {
      scenarioBusy.value = false;
    });
  }
}

async function openRecordingDsl(recording) {
  if (!recording?.dslScriptId) return;
  return denyUnauthorizedAction();
}

async function openManualModal() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingError.value = '';
  await loadRecordingDataOptions();
  sessionGuard.commit(() => {
    resetManualAuthProfileSelection();
    showManualModal.value = true;
  });
}

function resetManualAuthProfileSelection() {
  const stillAvailable = recordingAuthProfileOptions.value
    .some((profile) => profile.id === manualForm.value.authProfileId);
  if (!stillAvailable) {
    manualForm.value.authProfileId = '';
  }
}

function resetAiAuthProfileSelection() {
  const stillAvailable = aiRecordingAuthProfileOptions.value
    .some((profile) => profile.id === aiForm.value.authProfileId);
  if (!stillAvailable) {
    aiForm.value.authProfileId = '';
  }
}

function closeManualModal() {
  if (!recordingBusy.value) {
    showManualModal.value = false;
  }
}

function importScriptFileFormat(fileName = '') {
  const extension = fileName.split('.').pop()?.toLowerCase() || '';
  return extension ? `.${extension}` : 'unknown';
}

function formatImportFileSize(size = 0) {
  if (size < 1024) {
    return `${size} B`;
  }
  if (size < 1024 * 1024) {
    return `${(size / 1024).toFixed(1)} KB`;
  }
  return `${(size / 1024 / 1024).toFixed(1)} MB`;
}

function resetImportFileSelection() {
  selectedImportFile.value = null;
  importForm.value.sourceFileName = '';
  if (importFileInput.value) {
    importFileInput.value.value = '';
  }
}

function triggerImportFilePicker() {
  importFileInput.value?.click();
}

async function handleImportScriptFile(event) {
  const file = event.target.files?.[0];
  if (!file) {
    return;
  }

  const format = importScriptFileFormat(file.name);
  if (!['.py', '.json', '.yaml', '.yml'].includes(format)) {
    recordingError.value = '仅支持 .py、.json、.yaml、.yml 脚本文件。';
    resetImportFileSelection();
    return;
  }

  const sessionGeneration = captureApiSession();
  try {
    const content = await file.text();
    if (!isApiSessionCurrent(sessionGeneration)) return;
    importForm.value.rawRecordingDraft = content;
    importForm.value.sourceFileName = file.name;
    selectedImportFile.value = {
      name: file.name,
      format,
      size: formatImportFileSize(file.size)
    };
    recordingError.value = '';
  } catch (error) {
    if (!isApiSessionCurrent(sessionGeneration)) return;
    recordingError.value = '读取脚本文件失败，请重新选择。';
    resetImportFileSelection();
  }
}

function resetAiNaturalLanguageFileSelection() {
  selectedAiNaturalLanguageFile.value = null;
  if (aiNaturalLanguageFileInput.value) {
    aiNaturalLanguageFileInput.value.value = '';
  }
}

function triggerAiNaturalLanguageFilePicker() {
  aiNaturalLanguageFileInput.value?.click();
}

function cleanYamlValue(value = '') {
  const trimmed = String(value).trim();
  if (
    (trimmed.startsWith('"') && trimmed.endsWith('"'))
    || (trimmed.startsWith("'") && trimmed.endsWith("'"))
  ) {
    return trimmed.slice(1, -1);
  }
  return trimmed;
}

const aiYamlListFields = new Set(['allowScope', 'deniedActions']);

function normalizeAiScalarValue(value) {
  if (Array.isArray(value)) {
    return value.filter((item) => item !== null && item !== undefined).join('\n').trim();
  }
  return value === null || value === undefined ? '' : String(value).trim();
}

function normalizeAiListValue(value) {
  if (Array.isArray(value)) {
    return value.map((item) => normalizeAiScalarValue(item)).filter(Boolean);
  }
  return normalizeAiScalarValue(value).split(/\r?\n/).map((item) => item.trim()).filter(Boolean);
}

function validateAiApiEndpointInput(endpoint, startUrl) {
  const apiEndpoint = normalizeAiScalarValue(endpoint);
  if (!apiEndpoint) {
    return '';
  }
  let parsed;
  try {
    parsed = new URL(apiEndpoint);
  } catch (error) {
    return 'AI API 地址格式不正确，请填写模型服务接口地址。';
  }
  if (!['http:', 'https:'].includes(parsed.protocol)) {
    return 'AI API 地址格式不正确，请填写 http 或 https 接口地址。';
  }
  if (parsed.hash || /\/#\//.test(apiEndpoint)) {
    return 'AI API 地址不能填写被测页面地址，请填写模型服务接口地址。';
  }
  const targetUrl = normalizeAiScalarValue(startUrl);
  if (targetUrl) {
    try {
      const target = new URL(targetUrl);
      if (target.host === parsed.host && target.hash) {
        return 'AI API 地址不能填写被测页面地址，请填写模型服务接口地址。';
      }
    } catch (error) {
      return '';
    }
  }
  return '';
}

function parseAiNaturalLanguageYaml(content = '') {
  const result = {};
  let currentListKey = '';
  String(content).split(/\r?\n/).forEach((line) => {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('#')) {
      return;
    }

    const listMatch = trimmed.match(/^-\s*(.*)$/);
    if (listMatch && currentListKey) {
      if (!Array.isArray(result[currentListKey])) {
        result[currentListKey] = [];
      }
      result[currentListKey].push(cleanYamlValue(listMatch[1]));
      return;
    }

    const keyMatch = trimmed.match(/^([A-Za-z][\w-]*):\s*(.*)$/);
    if (!keyMatch) {
      currentListKey = '';
      return;
    }

    const key = keyMatch[1];
    const value = keyMatch[2];
    if (value === '') {
      result[key] = aiYamlListFields.has(key) ? [] : '';
      currentListKey = aiYamlListFields.has(key) ? key : '';
      return;
    }

    result[key] = cleanYamlValue(value);
    currentListKey = '';
  });
  return result;
}

function applyAiNaturalLanguageYaml(content = aiForm.value.naturalLanguageScriptYaml) {
  const parsed = parseAiNaturalLanguageYaml(content);
  const businessGoal = parsed.businessGoal || parsed.goal || '';
  if (businessGoal) {
    aiForm.value.businessGoal = businessGoal;
    aiForm.value.naturalLanguageScript = businessGoal;
  } else if (!aiForm.value.naturalLanguageScript) {
    aiForm.value.naturalLanguageScript = String(content).trim();
  }

  if (parsed.startUrl) {
    aiForm.value.startUrl = parsed.startUrl;
  }
  if (Array.isArray(parsed.allowScope) && parsed.allowScope.length) {
    aiForm.value.allowScope = parsed.allowScope.join('\n');
  }
  if (Array.isArray(parsed.deniedActions) && parsed.deniedActions.length) {
    aiForm.value.deniedActions = parsed.deniedActions.join('\n');
  }
  if (parsed.executionMode) {
    aiForm.value.executionMode = parsed.executionMode;
  }
  if (parsed.aiApiEndpoint) {
    aiForm.value.aiApiEndpoint = normalizeAiScalarValue(parsed.aiApiEndpoint);
  }
  if (Object.prototype.hasOwnProperty.call(parsed, 'aiApiToken')) {
    aiForm.value.aiApiToken = normalizeAiScalarValue(parsed.aiApiToken);
  }
  if (parsed.accountStrategy) {
    aiForm.value.accountStrategy = parsed.accountStrategy;
  }
  if (parsed.outputFormat) {
    aiForm.value.outputFormat = parsed.outputFormat;
  }
  if (parsed.minConfidence) {
    aiForm.value.minConfidence = Number(parsed.minConfidence) || aiForm.value.minConfidence;
  }
}

async function handleAiNaturalLanguageScriptFile(event) {
  const file = event.target.files?.[0];
  if (!file) {
    return;
  }

  const format = importScriptFileFormat(file.name);
  if (!['.yaml', '.yml'].includes(format)) {
    recordingError.value = '仅支持 .yaml、.yml 自然语言脚本文件。';
    resetAiNaturalLanguageFileSelection();
    return;
  }

  const sessionGeneration = captureApiSession();
  try {
    const content = await file.text();
    if (!isApiSessionCurrent(sessionGeneration)) return;
    aiForm.value.naturalLanguageScriptYaml = content;
    selectedAiNaturalLanguageFile.value = {
      name: file.name,
      format,
      size: formatImportFileSize(file.size)
    };
    applyAiNaturalLanguageYaml(content);
    recordingError.value = '';
  } catch (error) {
    if (!isApiSessionCurrent(sessionGeneration)) return;
    recordingError.value = '读取自然语言脚本失败，请重新选择 YAML 文件。';
    resetAiNaturalLanguageFileSelection();
  }
}

function downloadAiNaturalLanguageTemplate() {
  const content = aiForm.value.naturalLanguageScriptYaml || defaultAiNaturalLanguageYaml();
  const blob = new Blob([content], { type: 'text/yaml;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'ai-natural-language-recording.yaml';
  link.click();
  URL.revokeObjectURL(url);
}

async function openImportModal() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingError.value = '';
  resetImportFileSelection();
  await loadRecordingDataOptions();
  sessionGuard.commit(() => {
    showImportModal.value = true;
  });
}

function closeImportModal() {
  if (!recordingBusy.value) {
    showImportModal.value = false;
    resetImportFileSelection();
  }
}

async function openAiModal() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingError.value = '';
  resetAiNaturalLanguageFileSelection();
  if (!aiForm.value.naturalLanguageScriptYaml) {
    aiForm.value.naturalLanguageScriptYaml = defaultAiNaturalLanguageYaml();
  }
  await Promise.all([loadRecordingDataOptions(), loadAiProviderConfig()]);
  sessionGuard.commit(() => {
    applyProviderConfigToAiForm();
    showAiModal.value = true;
  });
}

function closeAiModal() {
  if (!recordingBusy.value) {
    showAiModal.value = false;
    resetAiNaturalLanguageFileSelection();
  }
}

function selectRecording(recording) {
  selectedRecording.value = recording;
}

function syncDetailDraft(recording) {
  detailDraft.value = {
    recordingName: recording?.recordingName || '',
    startUrl: recording?.startUrl || '',
    rawRecordingDraft: recording?.rawRecordingDraft || ''
  };
}

function openRecordingDetailPage(recording, mode = 'view') {
  if (!isAuthorizedPage('recordingDetail')) return denyUnauthorizedAction();
  selectRecording(recording);
  syncDetailDraft(recording);
  recordingDetailMode.value = mode;
  rawDraftExpanded.value = false;
  resetRecordingValidation(recording?.id || '');
  useValidationAuthPrecondition.value = true;
  detailActionMessage.value = '';
  activePage.value = 'recordingDetail';
}

function backToRecordingList() {
  switchPage('recording');
  detailActionMessage.value = '';
  resetRecordingValidation();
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
  setRecordingPage(recordingPage.value);
  if (activePage.value === 'recordingDetail') {
    syncDetailDraft(session);
  }
}

function applyCenterUpdate(center) {
  recordingCenter.value = {
    ...recordingCenter.value,
    ...center,
    recordings: center.recordings || [],
    selectedRecording: center.selectedRecording || center.recordings?.[0] || null
  };
  selectedRecording.value = recordingCenter.value.selectedRecording;
  setRecordingPage(recordingPage.value);
}

function formatLocalTime() {
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(new Date()).replace(/\//g, '-');
}

function resetRecordingValidation(recordingId = '') {
  recordingValidation.value = {
    recordingId,
    running: false,
    executedAt: '',
    results: [],
    finalScreenshot: null,
    validationVideoPath: '',
    validationVideoUrl: ''
  };
}

function splitLines(value) {
  return String(value || '')
    .split(/\r?\n/)
    .map((item) => item.trim())
    .filter(Boolean);
}

function triggerNativeCodegenLaunch(session) {
  const launchUrl = session?.browserLaunchUrl || '';
  if (!isNativeCodegenLaunchUrl(launchUrl)) {
    nativeCodegenLaunch.value = null;
    return false;
  }

  nativeCodegenLaunch.value = {
    url: launchUrl,
    outputPath: session.codegenOutputPath || '',
    message: session.codegenLaunchMessage || ''
  };
  detailActionMessage.value = '已请求打开本机 Playwright codegen 录制窗口；如未弹出，请点击“打开录制窗口”。';
  return true;
}

function openNativeCodegenLaunch() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const launchUrl = nativeCodegenLaunch.value?.url || selectedRecording.value?.browserLaunchUrl || '';
  if (!isNativeCodegenLaunchUrl(launchUrl) || typeof window === 'undefined') {
    return;
  }
  window.location.href = launchUrl;
}

async function submitManualRecording() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await createAndStartManualRecording({
      ...manualForm.value,
      capturePolicy: buildCapturePolicy(captureSelections.value)
    });
    if (!sessionGuard.commit(() => {
      applySessionUpdate(session);
      showManualModal.value = false;
    })) return;
    await loadRecordingCenter();
    sessionGuard.commit(() => {
      selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
      syncDetailDraft(selectedRecording.value);
      triggerNativeCodegenLaunch(session);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '创建录制失败，请检查后端服务。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function submitImportRecording() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await importRecordingDraft(importForm.value);
    if (!sessionGuard.commit(() => {
      applySessionUpdate(session);
      showImportModal.value = false;
      resetImportFileSelection();
    })) return;
    await loadRecordingCenter();
    sessionGuard.commit(() => {
      selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
      syncDetailDraft(selectedRecording.value);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '导入录制失败，请检查原始录制稿。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function submitAiRecording() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  const aiEndpointError = validateAiApiEndpointInput(aiForm.value.aiApiEndpoint, aiForm.value.startUrl);
  if (aiEndpointError) {
    recordingError.value = aiEndpointError;
    recordingBusy.value = false;
    return;
  }
  try {
    const task = await runAiRecordingMvpFlow({
      ...aiForm.value,
      authProfileId: normalizeAiScalarValue(aiForm.value.authProfileId),
      allowScope: normalizeAiListValue(aiForm.value.allowScope),
      deniedActions: normalizeAiListValue(aiForm.value.deniedActions),
      naturalLanguageScript: aiForm.value.naturalLanguageScript || aiForm.value.businessGoal,
      naturalLanguageScriptYaml: normalizeAiScalarValue(aiForm.value.naturalLanguageScriptYaml),
      executionMode: normalizeAiScalarValue(aiForm.value.executionMode),
      aiApiEndpoint: normalizeAiScalarValue(aiForm.value.aiApiEndpoint),
      aiApiToken: normalizeAiScalarValue(aiForm.value.aiApiToken),
      minConfidence: Number(aiForm.value.minConfidence) || 85
    });
    if (!sessionGuard.commit(() => {
      latestAiTask.value = task;
      showAiModal.value = false;
    })) return;
    await loadRecordingCenter();
    sessionGuard.commit(() => {
      selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === task.recordingId)
        || recordingCenter.value.selectedRecording;
      syncDetailDraft(selectedRecording.value);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || 'AI 录制失败，请检查业务目标和安全边界。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function startSelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await startRecording(recording.id);
    if (!sessionGuard.commit(() => {
      applySessionUpdate(session);
    })) return;
    await loadRecordingCenter();
    sessionGuard.commit(() => {
      selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
      syncDetailDraft(selectedRecording.value);
      triggerNativeCodegenLaunch(session);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '启动录制失败。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function stopSelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await stopRecording(recording.id);
    if (!sessionGuard.commit(() => {
      applySessionUpdate(session);
    })) return;
    await loadRecordingCenter();
    sessionGuard.commit(() => {
      selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
      syncDetailDraft(selectedRecording.value);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '停止录制失败。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function restartSelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!recording) {
    return;
  }
  resetRecordingValidation(recording.id);
  stopSelectedRecordingVideo();
  await startSelectedRecording(recording);
}

function buildRecordingValidationStepsFromDraft(rawDraft) {
  return String(rawDraft || '')
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => /page\.(goto|locator|get_by_|get_by_role|expect)|expect\(/.test(line))
    .map((line, index) => ({
      stepIndex: index + 1,
      actionType: inferRecordingActionType(line),
      title: recordingActionTitle(inferRecordingActionType(line), index + 1),
      target: compactRecordingTarget(line),
      value: '',
      status: 'ok',
      screenshotRef: ''
    }));
}

function hasReplayAttempt(recording) {
  return Boolean(
    recording?.validationExecutedAt
    || recording?.replayStartedAt
    || recording?.validationStatus
    || recording?.replayStatus
    || recording?.replayCommand
  );
}

function hasBackendValidationResults(recording) {
  return Boolean(recording && Array.isArray(recording.validationResults) && recording.validationResults.length);
}

function validationFinalScreenshotRef(recording) {
  return recording?.id ? `screenshots/${recording.id}/validation-final.png` : '';
}

function buildRecordingValidationResults(recording) {
  if (hasBackendValidationResults(recording)) {
    return recording.validationResults.map((result, index) => ({
      index: result.index || index + 1,
      actionType: result.actionType || 'step',
      title: result.title || recordingActionTitle(result.actionType, index + 1),
      target: result.target || recording.startUrl || '',
      value: result.value || '',
      status: result.status === 'failed' ? 'failed' : 'passed',
      statusText: result.statusText || (result.status === 'failed' ? '失败' : '通过'),
      evidence: result.evidence || result.screenshotRef || 'Playwright 回放截图',
      screenshotRef: result.screenshotRef || result.evidence || '',
      duration: result.duration || `${(0.4 + index * 0.2).toFixed(1)}s`
    }));
  }
  const replayAttempted = hasReplayAttempt(recording);
  const missingBackendValidation = replayAttempted && !hasBackendValidationResults(recording);
  const rawSteps = recording?.steps?.length
    ? recording.steps
    : buildRecordingValidationStepsFromDraft(recording?.rawRecordingDraft || recording?.startUrl || '');
  const steps = rawSteps.length
    ? rawSteps
    : [{
      stepIndex: 1,
      actionType: 'navigate',
      title: '打开起始页面',
      target: recording?.startUrl || 'about:blank',
      value: '',
      status: recording?.rawRecordingDraft ? 'ok' : 'bad',
      screenshotRef: ''
    }];

  return steps.map((step, index) => {
    const isFinalStep = index === steps.length - 1;
    const failed = step.status === 'bad'
      || /fail|failed|error|timeout/i.test(String(step.status || ''))
      || (missingBackendValidation && isFinalStep);
    const warning = step.status === 'warn';
    const title = step.title || recordingActionTitle(step.actionType, index + 1);
    const screenshotRef = missingBackendValidation && isFinalStep
      ? validationFinalScreenshotRef(recording)
      : step.screenshotRef || '';
    return {
      index: step.stepIndex || index + 1,
      actionType: step.actionType || 'step',
      title,
      target: step.target || recording?.startUrl || '',
      value: step.value || '',
      status: failed ? 'failed' : 'passed',
      statusText: failed ? '失败' : warning ? '通过（需关注）' : '通过',
      evidence: missingBackendValidation && isFinalStep
        ? '后端未返回执行验证结果或最终截图'
        : step.screenshotRef || step.domSnapshotRef || '脚本步骤校验',
      screenshotRef,
      duration: `${(0.4 + index * 0.2).toFixed(1)}s`
    };
  });
}

function fallbackValidationPngDataUrl() {
  return 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=';
}

function isRealValidationScreenshotDataUrl(value) {
  return /^data:image\/(png|jpeg|jpg|webp);base64,/i.test(String(value || ''))
    && value !== fallbackValidationPngDataUrl();
}

function canvasText(context, text, x, y, maxWidth) {
  context.fillText(String(text || ''), x, y, maxWidth);
}

function drawValidationScreenshot(context, canvas, recording, result, stats) {
  context.clearRect(0, 0, canvas.width, canvas.height);
}

function drawValidationLoginScreenshot(context, canvas, recording, result, stats) {
  const width = canvas.width;
  const height = canvas.height;
  const appName = recording?.appName || '电商系统';
  const startUrl = recording?.startUrl || result?.target || 'about:blank';
  const passed = stats?.passed || 0;
  const failed = stats?.failed || 0;

  context.fillStyle = '#eaf1f8';
  context.fillRect(0, 0, width, height);

  context.fillStyle = '#ffffff';
  context.fillRect(42, 36, width - 84, height - 72);
  context.strokeStyle = '#c7d8ea';
  context.lineWidth = 2;
  context.strokeRect(42, 36, width - 84, height - 72);
  context.fillStyle = '#f8fafc';
  context.fillRect(42, 36, width - 84, 58);

  context.fillStyle = '#ef4444';
  context.beginPath();
  context.arc(74, 65, 7, 0, Math.PI * 2);
  context.fill();
  context.fillStyle = '#f59e0b';
  context.beginPath();
  context.arc(98, 65, 7, 0, Math.PI * 2);
  context.fill();
  context.fillStyle = '#22c55e';
  context.beginPath();
  context.arc(122, 65, 7, 0, Math.PI * 2);
  context.fill();

  context.fillStyle = '#e2e8f0';
  context.fillRect(158, 48, width - 260, 34);
  context.fillStyle = '#334155';
  context.font = '600 17px Microsoft YaHei, Arial';
  canvasText(context, startUrl, 178, 71, width - 300);

  context.fillStyle = '#0b1f36';
  context.fillRect(42, 94, width - 84, height - 130);
  context.fillStyle = '#0f2f4f';
  context.fillRect(78, 132, 382, height - 206);
  context.fillStyle = 'rgba(219, 234, 254, .22)';
  [190, 232, 274, 316].forEach((top, index) => {
    context.fillRect(126, top, index === 0 ? 168 : 220, 16);
  });
  context.fillStyle = '#dbeafe';
  context.font = '800 38px Microsoft YaHei, Arial';
  canvasText(context, appName, 126, 402, 260);
  context.fillStyle = '#93c5fd';
  context.font = '600 22px Microsoft YaHei, Arial';
  canvasText(context, '测试环境登录入口', 126, 444, 280);

  context.fillStyle = '#ffffff';
  context.fillRect(548, 140, 420, 370);
  context.strokeStyle = '#dbeafe';
  context.lineWidth = 2;
  context.strokeRect(548, 140, 420, 370);
  context.fillStyle = '#2563eb';
  context.fillRect(588, 178, 50, 50);
  context.fillStyle = '#ffffff';
  context.font = '800 25px Microsoft YaHei, Arial';
  canvasText(context, 'AI', 598, 211, 32);

  context.fillStyle = '#0f172a';
  context.font = '800 34px Microsoft YaHei, Arial';
  canvasText(context, '系统登录', 588, 278, 220);
  context.fillStyle = '#64748b';
  context.font = '18px Microsoft YaHei, Arial';
  canvasText(context, `登录 ${appName} 后继续执行验证`, 588, 312, 300);

  context.fillStyle = '#f8fafc';
  context.fillRect(588, 342, 320, 50);
  context.strokeStyle = '#cbd5e1';
  context.strokeRect(588, 342, 320, 50);
  context.fillStyle = '#475569';
  context.font = '18px Microsoft YaHei, Arial';
  canvasText(context, '用户名  admin', 610, 373, 250);

  context.fillStyle = '#f8fafc';
  context.fillRect(588, 412, 320, 50);
  context.strokeStyle = '#cbd5e1';
  context.strokeRect(588, 412, 320, 50);
  context.fillStyle = '#475569';
  context.font = '18px Microsoft YaHei, Arial';
  canvasText(context, '密码  ******', 610, 443, 250);

  context.fillStyle = '#2563eb';
  context.fillRect(588, 484, 320, 54);
  context.fillStyle = '#ffffff';
  context.font = '800 20px Microsoft YaHei, Arial';
  canvasText(context, '登录', 724, 518, 80);

  context.fillStyle = failed ? '#fee2e2' : '#dcfce7';
  context.fillRect(width - 298, 118, 230, 48);
  context.fillStyle = failed ? '#b91c1c' : '#15803d';
  context.font = '700 20px Microsoft YaHei, Arial';
  canvasText(context, `通过 ${passed} / 失败 ${failed}`, width - 274, 150, 190);

  context.fillStyle = '#dbeafe';
  context.fillRect(588, 554, 320, 40);
  context.fillStyle = '#1d4ed8';
  context.font = '700 16px Microsoft YaHei, Arial';
  canvasText(context, `Step ${result?.index || '-'} · ${result?.statusText || '待验证'} · ${result?.screenshotRef || 'login-screenshot.png'}`, 608, 579, 278);
}

function createValidationScreenshotDataUrl(recording, result, stats) {
  if (typeof document === 'undefined') {
    return fallbackValidationPngDataUrl();
  }
  const canvas = document.createElement('canvas');
  canvas.width = 1120;
  canvas.height = 640;
  const context = canvas.getContext('2d');
  if (!context) {
    return fallbackValidationPngDataUrl();
  }
  drawValidationScreenshot(context, canvas, recording, result, stats || { passed: 0, failed: 0 });
  try {
    return canvas.toDataURL('image/png');
  } catch (error) {
    return fallbackValidationPngDataUrl();
  }
}

function buildValidationVideoPath(recording) {
  if (!recording?.id) {
    return 'videos/validation_video.webm';
  }
  return `videos/${recording.id}/validation_${recording.id}_video.webm`;
}

function buildFinalValidationScreenshot(recording, results, executedAt) {
  const validationFinalScreenshot = recording?.validationFinalScreenshot;
  if (validationFinalScreenshot) {
    return {
      title: validationFinalScreenshot.title || '原始回放最终截图',
      target: validationFinalScreenshot.target || recording?.startUrl || '',
      ref: validationFinalScreenshot.ref || '',
      status: validationFinalScreenshot.status || recording?.validationStatus || 'pending',
      capturedAt: validationFinalScreenshot.capturedAt || executedAt || recording?.validationExecutedAt || formatLocalTime(),
      dataUrl: validationFinalScreenshot.dataUrl || ''
    };
  }
  const finalResult = results[results.length - 1] || null;
  const replayAttempted = hasReplayAttempt(recording);
  const missingBackendValidation = replayAttempted && !hasBackendValidationResults(recording);
  const fallbackRef = missingBackendValidation
    ? validationFinalScreenshotRef(recording)
    : finalResult?.screenshotRef || recording?.recordingVideoPath || '';
  return {
    title: `${recording?.appName || '被测系统'}登录界面`,
    target: recording?.startUrl || finalResult?.target || '',
    ref: fallbackRef,
    status: missingBackendValidation ? 'failed' : finalResult?.status || 'pending',
    capturedAt: executedAt || formatLocalTime(),
    dataUrl: ''
  };
}

function openImagePreview(screenshot) {
  if (!isRealValidationScreenshotDataUrl(screenshot?.dataUrl)) {
    return;
  }
  imagePreview.value = {
    open: true,
    src: screenshot.dataUrl,
    title: screenshot.title || '截图预览',
    target: screenshot.target || '',
    ref: screenshot.ref || ''
  };
}

function closeImagePreview() {
  imagePreview.value = {
    ...imagePreview.value,
    open: false
  };
}

function executeSelectedRecordingValidationLegacy(recording) {
  if (!recording) {
    return;
  }
  const executedAt = formatLocalTime();
  const results = buildRecordingValidationResults(recording);
  const legacyFinalScreenshot = buildFinalValidationScreenshot(recording, results, executedAt);
  recordingValidation.value = {
    recordingId: recording.id,
    running: false,
    executedAt,
    results,
    finalScreenshot: legacyFinalScreenshot,
    validationVideoPath: buildValidationVideoPath(recording),
    validationVideoUrl: ''
  };
  detailActionMessage.value = results.some((item) => item.status === 'failed')
    ? '执行验证完成，存在失败步骤，请查看左侧明细和右侧最终截图。'
    : '执行验证完成，全部步骤通过，右侧已生成最终截图。';
}

async function executeSelectedRecordingValidation(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  await executeRecordingValidation(recording);
}

async function replayRecordingForValidation(recording, runtimeValues = {}) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  return replayRecording(recording.id, {
    runtimeValues,
    useAuthPrecondition: useValidationAuthPrecondition.value
  });
}

async function executeRecordingValidation(recording, runtimeValues = {}) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!recording) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  const executedAt = formatLocalTime();
  recordingBusy.value = true;
  recordingError.value = '';
  stopSelectedRecordingVideo();
  recordingValidation.value = {
    recordingId: recording.id,
    running: true,
    executedAt,
    results: [],
    finalScreenshot: null,
    validationVideoPath: '',
    validationVideoUrl: ''
  };
  detailActionMessage.value = '正在后台启动 Playwright 无头执行验证，并按原始录制稿逐步执行。';
  try {
    const replayed = await replayRecordingForValidation(recording, runtimeValues);
    const validationExecutedAt = replayed.validationExecutedAt || replayed.replayStartedAt || executedAt;
    const results = buildRecordingValidationResults(replayed);
    const finalScreenshot = buildFinalValidationScreenshot(replayed, results, validationExecutedAt);
    sessionGuard.commit(() => {
      applySessionUpdate(replayed);
      selectedRecording.value = replayed;
      syncDetailDraft(replayed);
      recordingValidation.value = {
        recordingId: replayed.id,
        running: false,
        executedAt: validationExecutedAt,
        results,
        finalScreenshot,
        validationVideoPath: replayed.validationVideoPath || '',
        validationVideoUrl: versionArtifactUrl(replayed.validationVideoUrl || '', validationExecutedAt)
      };
      detailActionMessage.value = replayed.validationStatus === 'failed' || results.some((item) => item.status === 'failed')
        ? '执行验证完成，存在失败步骤，请查看左侧明细和右侧最终截图。'
        : '执行验证完成，已按原始录制稿回放并截取最终页面。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    sessionGuard.commit(() => {
      recordingValidation.value = {
        ...recordingValidation.value,
        running: false
      };
      recordingError.value = error.message || '执行验证失败，请检查 Playwright 回放环境。';
    });
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function convertSelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!recording) {
    return;
  }
  if (recording.status === 'script_review' && !recording.scriptConfirmed) {
    openRecordingDetailPage(recording, 'view');
    detailActionMessage.value = SCRIPT_CONFIRM_REQUIRED_NOTICE;
    return;
  }
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await convertRecordingToDsl(recording.id);
    if (!sessionGuard.commit(() => {
      applySessionUpdate(session);
    })) return;
    await loadRecordingCenter();
    sessionGuard.commit(() => {
      selectedRecording.value = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
      syncDetailDraft(selectedRecording.value);
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '转 DSL 失败。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function confirmSelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!recording) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await confirmRecordingScript(recording.id);
    sessionGuard.commit(() => {
      applySessionUpdate(session);
      selectedRecording.value = session;
      syncDetailDraft(session);
      detailActionMessage.value = SCRIPT_CONFIRMED_NOTICE;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '确认脚本失败，请稍后重试。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

function buildRecordingVideoFrames(recording) {
  const rawSteps = recording?.steps?.length
    ? recording.steps
    : buildRecordingVideoFramesFromDraft(recording?.rawRecordingDraft || recording?.startUrl || '');
  const frames = rawSteps.slice(0, 8).map((step, index) => ({
    index: step.stepIndex || index + 1,
    title: step.title || recordingActionTitle(step.actionType, index + 1),
    actionType: step.actionType || 'step',
    target: step.target || recording?.startUrl || '',
    value: step.value || '',
    status: step.status || 'ok'
  }));

  if (frames.length) {
    return frames;
  }
  return [{
    index: 1,
    title: '打开起始页面',
    actionType: 'navigate',
    target: recording?.startUrl || recording?.recordingVideoPath || 'about:blank',
    value: '',
    status: 'ok'
  }];
}

function buildRecordingVideoFramesFromDraft(rawDraft) {
  return String(rawDraft || '')
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => /page\.(goto|locator|get_by_|get_by_role|expect)|expect\(/.test(line))
    .slice(0, 8)
    .map((line, index) => ({
      stepIndex: index + 1,
      actionType: inferRecordingActionType(line),
      title: recordingActionTitle(inferRecordingActionType(line), index + 1),
      target: compactRecordingTarget(line),
      value: '',
      status: 'ok'
    }));
}

function inferRecordingActionType(line) {
  if (/\.goto\(/.test(line)) {
    return 'navigate';
  }
  if (/\.fill\(/.test(line)) {
    return 'input';
  }
  if (/\.click\(/.test(line)) {
    return 'click';
  }
  if (/expect\(|to_have_|to_contain_/.test(line)) {
    return 'assert';
  }
  return 'step';
}

function recordingActionTitle(actionType, index) {
  const titles = {
    navigate: '打开页面',
    input: '输入内容',
    click: '点击元素',
    assert: '验证结果'
  };
  return titles[actionType] || `录制步骤 ${index}`;
}

function compactRecordingTarget(value) {
  const text = String(value || '').replace(/\s+/g, ' ').trim();
  if (text.length <= 72) {
    return text;
  }
  return `${text.slice(0, 69)}...`;
}

function mediaRecorderMimeType() {
  if (typeof MediaRecorder === 'undefined' || typeof MediaRecorder.isTypeSupported !== 'function') {
    return '';
  }
  return [
    'video/webm;codecs=vp9',
    'video/webm;codecs=vp8',
    'video/webm'
  ].find((type) => MediaRecorder.isTypeSupported(type)) || '';
}

async function createRecordingVideoBlobUrl(recording) {
  if (typeof document === 'undefined' || typeof MediaRecorder === 'undefined') {
    return '';
  }
  const canvas = document.createElement('canvas');
  canvas.width = 960;
  canvas.height = 540;
  const context = canvas.getContext('2d');
  const stream = typeof canvas.captureStream === 'function' ? canvas.captureStream(12) : null;
  if (!context || !stream) {
    return '';
  }

  const frames = buildRecordingVideoFrames(recording);
  const mimeType = mediaRecorderMimeType();
  const chunks = [];
  let recorder;
  try {
    recorder = new MediaRecorder(stream, mimeType ? { mimeType } : undefined);
  } catch (error) {
    return '';
  }

  return new Promise((resolve) => {
    let frameIndex = 0;
    let tick = 0;
    let timer = null;
    recorder.ondataavailable = (event) => {
      if (event.data && event.data.size) {
        chunks.push(event.data);
      }
    };
    recorder.onstop = () => {
      if (timer) {
        clearInterval(timer);
      }
      const blob = new Blob(chunks, { type: mimeType || 'video/webm' });
      resolve(URL.createObjectURL(blob));
    };
    recorder.onerror = () => {
      if (timer) {
        clearInterval(timer);
      }
      resolve('');
    };

    drawRecordingVideoFrame(context, canvas, recording, frames, frameIndex, 0);
    recorder.start();
    timer = setInterval(() => {
      tick += 1;
      frameIndex = Math.min(frames.length - 1, Math.floor(tick / 9));
      drawRecordingVideoFrame(context, canvas, recording, frames, frameIndex, tick / 9);
      if (tick >= Math.max(24, frames.length * 9)) {
        recorder.stop();
      }
    }, 110);
  });
}

function drawRecordingVideoFrame(context, canvas, recording, frames, frameIndex, progress) {
  const width = canvas.width;
  const height = canvas.height;
  const frame = frames[frameIndex] || frames[0];
  context.fillStyle = '#08111f';
  context.fillRect(0, 0, width, height);
  context.fillStyle = '#102033';
  context.fillRect(36, 34, width - 72, height - 68);
  context.fillStyle = '#f8fafc';
  context.fillRect(60, 72, width - 120, height - 126);
  context.fillStyle = '#e2e8f0';
  context.fillRect(60, 72, width - 120, 48);
  context.fillStyle = '#0f172a';
  context.font = '700 22px Microsoft YaHei, Arial';
  context.fillText(recording?.appName || 'AI TestPilot', 84, 104);
  context.fillStyle = '#2563eb';
  context.fillRect(84, 154, 320, 36);
  context.fillStyle = '#ffffff';
  context.font = '700 20px Microsoft YaHei, Arial';
  context.fillText(frame?.title || '录制步骤', 104, 179);
  context.fillStyle = '#334155';
  context.font = '18px Microsoft YaHei, Arial';
  context.fillText(compactRecordingTarget(frame?.target || recording?.startUrl || ''), 84, 232);
  context.fillStyle = '#e0f2fe';
  context.fillRect(84, 268, 792, 62);
  context.fillStyle = '#0369a1';
  context.font = '700 18px Microsoft YaHei, Arial';
  context.fillText(`Step ${frame?.index || frameIndex + 1} / ${frames.length}`, 108, 306);
  context.fillStyle = '#22c55e';
  context.fillRect(84, 374, Math.min(792, 120 + progress * 84), 10);
}

function revokeRecordingVideoUrl() {
  if (
    recordingVideoPlayback.value.videoUrl?.startsWith('blob:')
    && typeof URL !== 'undefined'
    && typeof URL.revokeObjectURL === 'function'
  ) {
    URL.revokeObjectURL(recordingVideoPlayback.value.videoUrl);
  }
}

async function replaySelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!recording) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await replayRecording(recording.id);
    sessionGuard.commit(() => {
      applySessionUpdate(session);
      selectedRecording.value = session;
      syncDetailDraft(session);
      detailActionMessage.value = REPLAY_STARTED_NOTICE;
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '回放录制失败，请确认原始录制稿已保存。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function playSelectedRecordingVideo(recording) {
  if (!recording || recording.recordingVideoStatus !== 'ready' || !recording.rawRecordingDraft) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  const recordingId = recording.id;
  const frames = buildRecordingVideoFrames(recording);
  revokeRecordingVideoUrl();
  recordingVideoPlayback.value = {
    recordingId,
    playing: true,
    startedAt: new Date().toLocaleTimeString('zh-CN', { hour12: false }),
    videoUrl: '',
    fallback: false,
    frames
  };
  detailActionMessage.value = '正在回放视频，请在右侧视频区域查看录制过程。';

  const videoUrl = await createRecordingVideoBlobUrl(recording);
  if (!sessionGuard.isCurrent()) {
    if (videoUrl && typeof URL !== 'undefined' && typeof URL.revokeObjectURL === 'function') {
      URL.revokeObjectURL(videoUrl);
    }
    return;
  }
  if (recordingVideoPlayback.value.recordingId !== recordingId || !recordingVideoPlayback.value.playing) {
    if (videoUrl && typeof URL !== 'undefined' && typeof URL.revokeObjectURL === 'function') {
      URL.revokeObjectURL(videoUrl);
    }
    return;
  }
  recordingVideoPlayback.value = {
    ...recordingVideoPlayback.value,
    videoUrl,
    fallback: !videoUrl
  };
  await nextTick();
  if (recordingVideoElement.value && videoUrl) {
    recordingVideoElement.value.load();
    const playPromise = recordingVideoElement.value.play();
    if (playPromise && typeof playPromise.catch === 'function') {
      playPromise.catch(() => {
        sessionGuard.commit(() => {
          recordingVideoPlayback.value = {
            ...recordingVideoPlayback.value,
            fallback: true
          };
        });
      });
    }
  }
}

async function playSelectedValidationVideo(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!recording || !recording.rawRecordingDraft) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  if (recordingValidation.value.recordingId !== recording.id || !recordingValidation.value.results.length) {
    await executeSelectedRecordingValidation(recording);
  }
  if (!sessionGuard.isCurrent()) return;
  const validation = recordingValidation.value;
  const videoUrl = validation.validationVideoUrl || '';
  revokeRecordingVideoUrl();
  recordingVideoPlayback.value = {
    recordingId: recording.id,
    playing: true,
    startedAt: new Date().toLocaleTimeString('zh-CN', { hour12: false }),
    videoUrl: validation.validationVideoUrl || '',
    fallback: !videoUrl,
    frames: [],
    videoPath: validation.validationVideoPath || ''
  };
  if (!videoUrl) {
    detailActionMessage.value = '真实回放视频未生成，请重新执行验证并查看执行日志。';
    return;
  }
  detailActionMessage.value = '正在回放 Playwright 浏览器执行验证视频，请在右侧视频区域查看真实页面操作过程。';
  await nextTick();
  if (recordingVideoElement.value && videoUrl) {
    recordingVideoElement.value.load();
    const playPromise = recordingVideoElement.value.play();
    if (playPromise && typeof playPromise.catch === 'function') {
      playPromise.catch(() => {
        sessionGuard.commit(() => {
          recordingVideoPlayback.value = {
            ...recordingVideoPlayback.value,
            fallback: true
          };
        });
      });
    }
  }
}

function stopSelectedRecordingVideo() {
  if (recordingVideoElement.value) {
    recordingVideoElement.value.pause();
  }
  revokeRecordingVideoUrl();
  recordingVideoPlayback.value = {
    ...recordingVideoPlayback.value,
    playing: false,
    videoUrl: '',
    fallback: false
  };
}

async function copySelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const session = await copyRecording(recording.id);
    if (!sessionGuard.commit(() => {
      applySessionUpdate(session);
    })) return;
    await loadRecordingCenter();
    sessionGuard.commit(() => {
      const copied = recordingCenter.value.recordings.find((item) => item.id === session.id) || session;
      openRecordingDetailPage(copied, 'copy');
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '复制录制失败。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

async function deleteSelectedRecording(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  recordingBusy.value = true;
  recordingError.value = '';
  try {
    const center = await deleteRecording(recording.id);
    sessionGuard.commit(() => {
      applyCenterUpdate(center);
      if (activePage.value === 'recordingDetail') {
        backToRecordingList();
      }
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    recordingError.value = error.message || '删除录制失败。';
  } finally {
    sessionGuard.commit(() => {
      recordingBusy.value = false;
    });
  }
}

function saveDetailDraft() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!selectedRecording.value) {
    return;
  }
  const updated = {
    ...selectedRecording.value,
    recordingName: detailDraft.value.recordingName.trim() || selectedRecording.value.recordingName,
    startUrl: detailDraft.value.startUrl.trim() || selectedRecording.value.startUrl,
    rawRecordingDraft: detailDraft.value.rawRecordingDraft,
    updatedAt: formatLocalTime()
  };
  applySessionUpdate(updated);
  recordingDetailMode.value = 'view';
  detailActionMessage.value = '原始录制稿已保存到当前列表。';
}

function openScriptAssistantModal(recording) {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!recording) {
    return;
  }
  selectRecording(recording);
  syncDetailDraft(recording);
  scriptAssistantDraft.value = {
    recordingId: recording.id,
    recordingName: recording.recordingName || '',
    instruction: '',
    originalScript: recording.rawRecordingDraft || '',
    patchedScript: recording.rawRecordingDraft || '',
    diffText: '',
    messages: [],
    status: 'idle',
    riskTips: [],
    screenshotName: '',
    screenshotSize: '',
    assertionScopeExpanded: false,
    previewMode: 'diff',
    applied: false
  };
  showScriptAssistantModal.value = true;
}

function closeScriptAssistantModal() {
  showScriptAssistantModal.value = false;
}

function triggerScriptAssistantScreenshotPicker() {
  scriptAssistantScreenshotInput.value?.click();
}

async function handleScriptAssistantScreenshotFile(event) {
  const file = event.target.files?.[0];
  if (!file) {
    return;
  }
  scriptAssistantDraft.value.screenshotName = file.name;
  scriptAssistantDraft.value.screenshotSize = formatImportFileSize(file.size);
  scriptAssistantDraft.value.status = 'screenshot_attached';
  scriptAssistantDraft.value.riskTips = [
    `已添加截图 ${file.name}，发送时会把截图上下文合并到修改要求中。`
  ];
  event.target.value = '';
}

function appendScriptAssistantInstruction(text) {
  const current = (scriptAssistantDraft.value.instruction || '').trim();
  if (current.includes(text)) {
    return;
  }
  scriptAssistantDraft.value.instruction = current ? `${current}\n${text}` : text;
}

function extendScriptAssistantAssertionScope() {
  const scopeText = '请扩展当前断言范围：补充页面标题、关键按钮/链接可见性、业务成功文案、URL 或关键区域文本断言，并优先使用稳定的 role、label、placeholder 或 test id 定位。';
  appendScriptAssistantInstruction(scopeText);
  scriptAssistantDraft.value.assertionScopeExpanded = true;
  scriptAssistantDraft.value.status = 'assertion_scope_expanded';
  scriptAssistantDraft.value.riskTips = ['已把断言扩展建议加入修改要求，点击发送后生成脚本修改。'];
}

function scriptAssistantInstructionForRequest() {
  const parts = [(scriptAssistantDraft.value.instruction || '').trim()];
  if (scriptAssistantDraft.value.screenshotName) {
    parts.push(`截图上下文：已附加 ${scriptAssistantDraft.value.screenshotName}（${scriptAssistantDraft.value.screenshotSize || '未知大小'}），请结合截图中的可见文本、异常区域和稳定定位点优化脚本。`);
  }
  return parts.filter(Boolean).join('\n');
}

function appendScriptAssistantChatMessage(role, title, content, state = 'ready') {
  const message = {
    id: `assistant-message-${Date.now()}-${scriptAssistantDraft.value.messages.length}`,
    role,
    title,
    content,
    state
  };
  scriptAssistantDraft.value.messages.push(message);
  return message;
}

async function sendScriptAssistantInstruction() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  const sessionGuard = createApiSessionGuard();
  const instruction = scriptAssistantInstructionForRequest();
  if (!instruction) {
    scriptAssistantDraft.value.riskTips = ['请先描述需要补充的等待、断言或定位器。'];
    return;
  }

  const userInstruction = scriptAssistantDraft.value.instruction.trim() || '请结合已添加的截图优化当前脚本。';
  appendScriptAssistantChatMessage('user', '修改要求', userInstruction);
  scriptAssistantDraft.value.instruction = '';
  scriptAssistantDraft.value.status = 'thinking';
  const thinkingMessage = appendScriptAssistantChatMessage(
    'assistant',
    '正在思考并修改脚本',
    '正在结合原始录制稿、你的要求和当前上下文生成可编辑脚本。',
    'thinking'
  );
  try {
    const suggestion = await suggestScriptAssistantPatch(scriptAssistantDraft.value.recordingId, {
      instruction,
      originalScript: scriptAssistantDraft.value.originalScript,
      useSystemConfig: true
    });
    if (!sessionGuard.commit(() => {
      scriptAssistantDraft.value.patchedScript = suggestion.patchedScript || scriptAssistantDraft.value.originalScript;
      scriptAssistantDraft.value.diffText = suggestion.diffText || '';
      scriptAssistantDraft.value.riskTips = suggestion.riskTips || [];
      scriptAssistantDraft.value.status = suggestion.status || 'suggested';
    })) return;
    if (scriptAssistantDraft.value.patchedScript === scriptAssistantDraft.value.originalScript) {
      thinkingMessage.title = 'AI 未生成新的脚本修改';
      thinkingMessage.content = '模型返回的脚本与原稿一致。请补充更具体的修改要求后再次发送。';
      thinkingMessage.state = 'unchanged';
    } else {
      thinkingMessage.title = 'AI 已更新右侧脚本';
      thinkingMessage.content = '右侧预览是模型接口返回的完整 Python 脚本。确认后才会应用到原始录制稿。';
      thinkingMessage.state = 'updated';
    }
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scriptAssistantDraft.value.patchedScript = scriptAssistantDraft.value.originalScript;
    scriptAssistantDraft.value.diffText = '';
    scriptAssistantDraft.value.riskTips = [error.message || 'AI script assistant service unavailable.'];
    scriptAssistantDraft.value.status = 'error';
    thinkingMessage.title = 'AI 未生成脚本修改';
    thinkingMessage.content = '模型接口请求失败，右侧保留原始录制稿；请检查 AI 配置后重试。';
    thinkingMessage.state = 'error';
  }
  sessionGuard.commit(() => {
    scriptAssistantDraft.value.applied = false;
  });
}

async function copyScriptAssistantPatch() {
  if (navigator?.clipboard?.writeText) {
    await navigator.clipboard.writeText(scriptAssistantDraft.value.patchedScript || '');
  }
}

async function applyScriptAssistantPatch() {
  if (!canManageRecording.value) return denyUnauthorizedAction();
  if (!selectedRecording.value) {
    return;
  }
  const sessionGuard = createApiSessionGuard();
  const recordingId = selectedRecording.value.id;
  const patchedScript = scriptAssistantDraft.value.patchedScript || '';
  try {
    const updated = await applyScriptAssistantPatchApi(recordingId, { patchedScript });
    sessionGuard.commit(() => {
      applySessionUpdate(updated);
      detailDraft.value.rawRecordingDraft = updated.rawRecordingDraft || patchedScript;
      rawDraftExpanded.value = true;
      recordingDetailMode.value = 'view';
      scriptAssistantDraft.value.applied = true;
      detailActionMessage.value = 'AI 脚本助手修改已应用到原始录制稿。';
    });
  } catch (error) {
    if (sessionGuard.shouldIgnore(error)) return;
    scriptAssistantDraft.value.riskTips = [error.message || 'Script assistant changes could not be applied.'];
    scriptAssistantDraft.value.status = 'apply_error';
    return;
  }
}

function editRawDraft() {
  openScriptAssistantModal(selectedRecording.value);
}

function runRecordingAction(recording, action) {
  if (!canRunRecordingAction(action)) return denyUnauthorizedAction();
  if (action === 'view') {
    expandedRecordingActionId.value = '';
    openRecordingDetailPage(recording, 'view');
    return;
  }
  if (action === 'start' || action === 'retry') {
    expandedRecordingActionId.value = '';
    startSelectedRecording(recording);
    return;
  }
  if (action === 'stop') {
    expandedRecordingActionId.value = '';
    stopSelectedRecording(recording);
    return;
  }
  if (action === 'review') {
    expandedRecordingActionId.value = '';
    openRecordingDetailPage(recording, 'view');
    detailActionMessage.value = '请审核录制步骤、原始稿和回放结果，确认后可转为 DSL。';
    return;
  }
  if (action === 'convert' && recording.status === 'script_review' && !recording.scriptConfirmed) {
    expandedRecordingActionId.value = '';
    openRecordingDetailPage(recording, 'view');
    detailActionMessage.value = SCRIPT_CONFIRM_REQUIRED_NOTICE;
    return;
  }
  if (action === 'convert') {
    expandedRecordingActionId.value = '';
    convertSelectedRecording(recording);
    return;
  }
  if (action === 'diagnose') {
    expandedRecordingActionId.value = '';
    openRecordingDetailPage(recording, 'view');
    detailActionMessage.value = recording.failureReason || '请查看失败步骤和回放输出后重试。';
    return;
  }
  if (action === 'more') {
    toggleRecordingMoreActions(recording);
    return;
  }
  if (action === 'edit') {
    expandedRecordingActionId.value = '';
    openScriptAssistantModal(recording);
    return;
  }
  if (action === 'copy') {
    expandedRecordingActionId.value = '';
    copySelectedRecording(recording);
    return;
  }
  if (action === 'delete') {
    expandedRecordingActionId.value = '';
    deleteSelectedRecording(recording);
  }
}

onMounted(() => {
  setUnauthorizedHandler(handleUnauthorized);
  setForbiddenHandler(handleForbidden);
  bootstrapApplication();
});

onBeforeUnmount(() => {
  scenarioCommandObserver?.disconnect();
  setUnauthorizedHandler(null);
  setForbiddenHandler(null);
  revokeRecordingVideoUrl();
});
</script>

<template>
  <main v-if="authenticationState === 'checking'" class="login-page">
    <div class="notice">正在检查登录状态...</div>
  </main>

  <div v-else-if="authenticationState === 'anonymous'" class="anonymous-shell">
    <div v-if="authenticationMessage" class="notice warn" role="alert">{{ authenticationMessage }}</div>
    <LoginPage
      @authenticated="handleAuthenticated"
    />
  </div>

  <div v-else class="app-shell">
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
          v-for="item in visibleNavItems"
          :key="item.key"
          :class="{ active: activePage === item.key }"
          type="button"
          @click="switchPage(item.key)"
        >
          <span class="nav-icon" aria-hidden="true">{{ item.icon }}</span>
          <span class="nav-label">{{ item.label }}</span>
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
          <div class="user-chip">
            <span class="avatar">{{ currentUserInitial }}</span>
            <span :title="currentUser?.username" style="max-width: 180px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">{{ currentUser?.username }}</span>
          </div>
          <button class="btn" type="button" @click="handleLogout">退出登录</button>
        </div>
      </header>

      <section class="content">
        <div v-if="authorizationMessage" class="notice bad" role="alert">{{ authorizationMessage }}</div>
        <div v-if="loading" class="notice">正在加载工作台数据...</div>
        <div v-else-if="summary.fromFallback" class="notice warn">后端暂未连接，当前显示本地种子数据。</div>

        <section v-if="activePage === 'dashboard'" class="dashboard">
          <div class="grid cols-4">
            <article v-for="metric in dashboardMetrics" :key="metric.label" class="metric" :class="metric.tone">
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

        <section v-else-if="activePage === 'dsl'" class="dsl-designer-page">
          <div v-if="dslLoading" class="notice">正在加载 DSL 脚本...</div>
          <div v-if="dslError" class="notice bad">{{ dslError }}</div>
          <div v-if="dslMessage" class="notice">{{ dslMessage }}</div>

          <div class="dsl-topbar panel">
            <div>
              <h2>{{ selectedDslScript?.name || 'DSL 脚本' }}</h2>
              <p>
                {{ selectedDslScript?.sourceType || '-' }} / {{ selectedDslScript?.currentVersion || '草稿' }} /
                {{ selectedDslScript?.updatedAt || '-' }}
              </p>
            </div>
            <div class="toolbar">
              <button class="btn" type="button" :disabled="dslBusy || !selectedDslScript" @click="formatSelectedDsl">格式化</button>
              <button class="btn" type="button" :disabled="dslBusy || !selectedDslScript" @click="validateSelectedDsl">校验</button>
              <button class="btn" type="button" :disabled="dslBusy || !selectedDslScript" @click="debugSelectedDsl">调试</button>
              <button class="btn primary" type="button" :disabled="dslBusy || !selectedDslScript" @click="saveSelectedDsl">保存</button>
              <button class="btn" type="button" :disabled="dslBusy || !selectedDslScript" @click="publishSelectedDsl">发布</button>
              <button class="btn" type="button" :disabled="dslBusy || !selectedDslScript" @click="openDslVersions">版本</button>
            </div>
          </div>

          <div class="dsl-workbench">
            <aside class="panel dsl-left-panel">
              <div class="panel-head compact">
                <div>
                  <h2>脚本资产</h2>
                  <p>录制和 AI 生成的 DSL 草稿</p>
                </div>
              </div>
              <div class="dsl-script-list">
                <button
                  v-for="script in dslDesigner.scripts"
                  :key="script.id"
                  class="dsl-script-card"
                  :class="{ active: selectedDslScript?.id === script.id }"
                  type="button"
                  @click="selectDslScript(script)"
                >
                  <strong>{{ script.name }}</strong>
                  <span>{{ script.id }} / {{ script.stepCount || 0 }} steps</span>
                  <small>{{ script.currentVersion || statusLabel(script.status) }}</small>
                </button>
              </div>

              <div class="dsl-component-library">
                <div
                  v-for="group in dslDesigner.componentLibrary"
                  :key="group.group"
                  class="component-group"
                >
                  <h3>{{ group.title }}</h3>
                  <button
                    v-for="item in group.items"
                    :key="item.action"
                    class="component-chip"
                    type="button"
                    @click="appendDslSnippet(item.snippet)"
                  >
                    <span>{{ item.action.slice(0, 1).toUpperCase() }}</span>
                    {{ item.action }}
                  </button>
                </div>
              </div>
            </aside>

            <section class="dsl-editor">
              <div class="panel-head compact">
                <div>
                  <h2>编辑器</h2>
                  <p>支持 JSON / YAML 草稿维护、校验和调试</p>
                </div>
                <div class="segmented">
                  <button
                    type="button"
                    :class="{ active: dslEditorDraft.format === 'json' }"
                    @click="switchDslFormat('json')"
                  >
                    JSON
                  </button>
                  <button
                    type="button"
                    :class="{ active: dslEditorDraft.format === 'yaml' }"
                    @click="switchDslFormat('yaml')"
                  >
                    YAML
                  </button>
                </div>
              </div>
              <div class="dsl-editor-body">
                <div class="editor-lines">
                  <span v-for="line in dslEditorLines" :key="line">{{ line }}</span>
                </div>
                <textarea
                  v-model="dslEditorDraft.content"
                  class="dsl-code-input"
                  spellcheck="false"
                ></textarea>
              </div>
              <div class="dsl-result-strip">
                <span class="status" :class="selectedDslScript?.validationStatus === 'passed' ? 'ok' : selectedDslScript?.validationStatus === 'failed' ? 'bad' : 'warn'">
                  校验：{{ selectedDslScript?.validationStatus || '未校验' }}
                </span>
                <span class="status" :class="selectedDslScript?.debugStatus === 'passed' ? 'ok' : 'gray'">
                  调试：{{ selectedDslScript?.debugStatus || '未调试' }}
                </span>
                <span class="status gray">{{ selectedDslScript?.stepCount || 0 }} steps</span>
              </div>
              <div v-if="dslValidationErrors.length" class="dsl-errors">
                <strong>错误列表</strong>
                <span v-for="error in dslValidationErrors" :key="error">{{ error }}</span>
              </div>
            </section>

            <aside class="dsl-side-panel">
              <div class="panel-head compact">
                <div>
                  <h2>变量与脚本信息</h2>
                  <p>可直接在 DSL 中引用</p>
                </div>
              </div>
              <div class="side-list">
                <div v-for="variable in dslDesigner.variables" :key="variable.name" class="kv">
                  <span>{{ variable.name }}</span>
                  <b>{{ variable.type }}</b>
                </div>
              </div>
              <h3 class="side-title">数据集</h3>
              <div class="side-list">
                <div v-for="dataset in dslDesigner.datasets" :key="dataset.name" class="kv">
                  <span>{{ dataset.name }}</span>
                  <b>{{ dataset.rowCount }} 行</b>
                </div>
              </div>
              <h3 class="side-title">断言</h3>
              <div class="side-list">
                <div v-for="assertion in dslDesigner.assertions" :key="assertion.name" class="kv">
                  <span>{{ assertion.name }}</span>
                  <b>{{ assertion.type }}</b>
                </div>
              </div>
              <h3 class="side-title">脚本信息</h3>
              <div class="side-list">
                <div class="kv"><span>所有人</span><b>{{ selectedDslScript?.owner || '-' }}</b></div>
                <div class="kv"><span>关联场景</span><b>{{ selectedDslScript?.linkedScenarioCount || 0 }}</b></div>
                <div class="kv"><span>当前版本</span><b>{{ selectedDslScript?.currentVersion || '未发布' }}</b></div>
              </div>
            </aside>
          </div>

          <section v-if="dslDebugDrawerOpen" class="panel dsl-debug-drawer">
            <div class="panel-head compact">
              <div>
                <h2>调试结果</h2>
                <p>沙箱执行日志、截图和 DOM 快照</p>
              </div>
              <button class="btn" type="button" @click="dslDebugDrawerOpen = false">收起</button>
            </div>
            <div class="debug-grid">
              <pre class="code-block">{{ dslDebugLogs.join('\n') || '暂无调试日志' }}</pre>
              <div class="side-list">
                <div class="kv"><span>截图</span><b>{{ dslEvidence.screenshots?.length || 0 }}</b></div>
                <div class="kv"><span>DOM 快照</span><b>{{ dslEvidence.domSnapshots?.length || 0 }}</b></div>
                <div class="kv"><span>完整视频</span><b>{{ dslEvidence.fullVideo ? '已开启' : '未开启' }}</b></div>
              </div>
            </div>
          </section>
        </section>

        <div
          v-else-if="activePage === 'scenario'"
          ref="scenarioWorkspace"
          class="scenario-permission-boundary"
          @click.capture="guardScenarioWorkspaceCommand"
          @submit.capture="guardScenarioWorkspaceCommand"
          @pointerdown.capture="guardScenarioWorkspacePointerMutation"
          @dragstart.capture="guardScenarioWorkspaceMutation"
          @drop.capture="guardScenarioWorkspaceMutation"
        >
          <ScenarioDesigner
            :can-manage="canManageScenario"
            :can-manage-data="canManageData"
            :can-read-data="canReadData"
            :can-run="canRunScenario"
            @open-data-management="openScenarioAuthManagement"
            @open-recording="switchPage('recording')"
          />
        </div>

        <section v-else-if="activePage === 'scenarioLegacy'" class="scenario-designer-page">
          <div v-if="scenarioDesigner.fromFallback" class="notice warn">场景服务暂未连接，当前显示本地场景种子数据。</div>
          <div v-if="scenarioLoading" class="notice">正在加载场景编排...</div>
          <div v-if="scenarioError" class="notice bad">{{ scenarioError }}</div>
          <div v-if="scenarioMessage" class="notice">
            {{ scenarioMessage }}
            <button
              v-if="selectedScenario?.executionTaskId"
              class="link inline-link"
              type="button"
              @click="switchPage('execution')"
            >
              查看执行中心
            </button>
          </div>

          <div class="grid cols-4">
            <article
              v-for="metric in scenarioDesigner.metrics"
              :key="metric.label"
              class="metric"
              :class="metric.tone"
            >
              <span>{{ metric.label }}</span>
              <strong>{{ metric.value }}</strong>
              <small>{{ metric.detail }}</small>
            </article>
          </div>

          <div class="scenario-topbar panel">
            <div>
              <h2>{{ selectedScenario?.name || '场景编排' }}</h2>
              <p>
                {{ selectedScenario?.envId || '-' }} /
                {{ scenarioStatusText(selectedScenario?.status) }} /
                {{ selectedScenario?.currentVersion || '草稿' }}
              </p>
            </div>
            <div class="toolbar">
              <button class="btn" type="button" :disabled="scenarioBusy" @click="createScenarioDraft">新建场景</button>
              <button class="btn primary" type="button" :disabled="scenarioBusy || !selectedScenario" @click="saveSelectedScenario">保存</button>
              <button class="btn" type="button" :disabled="scenarioBusy || !selectedScenario" @click="validateSelectedScenario">校验</button>
              <button class="btn" type="button" :disabled="scenarioBusy || !selectedScenario" @click="runSelectedScenario">运行</button>
              <button class="btn" type="button" :disabled="scenarioBusy || !selectedScenario" @click="publishSelectedScenario">发布</button>
              <button class="btn" type="button" :disabled="scenarioBusy || !selectedScenario" @click="openScenarioVersions">版本</button>
            </div>
          </div>

          <div class="scenario-workbench">
            <aside class="scenario-left-panel panel">
              <div class="panel-head compact">
                <div>
                  <h2>场景资产</h2>
                  <p>选择要维护的编排资产</p>
                </div>
              </div>
              <div class="scenario-list">
                <button
                  v-for="scenario in scenarioDesigner.scenarios"
                  :key="scenario.id"
                  class="scenario-card"
                  :class="{ active: selectedScenario?.id === scenario.id }"
                  type="button"
                  @click="selectScenario(scenario)"
                >
                  <strong>{{ scenario.name }}</strong>
                  <span>{{ scenario.id }} / {{ scenario.currentVersion || '草稿' }}</span>
                  <small>{{ scenarioStatusText(scenario.status) }} · {{ scenarioValidationText(scenario.validationStatus) }}</small>
                </button>
              </div>

              <div class="scenario-node-library">
                <h3>节点库</h3>
                <button
                  v-for="item in scenarioDesigner.nodeLibrary"
                  :key="item.type"
                  class="scenario-library-item"
                  type="button"
                  draggable="true"
                  @dragstart="startDraggingScenarioNode(item)"
                  @click="addScenarioNode(item)"
                >
                  <span>{{ item.icon }}</span>
                  <strong>{{ item.label }}</strong>
                  <small>{{ item.description }}</small>
                </button>
              </div>
            </aside>

            <section class="scenario-canvas-shell panel">
              <div class="panel-head compact">
                <div>
                  <h2>流程画布</h2>
                  <p>节点可从左侧拖入，连线条件在右侧维护</p>
                </div>
                <div class="toolbar">
                  <span class="status" :class="selectedScenario?.validationStatus === 'passed' ? 'ok' : selectedScenario?.validationStatus === 'failed' ? 'bad' : 'warn'">
                    校验：{{ scenarioValidationText(selectedScenario?.validationStatus) }}
                  </span>
                  <span class="status gray">{{ scenarioNodes.length }} 节点</span>
                  <span class="status gray">{{ scenarioEdges.length }} 连线</span>
                </div>
              </div>

              <div class="scenario-canvas" @dragover.prevent @drop="dropScenarioNode">
                <div
                  class="scenario-canvas-stage"
                  :style="{ transform: `scale(${scenarioZoom / 100})` }"
                >
                  <button
                    v-for="edge in scenarioEdges"
                    :key="edge.id"
                    class="scenario-edge"
                    :class="{ active: selectedScenarioEdge?.id === edge.id, warn: edge.status === 'warn', bad: edge.status === 'bad' }"
                    type="button"
                    :style="scenarioEdgeStyle(edge)"
                    @click.stop="selectScenarioEdge(edge)"
                  ></button>
                  <button
                    v-for="edge in scenarioEdges"
                    :key="edge.id + '-label'"
                    class="scenario-edge-label"
                    type="button"
                    :style="scenarioEdgeLabelStyle(edge)"
                    @click.stop="selectScenarioEdge(edge)"
                  >
                    {{ edge.label || '连线' }}
                  </button>
                  <button
                    v-for="node in scenarioNodes"
                    :key="node.id"
                    class="scenario-node"
                    :class="[node.type, node.status, { selected: selectedScenarioNode?.id === node.id }]"
                    type="button"
                    :style="scenarioNodeStyle(node)"
                    @click.stop="selectScenarioNode(node)"
                  >
                    <span>{{ scenarioNodeTypeLabel(node.type) }}</span>
                    <strong>{{ node.name }}</strong>
                    <small>{{ node.description || node.config?.dslScriptId || '未配置' }}</small>
                  </button>
                </div>

                <div class="scenario-minimap">
                  <span
                    v-for="node in scenarioMiniMapNodes"
                    :key="node.id"
                    :class="node.type"
                    :style="node.miniStyle"
                  ></span>
                </div>

                <div class="scenario-zoom-controls">
                  <button class="icon-btn" title="缩小" type="button" @click="adjustScenarioZoom(-10)">-</button>
                  <button class="btn" type="button" @click="scenarioZoom = 100">{{ scenarioZoom }}%</button>
                  <button class="icon-btn" title="放大" type="button" @click="adjustScenarioZoom(10)">+</button>
                </div>
              </div>

              <div class="scenario-result-strip">
                <span class="status" :class="selectedScenario?.validationStatus === 'passed' ? 'ok' : selectedScenario?.validationStatus === 'failed' ? 'bad' : 'warn'">
                  {{ selectedScenario?.validationSummary || '尚未校验' }}
                </span>
                <span v-if="selectedScenario?.executionTaskId" class="status run">
                  {{ selectedScenario.executionTaskId }}
                </span>
                <span v-if="selectedScenario?.publishStatus" class="status ok">
                  {{ selectedScenario.publishStatus }}
                </span>
              </div>
              <div v-if="scenarioValidationErrors.length" class="scenario-errors">
                <strong>校验问题</strong>
                <span v-for="error in scenarioValidationErrors" :key="error">{{ error }}</span>
              </div>
            </section>

            <aside class="scenario-property-panel">
              <div class="panel-head compact">
                <div>
                  <h2>属性面板</h2>
                  <p>{{ selectedScenarioNode ? '节点属性 / 数据绑定' : selectedScenarioEdge ? '连线条件' : '选择节点或连线' }}</p>
                </div>
              </div>

              <div v-if="selectedScenarioNode" class="scenario-property-body">
                <label class="field">
                  <span>节点名称</span>
                  <input v-model.trim="selectedScenarioNode.name" @input="markScenarioDirty">
                </label>
                <label class="field">
                  <span>节点类型</span>
                  <input :value="scenarioNodeTypeLabel(selectedScenarioNode.type)" readonly>
                </label>
                <label v-if="selectedScenarioNode.type === 'dsl'" class="field">
                  <span>关联 DSL</span>
                  <select v-model="selectedScenarioNode.config.dslScriptId" @change="markScenarioDirty">
                    <option
                      v-for="script in scenarioDesigner.availableDslScripts"
                      :key="script.id"
                      :value="script.id"
                    >
                      {{ script.name }} / {{ script.currentVersion }}
                    </option>
                  </select>
                </label>
                <div v-if="selectedScenarioNode.type === 'dsl'" class="grid cols-2 tight">
                  <label class="field">
                    <span>超时秒数</span>
                    <input v-model.number="selectedScenarioNode.config.timeoutSeconds" min="1" type="number" @input="markScenarioDirty">
                  </label>
                  <label class="field">
                    <span>失败重试</span>
                    <input v-model.number="selectedScenarioNode.config.retryCount" min="0" type="number" @input="markScenarioDirty">
                  </label>
                </div>
                <label v-if="selectedScenarioNode.type === 'condition'" class="field">
                  <span>条件表达式</span>
                  <input v-model.trim="selectedScenarioNode.config.expression" @input="markScenarioDirty">
                </label>
                <label v-if="selectedScenarioNode.type === 'condition'" class="field">
                  <span>数据绑定</span>
                  <input v-model.trim="selectedScenarioNode.config.dataBinding" @input="markScenarioDirty">
                </label>
                <label v-if="selectedScenarioNode.type === 'loop'" class="field">
                  <span>循环数据集</span>
                  <input v-model.trim="selectedScenarioNode.config.datasetId" @input="markScenarioDirty">
                </label>
                <label v-if="selectedScenarioNode.type === 'parallel'" class="field">
                  <span>并发数</span>
                  <input v-model.number="selectedScenarioNode.config.concurrency" min="1" type="number" @input="markScenarioDirty">
                </label>
                <label v-if="selectedScenarioNode.type === 'assertion'" class="field">
                  <span>断言名称</span>
                  <input v-model.trim="selectedScenarioNode.config.assertionName" @input="markScenarioDirty">
                </label>
                <div class="side-list">
                  <label class="kv">
                    <span>启用截图</span>
                    <input v-model="selectedScenarioNode.config.screenshotEnabled" type="checkbox" @change="markScenarioDirty">
                  </label>
                  <label class="kv">
                    <span>失败继续</span>
                    <input v-model="selectedScenarioNode.config.continueOnFailure" type="checkbox" @change="markScenarioDirty">
                  </label>
                </div>
                <label class="field">
                  <span>备注</span>
                  <textarea v-model.trim="selectedScenarioNode.description" @input="markScenarioDirty"></textarea>
                </label>
                <div v-if="scenarioSelectedDsl" class="selected-dsl-info">
                  <strong>{{ scenarioSelectedDsl.name }}</strong>
                  <span>{{ scenarioSelectedDsl.stepCount }} steps / {{ scenarioSelectedDsl.status }}</span>
                </div>
                <div class="toolbar property-actions">
                  <button class="btn" type="button" @click="addScenarioEdge">新增连线</button>
                  <button class="btn" type="button" @click="removeSelectedScenarioNode">删除节点</button>
                </div>
              </div>

              <div v-else-if="selectedScenarioEdge" class="scenario-property-body">
                <label class="field">
                  <span>连线名称</span>
                  <input v-model.trim="selectedScenarioEdge.label" @input="markScenarioDirty">
                </label>
                <label class="field">
                  <span>源节点</span>
                  <select v-model="selectedScenarioEdge.sourceNodeId" @change="markScenarioDirty">
                    <option v-for="node in scenarioNodes" :key="node.id" :value="node.id">{{ node.name }}</option>
                  </select>
                </label>
                <label class="field">
                  <span>目标节点</span>
                  <select v-model="selectedScenarioEdge.targetNodeId" @change="markScenarioDirty">
                    <option v-for="node in scenarioNodes" :key="node.id" :value="node.id">{{ node.name }}</option>
                  </select>
                </label>
                <label class="field">
                  <span>条件表达式</span>
                  <input v-model.trim="selectedScenarioEdge.conditionExpression" placeholder="${login.success} == true" @input="markScenarioDirty">
                </label>
                <button class="btn" type="button" @click="removeScenarioEdge(selectedScenarioEdge)">删除连线</button>
              </div>

              <div v-else class="empty-state">选择画布节点或连线后维护属性。</div>

              <div class="scenario-edge-list">
                <h3>连线条件</h3>
                <button
                  v-for="edge in scenarioEdges"
                  :key="edge.id"
                  class="edge-row"
                  :class="{ active: selectedScenarioEdge?.id === edge.id }"
                  type="button"
                  @click="selectScenarioEdge(edge)"
                >
                  <strong>{{ edge.label || edge.id }}</strong>
                  <span>{{ edge.sourceNodeId }} → {{ edge.targetNodeId }}</span>
                  <small>{{ edge.conditionExpression || '无条件' }}</small>
                </button>
              </div>
            </aside>
          </div>
        </section>

        <section v-else-if="activePage === 'recording'" class="recording-page">
          <div v-if="recordingCenter.fromFallback" class="notice warn">录制服务暂未连接，当前显示本地录制种子数据。</div>
          <div v-if="recordingError" class="notice bad">{{ recordingError }}</div>
          <div v-if="nativeCodegenLaunch" class="notice notice-action">
            <span>已准备好本机 Playwright codegen 录制窗口；如未自动弹出，请手动打开。</span>
            <button class="btn" type="button" :disabled="!canManageRecording" @click="openNativeCodegenLaunch">打开录制窗口</button>
          </div>

          <section class="panel">
            <div class="panel-head">
              <div>
                <h2>录制列表</h2>
                <p>手动操作录制和 AI 录制均在此沉淀，可回放、转换或复用</p>
              </div>
              <div class="toolbar recording-toolbar">
                <label class="search recording-search" aria-label="搜索录制">
                  <span aria-hidden="true">⌕</span>
                  <input v-model="recordingSearch" placeholder="搜索录制名称或应用" @input="resetRecordingPage">
                </label>
                <button class="btn" type="button" :disabled="!canManageRecording" @click="openImportModal">导入录制</button>
                <button class="btn" type="button" :disabled="!canManageRecording" @click="openAiModal">AI 录制</button>
                <button class="btn primary" type="button" :disabled="!canManageRecording" @click="openManualModal">手动操作录制</button>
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
                    v-for="recording in paginatedRecordings"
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
                    <td><span class="status" :class="recording.statusTone">{{ recordingStatusLabel(recording) }}</span></td>
                    <td>{{ recording.stepCount }}</td>
                    <td>{{ recording.createdAt }}</td>
                    <td>
                      <button
                        v-if="recording.dslScriptId"
                        class="link"
                        type="button"
                        @click="openRecordingDsl(recording)"
                      >
                        {{ recordingArtifactLabel(recording) }}
                      </button>
                      <span v-else-if="recording.sourceFileName">{{ recording.sourceFileName }}</span>
                      <span v-else>待生成</span>
                    </td>
                    <td>
                      <div class="row-actions">
                        <button
                          v-for="action in availableRecordingActions(recording)"
                          :key="action"
                          class="link"
                          type="button"
                          :disabled="recordingBusy || !canRunRecordingAction(action)"
                          :aria-expanded="action === 'more' ? expandedRecordingActionId === recording.id : undefined"
                          @click="runRecordingAction(recording, action)"
                        >
                          {{ actionLabel(action) }}
                        </button>
                        <div v-if="expandedRecordingActionId === recording.id" class="more-actions">
                          <button
                            v-for="moreAction in availableRecordingMoreActions(recording)"
                            :key="moreAction"
                            class="link"
                            type="button"
                            :disabled="recordingBusy || !canRunRecordingAction(moreAction)"
                            @click="runRecordingAction(recording, moreAction)"
                          >
                            {{ actionLabel(moreAction) }}
                          </button>
                        </div>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
              <div v-if="filteredRecordings.length" class="pagination-bar">
                <div class="pagination-meta">
                  <strong>共 {{ recordingPagination.total }} 条</strong>
                  <span>
                    第 {{ recordingPagination.startIndex + 1 }}-{{ recordingPagination.endIndex }} 条
                  </span>
                </div>
                <label class="page-size">
                  <span>每页</span>
                  <select v-model.number="recordingPageSize" @change="resetRecordingPage">
                    <option :value="5">5 条</option>
                    <option :value="10">10 条</option>
                    <option :value="20">20 条</option>
                  </select>
                </label>
                <div class="pagination-controls">
                  <button
                    class="page-btn"
                    type="button"
                    :disabled="recordingPagination.currentPage <= 1"
                    @click="setRecordingPage(recordingPagination.currentPage - 1)"
                  >
                    上一页
                  </button>
                  <button
                    v-for="page in recordingPaginationPages"
                    :key="page"
                    class="page-btn"
                    :class="{ active: page === recordingPagination.currentPage }"
                    type="button"
                    @click="setRecordingPage(page)"
                  >
                    {{ page }}
                  </button>
                  <button
                    class="page-btn"
                    type="button"
                    :disabled="recordingPagination.currentPage >= recordingPagination.totalPages"
                    @click="setRecordingPage(recordingPagination.currentPage + 1)"
                  >
                    下一页
                  </button>
                </div>
              </div>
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
              <button class="btn primary" type="button" :disabled="!canManageRecording" @click="openAiModal">新建 AI 录制</button>
            </div>
            <div class="panel-body ai-workspace">
              <div v-if="latestAiTask" class="notice">
                AI 录制 {{ latestAiTask.aiTaskId }} 已发布，生成 {{ latestAiTask.dslScriptId }}，测试点 {{ latestAiTask.testPointCount }} 条。
              </div>
              <div class="grid cols-4">
                <div class="step-row"><span class="step-no">1</span><div><strong>元素摸底</strong><span>扫描按钮、输入框、表格、弹窗和候选 selector。</span></div><span class="status ok">{{ latestAiTask ? `${latestAiTask.elementCount} 个` : '就绪' }}</span></div>
                <div class="step-row"><span class="step-no">2</span><div><strong>测试点设计</strong><span>覆盖正向、异常、边界、权限、空状态和错误态。</span></div><span class="status ok">{{ latestAiTask ? `${latestAiTask.testPointCount} 条` : '就绪' }}</span></div>
                <div class="step-row"><span class="step-no">3</span><div><strong>草稿生成</strong><span>生成 JSON / YAML DSL 草稿，保留关键截图和 DOM 快照。</span></div><span class="status" :class="latestAiTask ? 'ok' : 'warn'">{{ latestAiTask?.dslScriptId || '待生成' }}</span></div>
                <div class="step-row"><span class="step-no">4</span><div><strong>人工审核</strong><span>审核测试点、断言、selector 和发布风险。</span></div><span class="status" :class="latestAiTask ? 'ok' : 'warn'">{{ latestAiTask?.scriptReviewStatus || '待审核' }}</span></div>
              </div>
            </div>
          </section>
        </section>

        <section v-else-if="activePage === 'data'" class="data-management-page">
          <div v-if="dataCenter.fromFallback" class="notice warn">数据服务暂未连接，当前显示本地种子数据。</div>
          <div v-if="dataError" class="notice bad">{{ dataError }}</div>
          <div v-if="dataMessage" class="notice">{{ dataMessage }}</div>

          <section class="panel data-center-shell">
            <div class="panel-head">
              <div>
                <h2>{{ activeDataTabConfig?.label || '数据管理' }}</h2>
                <p>{{ activeDataTabConfig?.description || '维护测试数据资产' }}</p>
              </div>
              <div v-if="activeDataTab !== 'scriptVariables'" class="data-toolbar">
                <label class="search" aria-label="搜索数据">
                  <span aria-hidden="true">⌕</span>
                  <input v-model="dataSearch" placeholder="搜索名称、路径、标签">
                </label>
                <select v-model="dataStatusFilter" class="compact-select" aria-label="状态筛选">
                  <option value="all">全部状态</option>
                  <option value="enabled">启用</option>
                  <option value="disabled">停用</option>
                  <option value="draft">草稿</option>
                  <option value="reviewing">待审核</option>
                  <option value="rotation_due">待轮换</option>
                  <option value="scenario">异常场景</option>
                  <option value="capturing">获取中</option>
                  <option value="valid">有效</option>
                  <option value="invalid">已失效</option>
                </select>
                <button class="btn primary" type="button" :disabled="dataBusy || !canManageData" @click="openDataCreateDrawer">新增</button>
                <button
                  class="btn"
                  type="button"
                  :disabled="dataBusy || !canManageData || activeDataTab !== 'datasets'"
                  @click="switchDataTab('datasets')"
                >
                  导入
                </button>
                <button class="btn" type="button" :disabled="dataBusy" @click="exportDataCenterSnapshot">导出</button>
              </div>
            </div>

            <div class="data-tabs">
              <button
                v-for="tab in dataCenter.tabs"
                :key="tab.key"
                class="tab-btn"
                :class="{ active: activeDataTab === tab.key }"
                type="button"
                @click="switchDataTab(tab.key)"
              >
                {{ tab.label }}
              </button>
            </div>

            <div v-if="dataBusy" class="notice">正在处理数据中心请求...</div>

            <ScriptVariablesWorkspace
              v-if="activeDataTab === 'scriptVariables'"
              :can-execute="canManageData && canManageRecording"
              :can-manage="canManageData"
              :recordings="recordingCenter.recordings || []"
              :environments="dataCenter.executionEnvironments || []"
              :accounts="dataCenter.accounts || []"
              :datasets="dataCenter.datasets || []"
              :environment-variables="dataCenter.environmentVariables || []"
              @open-recording="openScriptVariableRecording"
              @execute-recording="executeScriptVariableRecording"
            />

            <div v-else-if="activeDataTab === 'applications'" class="panel-body table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>应用名称</th>
                    <th>应用标识</th>
                    <th>负责人</th>
                    <th>说明</th>
                    <th>状态</th>
                    <th>更新时间</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="application in paginatedDataItems" :key="application.id">
                    <td>{{ application.label }}</td>
                    <td><code>{{ application.value }}</code></td>
                    <td>{{ application.owner }}</td>
                    <td>{{ application.description || '-' }}</td>
                    <td><span class="status" :class="application.statusTone">{{ dataStatusText(application.status) }}</span></td>
                    <td>{{ application.updatedAt }}</td>
                    <td>
                      <div class="row-actions">
                        <button class="link" type="button" :disabled="dataBusy || !canManageData" @click="openDataEditDrawer('applications', application)">编辑</button>
                        <button class="link danger" type="button" :disabled="dataBusy || !canManageData" @click="openDataDeleteDialog('applications', application)">删除</button>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!filteredDataApplications.length" class="empty-state">没有匹配的被测应用。</div>
            </div>

            <div v-else-if="activeDataTab === 'environments'" class="panel-body table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>环境名称</th>
                    <th>环境标识</th>
                    <th>Base URL</th>
                    <th>说明</th>
                    <th>状态</th>
                    <th>更新时间</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="environment in paginatedDataItems" :key="environment.id">
                    <td>{{ environment.label }}</td>
                    <td><code>{{ environment.value }}</code></td>
                    <td>{{ environment.baseUrl || '-' }}</td>
                    <td>{{ environment.description || '-' }}</td>
                    <td><span class="status" :class="environment.statusTone">{{ dataStatusText(environment.status) }}</span></td>
                    <td>{{ environment.updatedAt }}</td>
                    <td>
                      <div class="row-actions">
                        <button class="link" type="button" :disabled="dataBusy || !canManageData" @click="openDataEditDrawer('environments', environment)">编辑</button>
                        <button class="link danger" type="button" :disabled="dataBusy || !canManageData" @click="openDataDeleteDialog('environments', environment)">删除</button>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!filteredDataExecutionEnvironments.length" class="empty-state">没有匹配的执行环境。</div>
            </div>

            <div v-else-if="activeDataTab === 'authStates'" class="panel-body table-wrap">
              <table class="data-table auth-state-table">
                <thead>
                  <tr>
                    <th>登录态名称</th>
                    <th>应用 / 环境</th>
                    <th>角色</th>
                    <th>状态</th>
                    <th>版本</th>
                    <th>最近验证</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="profile in paginatedDataItems" :key="profile.id">
                    <td>
                      <strong>{{ profile.name }}</strong>
                      <small class="table-subtext">{{ profile.loginUrl }}</small>
                      <small class="table-subtext">{{ profile.captureMode === 'script' ? `登录脚本 · ${profile.scriptFileName || '未上传'}` : '浏览器登录' }}</small>
                    </td>
                    <td>{{ profile.appName }} / {{ profile.envName }}</td>
                    <td>{{ profile.role }}</td>
                    <td><span class="status" :class="profile.statusTone">{{ dataStatusText(profile.status) }}</span></td>
                    <td>v{{ profile.version || 0 }}</td>
                    <td>{{ profile.lastValidatedAt || '-' }}</td>
                    <td>
                      <div class="row-actions auth-state-actions">
                        <button class="link" type="button" :disabled="dataBusy || !canManageData || profile.status === 'disabled'" @click="captureDataAuthState(profile)">{{ profile.captureMode === 'script' ? '执行脚本' : '获取登录态' }}</button>
                        <button class="link" type="button" :disabled="dataBusy || !canManageData || profile.status === 'disabled'" @click="validateDataAuthState(profile)">验证</button>
                        <button class="link" type="button" :disabled="dataBusy || !canManageData" @click="toggleDataAuthState(profile)">
                          {{ profile.status === 'disabled' ? '启用' : '停用' }}
                        </button>
                        <button class="link danger" type="button" :disabled="dataBusy || !canManageData" @click="openDataDeleteDialog('authStates', profile)">删除</button>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!filteredDataAuthProfiles.length" class="empty-state">暂无登录态，点击“新增”创建后再获取登录状态。</div>
            </div>

            <div v-else-if="activeDataTab === 'accounts'" class="panel-body table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>用户名</th>
                    <th>密码</th>
                    <th>角色</th>
                    <th>标签</th>
                    <th>状态</th>
                    <th>更新时间</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="account in paginatedDataItems" :key="account.id">
                    <td>{{ account.username }}</td>
                    <td>
                      <div class="sensitive-value-cell">
                        <code>{{ revealedSensitiveValue('account', account, account.passwordMasked) }}</code>
                        <button class="link" type="button" :disabled="dataBusy || !canManageData" @click="revealSensitiveValue('account', account)">
                          查看
                        </button>
                      </div>
                    </td>
                    <td>{{ account.role }}</td>
                    <td>{{ account.tags }}</td>
                    <td><span class="status" :class="account.statusTone">{{ dataStatusText(account.status) }}</span></td>
                    <td>{{ account.updatedAt }}</td>
                    <td><button class="link" type="button" :disabled="!canManageData" @click="openDataCreateDrawer">复制新增</button></td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!filteredDataAccounts.length" class="empty-state">没有匹配的账号。</div>
            </div>

            <div v-else-if="activeDataTab === 'variables'" class="panel-body table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>变量名</th>
                    <th>变量值</th>
                    <th>环境</th>
                    <th>类型</th>
                    <th>敏感</th>
                    <th>状态</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="variable in paginatedDataItems" :key="variable.id">
                    <td>{{ variable.key }}</td>
                    <td>
                      <div class="sensitive-value-cell">
                        <code>{{ variable.secret ? revealedSensitiveValue('variable', variable, variable.value) : variable.value }}</code>
                        <button
                          class="link"
                          type="button"
                          :disabled="dataBusy || !canManageData || !variable.secret"
                          @click="revealSensitiveValue('variable', variable)"
                        >
                          查看
                        </button>
                      </div>
                    </td>
                    <td>{{ environmentLabel(variable.environmentId) }}</td>
                    <td>{{ variable.type }}</td>
                    <td>{{ variable.secret ? '是' : '否' }}</td>
                    <td><span class="status" :class="variable.statusTone">{{ dataStatusText(variable.status) }}</span></td>
                    <td><button class="link" type="button" :disabled="!canManageData" @click="openDataCreateDrawer">新增同类</button></td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!filteredDataVariables.length" class="empty-state">没有匹配的环境变量。</div>
            </div>

            <div v-else-if="activeDataTab === 'datasets'" class="panel-body data-dataset-layout">
              <div class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>数据集</th>
                      <th>类型</th>
                      <th>数据条数</th>
                      <th>引用</th>
                      <th>负责人</th>
                      <th>状态</th>
                      <th>操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr
                      v-for="dataset in paginatedDataItems"
                      :key="dataset.id"
                      :class="{ selected: selectedDatasetId === dataset.id }"
                    >
                      <td>
                        <button class="table-title" type="button" @click="selectedDatasetId = dataset.id">
                          {{ dataset.name }}
                        </button>
                      </td>
                      <td>{{ dataset.type }}</td>
                      <td>{{ dataset.recordCount }}</td>
                      <td>{{ dataset.reference }}</td>
                      <td>{{ dataset.owner }}</td>
                      <td><span class="status" :class="dataset.statusTone">{{ dataStatusText(dataset.status) }}</span></td>
                      <td><button class="link" type="button" @click="selectedDatasetId = dataset.id">查看</button></td>
                    </tr>
                  </tbody>
                </table>
                <div v-if="!filteredDataDatasets.length" class="empty-state">没有匹配的数据集。</div>
              </div>

              <aside class="data-side-panel">
                <div class="side-list">
                  <div class="kv"><span>当前数据集</span><b>{{ selectedDataset?.name || '-' }}</b></div>
                  <div class="kv"><span>记录数</span><b>{{ selectedDataset?.recordCount || 0 }}</b></div>
                  <div class="kv"><span>导入状态</span><b>{{ selectedDataset?.importStatus || '待导入' }}</b></div>
                </div>
                <label class="field">
                  <span>CSV / JSON 数据</span>
                  <textarea v-model="datasetImportText" spellcheck="false"></textarea>
                </label>
                <div class="import-preview">
                  <strong>预览 {{ parsedDatasetImportRows.length }} 行</strong>
                  <pre class="code-block">{{ JSON.stringify(parsedDatasetImportRows.slice(0, 3), null, 2) }}</pre>
                </div>
                <button class="btn primary" type="button" :disabled="dataBusy || !canManageData || !selectedDataset" @click="importDatasetPreview">
                  解析预览并导入
                </button>
              </aside>
            </div>

            <div v-else-if="activeDataTab === 'mock'" class="panel-body table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>接口</th>
                    <th>方法</th>
                    <th>匹配规则</th>
                    <th>响应码</th>
                    <th>延迟</th>
                    <th>命中</th>
                    <th>状态</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="rule in paginatedDataItems" :key="rule.id">
                    <td>{{ rule.path }}</td>
                    <td><span class="status gray">{{ rule.method }}</span></td>
                    <td>{{ rule.matchRule }}</td>
                    <td>{{ rule.responseCode }}</td>
                    <td>{{ rule.delayMs }}ms</td>
                    <td>{{ rule.hitCount }}</td>
                    <td><span class="status" :class="rule.statusTone">{{ dataStatusText(rule.status) }}</span></td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!filteredDataMockRules.length" class="empty-state">没有匹配的 Mock 规则。</div>
            </div>

            <div v-else class="data-ai-workspace">
              <div class="grid cols-3">
                <label class="field">
                  <span>写入数据集</span>
                  <select v-model="aiDataForm.targetDatasetId">
                    <option v-for="dataset in dataCenter.datasets" :key="dataset.id" :value="dataset.id">
                      {{ dataset.name }}
                    </option>
                  </select>
                </label>
                <label class="field">
                  <span>业务对象</span>
                  <input v-model.trim="aiDataForm.businessObject">
                </label>
                <label class="field">
                  <span>生成数量</span>
                  <input v-model.number="aiDataForm.generateCount" min="1" max="200" type="number">
                </label>
              </div>
              <div class="grid cols-2">
                <label class="field">
                  <span>数据类型</span>
                  <select v-model="aiDataForm.dataType">
                    <option value="normal_boundary">正常值 + 边界值</option>
                    <option value="normal">正常值</option>
                    <option value="abnormal">异常值</option>
                  </select>
                </label>
                <label class="field">
                  <span>字段描述</span>
                  <textarea v-model.trim="aiDataForm.fieldDescription" spellcheck="false"></textarea>
                </label>
              </div>
              <div class="ai-generation-preview">
                <div>
                  <strong>{{ selectedDataset?.name || '目标数据集' }}</strong>
                  <span>{{ selectedDataset?.recordCount || 0 }} 行 / {{ selectedDataset?.aiStatus || '待生成' }}</span>
                </div>
                <button class="btn primary" type="button" :disabled="dataBusy || !canManageData" @click="generateAiDataRows">
                  生成并写入数据集
                </button>
              </div>
            </div>

            <div v-if="dataPaginationEnabled && activeDataListItems.length" class="pagination-bar data-pagination-bar">
              <div class="pagination-meta">
                <strong>共 {{ dataPagination.total }} 条</strong>
                <span>第 {{ dataPagination.startIndex + 1 }}-{{ dataPagination.endIndex }} 条</span>
              </div>
              <label class="page-size">
                <span>每页</span>
                <select v-model.number="dataPageSize" @change="resetDataPage">
                  <option :value="10">10 条</option>
                  <option :value="20">20 条</option>
                  <option :value="50">50 条</option>
                </select>
              </label>
              <div class="pagination-controls">
                <button
                  class="page-btn"
                  type="button"
                  :disabled="dataPagination.currentPage <= 1"
                  @click="setDataPage(dataPagination.currentPage - 1)"
                >
                  上一页
                </button>
                <button
                  v-for="page in dataPaginationPages"
                  :key="page"
                  class="page-btn"
                  :class="{ active: page === dataPagination.currentPage }"
                  type="button"
                  @click="setDataPage(page)"
                >
                  {{ page }}
                </button>
                <button
                  class="page-btn"
                  type="button"
                  :disabled="dataPagination.currentPage >= dataPagination.totalPages"
                  @click="setDataPage(dataPagination.currentPage + 1)"
                >
                  下一页
                </button>
              </div>
            </div>
          </section>

          <div v-if="activeDataTab !== 'scriptVariables'" class="grid cols-2">
            <section class="panel">
              <div class="panel-head compact">
                <div>
                  <h2>数据集预览</h2>
                  <p>{{ selectedDataset?.name || '请选择数据集' }}</p>
                </div>
              </div>
              <div class="panel-body">
                <pre class="code-block">{{ JSON.stringify(datasetPreviewRows, null, 2) }}</pre>
              </div>
            </section>
            <section class="panel">
              <div class="panel-head compact">
                <div>
                  <h2>敏感值审计</h2>
                  <p>最近 {{ latestDataAuditLogs.length }} 条查看记录</p>
                </div>
              </div>
              <div class="panel-body side-list">
                <div v-for="log in latestDataAuditLogs" :key="log.id" class="kv">
                  <span>{{ log.targetType }} / {{ log.targetId }}</span>
                  <b>{{ log.operator }} · {{ log.createdAt }}</b>
                </div>
                <div v-if="!latestDataAuditLogs.length" class="empty-state">暂无敏感值查看记录。</div>
              </div>
            </section>
          </div>

          <div v-if="dataDrawerOpen && canManageData" class="data-form-drawer">
            <form class="data-drawer-panel" @submit.prevent="submitDataDrawer()">
              <div class="panel-head compact">
                <div>
                  <h2>{{ dataDrawerMode === 'edit' ? '编辑' : '新增' }}{{ activeDataTabConfig?.label || '数据' }}</h2>
                  <p>{{ dataDrawerMode === 'edit' ? '保存后更新当前列表。' : '保存后立即进入当前列表。' }}</p>
                </div>
                <button class="icon-btn" title="关闭" type="button" @click="closeDataDrawer">×</button>
              </div>
              <div class="data-drawer-body">
                <template v-if="activeDataTab === 'applications'">
                  <label class="field"><span>应用标识</span><input v-model.trim="dataDrawerDraft.value" required></label>
                  <label class="field"><span>应用名称</span><input v-model.trim="dataDrawerDraft.label" required></label>
                  <label class="field"><span>负责人</span><input v-model.trim="dataDrawerDraft.owner"></label>
                  <label class="field span-2"><span>说明</span><textarea v-model.trim="dataDrawerDraft.description"></textarea></label>
                </template>

                <template v-else-if="activeDataTab === 'environments'">
                  <label class="field"><span>环境标识</span><input v-model.trim="dataDrawerDraft.value" required></label>
                  <label class="field"><span>环境名称</span><input v-model.trim="dataDrawerDraft.label" required></label>
                  <label class="field span-2"><span>Base URL</span><input v-model.trim="dataDrawerDraft.baseUrl" type="url"></label>
                  <label class="field span-2"><span>说明</span><textarea v-model.trim="dataDrawerDraft.description"></textarea></label>
                </template>

                <template v-else-if="activeDataTab === 'authStates'">
                  <label class="field span-2"><span>登录态名称</span><input v-model.trim="dataDrawerDraft.name" required></label>
                  <div class="field span-2">
                    <span>获取方式</span>
                    <div class="segmented auth-state-mode" role="group" aria-label="登录态获取方式">
                      <button
                        :class="{ active: dataDrawerDraft.captureMode === 'browser' }"
                        type="button"
                        @click="dataDrawerDraft.captureMode = 'browser'"
                      >浏览器登录</button>
                      <button
                        :class="{ active: dataDrawerDraft.captureMode === 'script' }"
                        type="button"
                        @click="dataDrawerDraft.captureMode = 'script'"
                      >导入登录脚本</button>
                    </div>
                  </div>
                  <label class="field">
                    <span>被测应用</span>
                    <select v-model="dataDrawerDraft.appId" required>
                      <option v-for="item in recordingApplicationOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
                    </select>
                  </label>
                  <label class="field">
                    <span>执行环境</span>
                    <select v-model="dataDrawerDraft.envId" required>
                      <option v-for="item in recordingEnvironmentOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
                    </select>
                  </label>
                  <label class="field"><span>用户角色</span><input v-model.trim="dataDrawerDraft.role" required></label>
                  <label class="field span-2"><span>登录地址</span><input v-model.trim="dataDrawerDraft.loginUrl" type="url" required></label>
                  <label class="field span-2"><span>登录后验证地址</span><input v-model.trim="dataDrawerDraft.validateUrl" type="url" required></label>
                  <label class="field"><span>登录成功元素（可选）</span><input v-model.trim="dataDrawerDraft.successSelector" placeholder="例如 [data-testid=user-avatar]"></label>
                  <label class="field"><span>验证超时（秒）</span><input v-model.number="dataDrawerDraft.timeoutSeconds" min="10" max="300" type="number" required></label>
                  <div v-if="dataDrawerDraft.captureMode === 'script'" class="field span-2 auth-script-picker">
                    <span>Playwright Python 登录脚本</span>
                    <input
                      ref="authStateScriptInput"
                      class="auth-script-input"
                      type="file"
                      accept=".py,text/x-python"
                      @change="selectAuthStateScript"
                    >
                    <div class="auth-script-file-row">
                      <button class="btn" type="button" :disabled="dataBusy || !canManageData" @click="triggerAuthStateScriptPicker">选择 .py 文件</button>
                      <div>
                        <strong>{{ selectedAuthStateScript?.name || dataDrawerDraft.scriptFileName || '未选择文件' }}</strong>
                        <small>{{ selectedAuthStateScript ? `${Math.max(1, Math.ceil(selectedAuthStateScript.size / 1024))} KB` : '最大 1 MB' }}</small>
                      </div>
                    </div>
                  </div>
                  <div v-if="dataDrawerDraft.captureMode === 'browser'" class="notice span-2">获取后在 Playwright 浏览器完成登录并关闭窗口，再执行验证。</div>
                  <div v-else class="notice span-2">脚本执行成功后会自动保存登录状态并进行真实浏览器验证。</div>
                </template>

                <template v-else-if="activeDataTab === 'variables'">
                  <label class="field">
                    <span>环境</span>
                    <select v-model="dataDrawerDraft.envId">
                      <option v-for="item in recordingEnvironmentOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
                      <option value="all">all</option>
                    </select>
                  </label>
                  <label class="field"><span>变量名</span><input v-model.trim="dataDrawerDraft.key" required></label>
                  <label class="field"><span>变量值</span><input v-model.trim="dataDrawerDraft.value" required></label>
                  <label class="field"><span>类型</span><input v-model.trim="dataDrawerDraft.type"></label>
                  <label class="check-row"><input v-model="dataDrawerDraft.secret" type="checkbox">敏感变量</label>
                </template>

                <template v-else-if="activeDataTab === 'datasets' || activeDataTab === 'ai'">
                  <label class="field"><span>数据集名称</span><input v-model.trim="dataDrawerDraft.name" required></label>
                  <label class="field"><span>类型</span><input v-model.trim="dataDrawerDraft.type"></label>
                  <label class="field"><span>负责人</span><input v-model.trim="dataDrawerDraft.owner"></label>
                </template>

                <template v-else-if="activeDataTab === 'mock'">
                  <label class="field"><span>方法</span><input v-model.trim="dataDrawerDraft.method"></label>
                  <label class="field"><span>接口路径</span><input v-model.trim="dataDrawerDraft.path" required></label>
                  <label class="field"><span>匹配规则</span><input v-model.trim="dataDrawerDraft.matchRule"></label>
                  <label class="field"><span>响应码</span><input v-model.number="dataDrawerDraft.responseCode" type="number"></label>
                  <label class="field"><span>延迟 ms</span><input v-model.number="dataDrawerDraft.delayMs" type="number"></label>
                  <label class="field span-2"><span>响应体</span><textarea v-model.trim="dataDrawerDraft.responseBody"></textarea></label>
                </template>

                <template v-else>
                  <label class="field"><span>用户名</span><input v-model.trim="dataDrawerDraft.username" required></label>
                  <label class="field"><span>密码</span><input v-model.trim="dataDrawerDraft.password" required></label>
                  <label class="field"><span>角色</span><input v-model.trim="dataDrawerDraft.role"></label>
                  <label class="field"><span>标签</span><input v-model.trim="dataDrawerDraft.tags"></label>
                </template>

                <label v-if="activeDataTab !== 'authStates'" class="field">
                  <span>状态</span>
                  <select v-model="dataDrawerDraft.status">
                    <option value="enabled">启用</option>
                    <option value="disabled">停用</option>
                    <option value="draft">草稿</option>
                    <option value="reviewing">待审核</option>
                    <option value="scenario">异常场景</option>
                  </select>
                </label>
              </div>
              <div class="modal-actions">
                <button class="btn" type="button" @click="closeDataDrawer">取消</button>
                <template v-if="activeDataTab === 'authStates'">
                  <button class="btn" type="button" :disabled="dataBusy || !canManageData" @click="submitDataDrawer(false)">仅保存</button>
                  <button class="btn primary" type="button" :disabled="dataBusy || !canManageData" @click="saveAndRunAuthState">
                    {{ dataBusy ? '处理中...' : dataDrawerDraft.captureMode === 'script' ? '保存并执行验证' : '保存并获取登录态' }}
                  </button>
                </template>
                <button v-else class="btn primary" type="button" :disabled="dataBusy || !canManageData" @click="submitDataDrawer()">保存</button>
              </div>
            </form>
          </div>

          <div v-if="dataDeleteDialog.open && canManageData" class="modal-backdrop">
            <section class="modal data-delete-modal" role="dialog" aria-modal="true" aria-labelledby="data-delete-title">
              <div class="modal-head compact">
                <div>
                  <h2 id="data-delete-title">确认删除</h2>
                  <p>删除后该枚举值将不再出现在录制中心的下拉选项中。</p>
                </div>
                <button class="icon-btn" title="关闭" type="button" :disabled="dataBusy" @click="closeDataDeleteDialog">×</button>
              </div>
              <div class="modal-body">
                <div class="data-delete-target">
                  <span>{{ dataDeleteDialog.tab === 'applications' ? '被测应用' : dataDeleteDialog.tab === 'authStates' ? '登录态' : '执行环境' }}</span>
                  <strong>{{ dataDeleteDialog.item?.name || dataDeleteDialog.item?.label || dataDeleteDialog.item?.value || dataDeleteDialog.item?.id || '-' }}</strong>
                  <code>{{ dataDeleteDialog.item?.value || dataDeleteDialog.item?.id || '-' }}</code>
                </div>
                <p class="delete-warning">请确认没有正在使用该枚举值的录制任务，确认后再删除。</p>
              </div>
              <div class="modal-actions">
                <button class="btn" type="button" :disabled="dataBusy" @click="closeDataDeleteDialog">取消</button>
                <button class="btn danger" type="button" :disabled="dataBusy || !canManageData" @click="confirmDeleteDataItem">
                  {{ dataBusy ? '删除中...' : '确认删除' }}
                </button>
              </div>
            </section>
          </div>
        </section>

        <section v-else-if="activePage === 'assertion'" class="assertion-center-page">
          <div v-if="assertionCenter.fromFallback" class="notice warn">断言服务暂未连接，当前显示本地种子数据。</div>
          <div v-if="assertionError" class="notice bad">{{ assertionError }}</div>
          <div v-if="assertionMessage" class="notice">{{ assertionMessage }}</div>

          <div class="grid cols-4">
            <article
              v-for="metric in assertionCenter.metrics"
              :key="metric.label"
              class="metric"
              :class="metric.tone"
            >
              <span>{{ metric.label }}</span>
              <strong>{{ metric.value }}</strong>
              <small>{{ metric.detail }}</small>
            </article>
          </div>

          <div class="assertion-layout">
            <section class="panel assertion-list-panel">
              <div class="panel-head">
                <div>
                  <h2>{{ activeAssertionTabConfig?.label || '断言规则' }}</h2>
                  <p>{{ activeAssertionTabConfig?.description || '集中管理可复用断言' }}</p>
                </div>
                <div class="assertion-toolbar">
                  <label class="search" aria-label="搜索断言">
                    <span aria-hidden="true">⌕</span>
                    <input v-model="assertionSearch" placeholder="搜索断言名称、表达式">
                  </label>
                  <select v-model="assertionTypeFilter" class="compact-select" aria-label="断言类型筛选">
                    <option value="all">全部类型</option>
                    <option v-for="item in assertionCenter.typeOptions" :key="item.value" :value="item.value">
                      {{ item.label }}
                    </option>
                  </select>
                  <button class="btn primary" type="button" :disabled="assertionBusy" @click="openAssertionCreateDrawer">
                    新增断言
                  </button>
                  <button class="btn" type="button" disabled>导入断言</button>
                </div>
              </div>

              <div class="assertion-tabs">
                <button
                  v-for="tab in assertionCenter.tabs"
                  :key="tab.key"
                  class="tab-btn"
                  :class="{ active: activeAssertionTab === tab.key }"
                  type="button"
                  @click="switchAssertionTab(tab.key)"
                >
                  {{ tab.label }}
                </button>
              </div>

              <div v-if="assertionBusy" class="notice">正在处理断言请求...</div>
              <div class="panel-body table-wrap">
                <table class="assertion-table">
                  <thead>
                    <tr>
                      <th>断言名称</th>
                      <th>类型</th>
                      <th>描述</th>
                      <th>共享</th>
                      <th>引用</th>
                      <th>校验</th>
                      <th>创建时间</th>
                      <th>操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr
                      v-for="rule in filteredAssertionRules"
                      :key="rule.id"
                      :class="{ selected: selectedAssertionRule?.id === rule.id }"
                    >
                      <td>
                        <button class="table-title" type="button" @click="selectAssertionRule(rule)">
                          {{ rule.name }}
                        </button>
                      </td>
                      <td><span class="status gray">{{ assertionTypeLabel(rule.type) }}</span></td>
                      <td>{{ rule.description }}</td>
                      <td>{{ rule.shared ? '已共享' : '仅自己' }}</td>
                      <td>{{ rule.referenceCount }}</td>
                      <td><span class="status" :class="assertionValidationTone(rule.validationStatus)">{{ rule.validationStatus }}</span></td>
                      <td>{{ rule.createdAt }}</td>
                      <td>
                        <div class="row-actions">
                          <button class="link" type="button" @click="editAssertionRule(rule)">编辑</button>
                          <button class="link" type="button" @click="copyAssertionRule(rule)">复制</button>
                          <button class="link" type="button" @click="selectAssertionRule(rule)">详情</button>
                        </div>
                      </td>
                    </tr>
                  </tbody>
                </table>
                <div v-if="!filteredAssertionRules.length" class="empty-state">没有匹配的断言规则。</div>
              </div>
            </section>

            <aside class="panel assertion-detail-panel">
              <div class="panel-head compact">
                <div>
                  <h2>断言详情</h2>
                  <p>{{ selectedAssertionRule?.name || '请选择断言' }}</p>
                </div>
                <span class="status" :class="selectedAssertionRule?.statusTone || 'gray'">
                  {{ selectedAssertionRule?.status || '未选择' }}
                </span>
              </div>
              <div v-if="selectedAssertionRule" class="panel-body">
                <div class="side-list">
                  <div class="kv"><span>断言名称</span><b>{{ selectedAssertionRule.name }}</b></div>
                  <div class="kv"><span>断言类型</span><b>{{ assertionTypeLabel(selectedAssertionRule.type) }}</b></div>
                  <div class="kv"><span>断言表达式</span><b>{{ selectedAssertionRule.expression }}</b></div>
                  <div class="kv"><span>失败提示</span><b>{{ selectedAssertionRule.failureMessage }}</b></div>
                  <div class="kv"><span>严重程度</span><b>{{ assertionSeverityLabel(selectedAssertionRule.severity) }}</b></div>
                  <div class="kv"><span>引用次数</span><b>{{ selectedAssertionRule.referenceCount }}</b></div>
                  <div class="kv"><span>共享状态</span><b>{{ selectedAssertionRule.shared ? '团队共享' : '仅自己' }}</b></div>
                </div>
                <label class="field assertion-preview-field">
                  <span>表达式预览</span>
                  <textarea :value="selectedAssertionRule.preview || selectedAssertionRule.expression" readonly></textarea>
                </label>
                <div class="toolbar">
                  <button class="btn" type="button" @click="editAssertionRule(selectedAssertionRule)">编辑</button>
                  <button class="btn" type="button" @click="copyAssertionRule(selectedAssertionRule)">复制</button>
                  <button class="btn" type="button" :disabled="assertionBusy" @click="inspectAssertionReferences">引用影响</button>
                  <button class="btn primary" type="button" :disabled="assertionBusy" @click="deleteSelectedAssertion">删除</button>
                </div>

                <div v-if="assertionReferences" class="assertion-reference-impact">
                  <strong>{{ assertionReferences.warning }}</strong>
                  <div class="side-list">
                    <div v-for="reference in assertionReferences.references" :key="reference.sourceId" class="kv">
                      <span>{{ reference.sourceType }} / {{ reference.sourceName }}</span>
                      <b>{{ reference.location }}</b>
                    </div>
                    <div v-if="!assertionReferences.references.length" class="empty-state">暂无引用。</div>
                  </div>
                </div>
              </div>
              <div v-else class="empty-state">选择左侧断言后查看详情。</div>
            </aside>
          </div>

          <div v-if="assertionDrawerOpen" class="assertion-detail-drawer">
            <form class="assertion-drawer-panel" @submit.prevent="saveAssertionRule">
              <div class="panel-head compact">
                <div>
                  <h2>{{ assertionDrawerMode === 'edit' ? '编辑断言' : assertionDrawerMode === 'copy' ? '复制断言' : '新增断言' }}</h2>
                  <p>选择类型后维护对应配置，保存前可先校验表达式。</p>
                </div>
                <button class="icon-btn" title="关闭" type="button" @click="closeAssertionDrawer">×</button>
              </div>
              <div class="assertion-drawer-body">
                <label class="field">
                  <span>断言名称</span>
                  <input v-model.trim="assertionDraft.name" required>
                </label>
                <label class="field">
                  <span>断言类型</span>
                  <select v-model="assertionDraft.type">
                    <option v-for="item in assertionCenter.typeOptions" :key="item.value" :value="item.value">
                      {{ item.label }}
                    </option>
                  </select>
                </label>
                <label class="field span-2">
                  <span>描述</span>
                  <input v-model.trim="assertionDraft.description">
                </label>
                <div class="span-2">
                  <div class="assertion-dynamic-config">
                  <label v-if="assertionDraft.type === 'page_title'" class="field">
                    <span>期望标题</span>
                    <input v-model.trim="assertionDraft.expected" placeholder="首页">
                  </label>
                  <label v-if="assertionDraft.type === 'element_exist' || assertionDraft.type === 'text_contains'" class="field">
                    <span>Selector</span>
                    <input v-model.trim="assertionDraft.selector" placeholder="#loginBtn">
                  </label>
                  <label v-if="assertionDraft.type === 'response_json'" class="field">
                    <span>JSON 路径</span>
                    <input v-model.trim="assertionDraft.responsePath" placeholder="data.success">
                  </label>
                  <label v-if="assertionDraft.type === 'status_code'" class="field">
                    <span>期望状态码</span>
                    <input v-model.trim="assertionDraft.expected" placeholder="200">
                  </label>
                  </div>
                </div>
                <label class="field span-2">
                  <span>断言表达式</span>
                  <textarea v-model.trim="assertionDraft.expression" required spellcheck="false"></textarea>
                </label>
                <label class="field span-2">
                  <span>失败提示</span>
                  <input v-model.trim="assertionDraft.failureMessage" required>
                </label>
                <label class="field">
                  <span>严重程度</span>
                  <select v-model="assertionDraft.severity">
                    <option value="low">低</option>
                    <option value="medium">中</option>
                    <option value="high">高</option>
                    <option value="critical">严重</option>
                  </select>
                </label>
                <label class="field">
                  <span>状态</span>
                  <select v-model="assertionDraft.status">
                    <option value="enabled">启用</option>
                    <option value="disabled">停用</option>
                    <option value="draft">草稿</option>
                  </select>
                </label>
                <label class="check-row span-2">
                  <input v-model="assertionDraft.shared" type="checkbox">
                  共享给团队，在 DSL 和场景编排中可引用
                </label>
                <div v-if="assertionValidation" class="assertion-validation-result span-2">
                  <span class="status" :class="assertionValidation.valid ? 'ok' : 'bad'">
                    {{ assertionValidation.validationStatus }}
                  </span>
                  <strong>{{ assertionValidation.valid ? '表达式可执行' : assertionValidation.errors.join('；') }}</strong>
                </div>
                <label class="field span-2">
                  <span>表达式预览</span>
                  <textarea :value="assertionPreview" readonly></textarea>
                </label>
              </div>
              <div class="modal-actions">
                <button class="btn" type="button" :disabled="assertionBusy" @click="validateAssertionDraft">测试表达式</button>
                <button class="btn" type="button" @click="closeAssertionDrawer">取消</button>
                <button class="btn primary" type="button" :disabled="assertionBusy" @click="saveAssertionRule">保存断言</button>
              </div>
            </form>
          </div>
        </section>

        <section v-else-if="activePage === 'execution'" class="execution-center-page">
          <div v-if="executionCenter.fromFallback" class="notice warn">执行服务暂未连接，当前显示本地种子数据。</div>
          <div v-if="executionError" class="notice bad">{{ executionError }}</div>
          <div v-if="executionMessage" class="notice">{{ executionMessage }}</div>

          <section class="panel execution-shell">
            <div class="execution-tabs">
              <button
                v-for="tab in executionCenter.tabs"
                :key="tab.key"
                class="tab-btn"
                :class="{ active: activeExecutionTab === tab.key }"
                type="button"
                @click="switchExecutionTab(tab.key)"
              >
                {{ tab.label }}
              </button>
            </div>

            <div class="panel-head">
              <div>
                <h2>执行场景</h2>
                <p>{{ activeExecutionTabConfig?.description || '从场景编排同步可执行场景，支持查看、执行和暂停' }}</p>
              </div>
              <div class="toolbar">
                <div class="search">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/></svg>
                  <input v-model.trim="executionSearch" placeholder="搜索场景、环境、执行人">
                </div>
                <button class="btn primary" type="button" :disabled="executionBusy || !canRunExecution" @click="openExecutionCreateDrawer">新建任务</button>
                <button class="btn" type="button" :disabled="executionBusy" @click="loadExecutionCenter">刷新</button>
              </div>
            </div>

            <div class="execution-filter-bar">
              <select v-model="executionFilters.appId" class="compact-select" aria-label="应用筛选">
                <option value="all">全部应用</option>
                <option v-for="item in executionCenter.appOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
              </select>
              <select v-model="executionFilters.envId" class="compact-select" aria-label="环境筛选">
                <option value="all">全部环境</option>
                <option v-for="item in executionCenter.environmentOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
              </select>
              <select v-model="executionFilters.scenarioId" class="compact-select" aria-label="场景筛选">
                <option value="all">全部场景</option>
                <option v-for="item in executionCenter.scenarioOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
              </select>
              <select v-model="executionFilters.status" class="compact-select" aria-label="状态筛选">
                <option value="all">全部状态</option>
                <option value="pending">待执行</option>
                <option value="running">运行中</option>
                <option value="success">已完成</option>
                <option value="failed">失败</option>
                <option value="canceled">已取消</option>
              </select>
              <select v-model="executionFilters.executor" class="compact-select" aria-label="执行人筛选">
                <option value="all">全部执行人</option>
                <option v-for="item in executionExecutorOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
              </select>
            </div>

            <div v-if="executionBusy" class="notice">正在处理执行中心请求...</div>

            <div class="execution-layout">
              <section class="execution-list-panel">
                <table class="execution-task-table">
                  <thead>
                    <tr>
                      <th>场景名称</th>
                      <th>流程说明</th>
                      <th>环境</th>
                      <th>执行人</th>
                      <th>状态</th>
                      <th>最近运行</th>
                      <th>操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr
                      v-for="task in filteredExecutionTasks"
                      :key="task.id"
                      :class="{ selected: selectedExecutionTask?.id === task.id }"
                    >
                      <td>
                        <button class="table-title" type="button" @click="selectExecutionTask(task)">
                          {{ task.name }}
                        </button>
                        <small>{{ task.scenarioId || task.id }}</small>
                      </td>
                      <td>
                        <span>{{ task.totalSteps || 0 }} 节点</span>
                        <small>{{ task.scenarioDescription || task.scenarioName }}</small>
                      </td>
                      <td>{{ task.environmentName }}</td>
                      <td>{{ executionExecutorName(task) }}</td>
                      <td><span class="status" :class="task.statusTone">{{ task.statusLabel }}</span></td>
                      <td>{{ task.startTime }}</td>
                      <td>
                        <div class="table-actions execution-row-actions">
                          <button class="link" type="button" @click="selectExecutionTask(task)">查看</button>
                          <button
                            class="link"
                            type="button"
                            :disabled="executionBusy || !canRunExecution"
                            @click="runExecutionScenario(task)"
                          >执行</button>
                          <button
                            class="link"
                            type="button"
                            :disabled="executionBusy || !canRunExecution || !task.canPauseScenario"
                            @click="pauseExecutionScenario(task)"
                          >暂停</button>
                        </div>
                      </td>
                    </tr>
                  </tbody>
                </table>
                <div v-if="!filteredExecutionTasks.length" class="empty-state">暂无匹配的执行场景。</div>
              </section>

              <aside class="execution-detail-panel">
                <div v-if="selectedExecutionTask">
                  <div class="panel-head compact">
                    <div>
                      <h2>{{ selectedExecutionTask.name }}</h2>
                      <p>{{ selectedExecutionTask.scenarioName }} / {{ selectedExecutionTask.environmentName }} / {{ executionExecutorName(selectedExecutionTask) }}</p>
                    </div>
                    <span class="status" :class="selectedExecutionTask.statusTone">{{ selectedExecutionTask.statusLabel }}</span>
                  </div>

                  <div class="execution-progress-card">
                    <div class="kv"><span>当前步骤</span><b>{{ selectedExecutionTask.currentStepIndex }}/{{ selectedExecutionTask.totalSteps }} {{ selectedExecutionTask.currentStepName }}</b></div>
                    <div class="progress"><div class="progress-fill" :style="{ width: `${selectedExecutionTask.progress || 0}%` }"></div></div>
                    <div class="execution-progress-meta">
                      <span>{{ selectedExecutionTask.progress || 0 }}%</span>
                      <span>{{ selectedExecutionTask.duration || '等待执行' }}</span>
                      <span>{{ selectedExecutionTask.passRate || '-' }}</span>
                    </div>
                  </div>

                  <div class="execution-actions">
                    <button class="btn" type="button" :disabled="executionBusy" @click="refreshExecutionLogs">刷新日志</button>
                    <button class="btn" type="button" :disabled="executionBusy || !canRunExecution || selectedExecutionTask.status !== 'running'" @click="cancelSelectedExecutionTask">取消任务</button>
                    <button class="btn" type="button" :disabled="executionBusy || !canRunExecution" @click="rerunSelectedExecutionTask">重跑</button>
                    <button class="btn primary" type="button" :disabled="executionBusy || !canRunExecution || selectedExecutionTask.status !== 'failed'" @click="analyzeSelectedExecutionFailure">失败分析</button>
                  </div>

                  <div class="execution-detail-grid">
                    <section>
                      <h3>实时日志</h3>
                      <div class="execution-log-box">
                        <div v-for="log in executionLogs" :key="`${log.timestamp}-${log.message}`" :class="log.level">
                          <span>{{ log.timestamp }}</span>
                          <strong>{{ log.level }}</strong>
                          <p>{{ log.message }}</p>
                        </div>
                        <div v-if="!executionLogs.length" class="empty-state">暂无日志。</div>
                      </div>
                    </section>

                    <section>
                      <h3>{{ executionScreenshotLabel }}</h3>
                      <div class="execution-screenshot">
                        <div class="browser-bar"><span class="dot"></span><span class="dot"></span><span class="dot"></span><span>{{ selectedExecutionTask.screenshot || 'browser' }}</span></div>
                        <div class="execution-browser-screen">
                          <strong>{{ selectedExecutionTask.currentStepName }}</strong>
                          <span>{{ selectedExecutionTask.failureReason || '页面回放中，截图随 Worker 执行进度刷新。' }}</span>
                          <div class="fake-form-row"></div>
                          <div class="fake-form-row short"></div>
                          <button class="btn primary" type="button" disabled>{{ selectedExecutionTask.statusLabel }}</button>
                        </div>
                      </div>
                    </section>
                  </div>

                  <section>
                    <h3>步骤明细</h3>
                    <div class="execution-step-list">
                      <div v-for="step in selectedExecutionTask.steps" :key="step.id" class="execution-step-row">
                        <span class="step-no">{{ step.stepNo }}</span>
                        <div>
                          <strong>{{ step.name }}</strong>
                          <small>{{ step.action }}</small>
                          <em v-if="step.errorMessage">{{ step.errorMessage }}</em>
                        </div>
                        <span class="status" :class="step.statusTone">{{ step.status }}</span>
                        <span>{{ step.duration }}</span>
                      </div>
                    </div>
                  </section>

                  <section v-if="healingAnalysis" class="execution-healing-card">
                    <div class="panel-head compact">
                      <div>
                        <h3>AI 自愈入口</h3>
                        <p>{{ healingAnalysis.failureSummary }}</p>
                      </div>
                      <span class="status warn">{{ healingAnalysis.healingRecordId }}</span>
                    </div>
                    <ul>
                      <li v-for="item in healingAnalysis.suggestions" :key="item">{{ item }}</li>
                    </ul>
                  </section>
                </div>
                <div v-else class="empty-state">选择左侧任务后查看执行详情。</div>
              </aside>
            </div>

            <div v-if="executionDetailDrawerOpen && selectedExecutionTask" class="execution-detail-drawer" @click.self="closeExecutionDetailDrawer">
              <section class="execution-detail-drawer-panel">
                <div class="panel-head compact execution-detail-drawer-head">
                  <div>
                    <span class="drawer-eyebrow">执行任务详情</span>
                    <h2>{{ selectedExecutionTask.name }}</h2>
                    <p>{{ selectedExecutionTask.scenarioName || selectedExecutionTask.scenarioDescription || '暂无场景说明' }}</p>
                  </div>
                  <div class="execution-detail-drawer-head-actions">
                    <span class="status" :class="selectedExecutionTask.statusTone">{{ selectedExecutionTask.statusLabel }}</span>
                    <button class="icon-btn" title="关闭" type="button" @click="closeExecutionDetailDrawer">×</button>
                  </div>
                </div>

                <div class="execution-detail-drawer-body">
                  <section class="execution-detail-section">
                    <div class="execution-section-title">
                      <h3>基础信息</h3>
                      <span>{{ executionTaskIdForScenarioRow(selectedExecutionTask) || selectedExecutionTask.id }}</span>
                    </div>
                    <div class="execution-detail-summary-grid">
                      <div class="kv"><span>场景名称</span><b>{{ selectedExecutionTask.scenarioName || selectedExecutionTask.name }}</b></div>
                      <div class="kv"><span>场景 ID</span><b>{{ selectedExecutionTask.scenarioId || '-' }}</b></div>
                      <div class="kv"><span>执行任务 ID</span><b>{{ executionTaskIdForScenarioRow(selectedExecutionTask) || selectedExecutionTask.id }}</b></div>
                      <div class="kv"><span>被测应用</span><b>{{ selectedExecutionTask.appName || selectedExecutionTask.appId || '-' }}</b></div>
                      <div class="kv"><span>执行环境</span><b>{{ selectedExecutionTask.environmentName || selectedExecutionTask.envId || '-' }}</b></div>
                      <div class="kv"><span>执行人</span><b>{{ executionExecutorName(selectedExecutionTask) }}</b></div>
                      <div class="kv"><span>触发类型</span><b>{{ selectedExecutionTask.taskType === 'scheduled' ? '定时触发' : selectedExecutionTask.sourceType === 'scenario' ? '场景触发' : '手动触发' }}</b></div>
                      <div class="kv"><span>浏览器</span><b>{{ selectedExecutionTask.browser || 'chromium' }}</b></div>
                      <div class="kv"><span>开始时间</span><b>{{ selectedExecutionTask.startTime || '-' }}</b></div>
                      <div class="kv"><span>结束时间</span><b>{{ selectedExecutionTask.endTime || '-' }}</b></div>
                      <div class="kv"><span>耗时</span><b>{{ selectedExecutionTask.duration || '等待执行' }}</b></div>
                      <div class="kv"><span>通过率</span><b>{{ selectedExecutionTask.passRate || '-' }}</b></div>
                    </div>
                  </section>

                  <section class="execution-detail-section">
                    <div class="execution-section-title">
                      <h3>执行进度</h3>
                      <span>{{ selectedExecutionTask.progress || 0 }}%</span>
                    </div>
                    <div class="execution-progress-card">
                      <div class="kv"><span>当前节点</span><b>{{ selectedExecutionTask.currentStepIndex || 0 }}/{{ executionDetailProgressStats.total }} {{ executionDetailProgressStats.current }}</b></div>
                      <div class="progress"><div class="progress-fill" :style="{ width: `${selectedExecutionTask.progress || 0}%` }"></div></div>
                      <div class="execution-progress-meta execution-progress-stats">
                        <span>总数 {{ executionDetailProgressStats.total }}</span>
                        <span>通过 {{ executionDetailProgressStats.passed }}</span>
                        <span>失败 {{ executionDetailProgressStats.failed }}</span>
                        <span>跳过 {{ executionDetailProgressStats.skipped }}</span>
                        <span>运行中 {{ executionDetailProgressStats.running }}</span>
                      </div>
                    </div>
                  </section>

                  <section class="execution-detail-section">
                    <div class="execution-section-title">
                      <h3>执行产物</h3>
                      <span>{{ selectedExecutionTask.reportId ? '已生成报告' : '产物跟随执行生成' }}</span>
                    </div>
                    <div class="execution-artifact-grid">
                      <article class="execution-artifact-card">
                        <strong>最终截图</strong>
                        <span>{{ selectedExecutionTask.screenshot || '尚未生成' }}</span>
                        <div class="execution-artifact-preview">
                          <div v-if="selectedExecutionTask.screenshot" class="execution-browser-screen compact">
                            <strong>{{ selectedExecutionTask.currentStepName || '执行完成页面' }}</strong>
                            <span>{{ selectedExecutionTask.failureReason || executionScreenshotLabel }}</span>
                            <div class="fake-form-row"></div>
                            <div class="fake-form-row short"></div>
                          </div>
                          <em v-else>尚未生成</em>
                        </div>
                      </article>
                      <article class="execution-artifact-card">
                        <strong>执行视频</strong>
                        <span>{{ selectedExecutionTask.videoUrl || selectedExecutionTask.videoPath || selectedExecutionTask.video || '尚未生成' }}</span>
                      </article>
                      <article class="execution-artifact-card">
                        <strong>执行日志</strong>
                        <span>{{ executionLogs.length ? `${executionLogs.length} 条日志` : '尚未生成' }}</span>
                      </article>
                      <article class="execution-artifact-card">
                        <strong>报告</strong>
                        <span>{{ selectedExecutionTask.reportId || '尚未生成' }}</span>
                      </article>
                    </div>
                  </section>

                  <section class="execution-detail-section">
                    <div class="execution-section-title">
                      <h3>节点执行明细</h3>
                      <span>{{ selectedExecutionTask.steps?.length || 0 }} 条</span>
                    </div>
                    <div class="execution-step-list execution-detail-step-list">
                      <div v-for="step in selectedExecutionTask.steps || []" :key="step.id" class="execution-step-row">
                        <span class="step-no">{{ step.stepNo }}</span>
                        <div>
                          <strong>{{ step.name }}</strong>
                          <small>{{ step.action }}</small>
                          <em v-if="step.errorMessage">{{ step.errorMessage }}</em>
                        </div>
                        <span class="status" :class="step.statusTone">{{ step.status }}</span>
                        <span>{{ step.duration }}</span>
                      </div>
                      <div v-if="!selectedExecutionTask.steps?.length" class="empty-state">暂无节点明细</div>
                    </div>
                  </section>

                  <section class="execution-detail-section">
                    <div class="execution-section-title">
                      <h3>实时日志</h3>
                      <span>{{ executionLogs.length ? '可刷新' : '暂无日志' }}</span>
                    </div>
                    <div class="execution-log-box">
                      <div v-for="log in executionLogs" :key="`${log.timestamp}-${log.message}`" :class="log.level">
                        <span>{{ log.timestamp }}</span>
                        <strong>{{ log.level }}</strong>
                        <p>{{ log.message }}</p>
                      </div>
                      <div v-if="!executionLogs.length" class="empty-state">暂无日志</div>
                    </div>
                  </section>

                  <section v-if="healingAnalysis" class="execution-healing-card">
                    <div class="panel-head compact">
                      <div>
                        <h3>失败分析</h3>
                        <p>{{ healingAnalysis.failureSummary }}</p>
                      </div>
                      <span class="status warn">{{ healingAnalysis.healingRecordId }}</span>
                    </div>
                    <ul>
                      <li v-for="item in healingAnalysis.suggestions" :key="item">{{ item }}</li>
                    </ul>
                  </section>
                </div>

                <div class="execution-detail-drawer-footer">
                  <button class="btn" type="button" :disabled="executionBusy" @click="refreshExecutionLogs">刷新日志</button>
                  <button
                    class="btn"
                    type="button"
                    :disabled="executionBusy || !canRunExecution || selectedExecutionTask.status !== 'running'"
                    @click="cancelSelectedExecutionTask"
                  >暂停执行</button>
                  <button
                    class="btn"
                    type="button"
                    :disabled="executionBusy || !canRunExecution"
                    @click="rerunSelectedExecutionTask"
                  >重新执行</button>
                  <button
                    class="btn primary"
                    type="button"
                    :disabled="executionBusy || !canRunExecution || selectedExecutionTask.status !== 'failed'"
                    @click="analyzeSelectedExecutionFailure"
                  >失败分析</button>
                </div>
              </section>
            </div>
          </section>

          <div v-if="executionDrawerOpen && canRunExecution" class="execution-task-drawer">
            <form class="execution-drawer-panel" @submit.prevent="createExecutionTaskFromDrawer">
              <div class="panel-head compact">
                <div>
                  <h2>新建执行任务</h2>
                  <p>选择场景、环境和数据集后创建即时或定时执行任务。</p>
                </div>
                <button class="icon-btn" title="关闭" type="button" @click="closeExecutionDrawer">×</button>
              </div>
              <div class="execution-drawer-body">
                <label class="field span-2"><span>任务名称</span><input v-model.trim="executionTaskDraft.name" required></label>
                <label class="field">
                  <span>任务类型</span>
                  <select v-model="executionTaskDraft.taskType">
                    <option value="immediate">即时任务</option>
                    <option value="scheduled">定时任务</option>
                  </select>
                </label>
                <label class="field">
                  <span>被测应用</span>
                  <select v-model="executionTaskDraft.appId">
                    <option v-for="item in executionCenter.appOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
                  </select>
                </label>
                <label class="field">
                  <span>场景</span>
                  <select v-model="executionTaskDraft.scenarioId">
                    <option v-for="item in executionCenter.scenarioOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
                  </select>
                </label>
                <label class="field">
                  <span>环境</span>
                  <select v-model="executionTaskDraft.envId">
                    <option v-for="item in executionCenter.environmentOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
                  </select>
                </label>
                <label class="field"><span>数据集</span><input v-model.trim="executionTaskDraft.datasetId"></label>
                <label class="field">
                  <span>执行人</span>
                  <select v-model="executionTaskDraft.executor">
                    <option v-for="item in executionExecutorOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
                  </select>
                </label>
                <label class="field">
                  <span>浏览器</span>
                  <select v-model="executionTaskDraft.browser">
                    <option value="chromium">Chromium</option>
                    <option value="firefox">Firefox</option>
                    <option value="webkit">WebKit</option>
                  </select>
                </label>
                <label class="field"><span>失败重试</span><input v-model.number="executionTaskDraft.retryCount" min="0" max="5" type="number"></label>
                <label class="field" v-if="executionTaskDraft.taskType === 'scheduled'"><span>Cron</span><input v-model.trim="executionTaskDraft.scheduleCron"></label>
                <label class="check-row span-2"><input v-model="executionTaskDraft.notifyOnFailure" type="checkbox">失败后通知执行人并保留截图、日志和 DOM 快照</label>
              </div>
              <div class="modal-actions">
                <button class="btn" type="button" :disabled="executionBusy" @click="closeExecutionDrawer">取消</button>
                <button class="btn primary" type="button" :disabled="executionBusy || !canRunExecution" @click="createExecutionTaskFromDrawer">创建任务</button>
              </div>
            </form>
          </div>
        </section>

        <section v-else-if="activePage === 'healing'" class="healing-center-page">
          <div v-if="healingCenter.fromFallback" class="notice warn">AI 自愈服务暂未连接，当前显示本地种子数据。</div>
          <div v-if="healingError" class="notice bad">{{ healingError }}</div>
          <div v-if="healingMessage" class="notice">{{ healingMessage }}</div>

          <div class="grid cols-4">
            <article
              v-for="metric in healingCenter.metrics"
              :key="metric.label"
              class="metric"
              :class="metric.tone"
            >
              <span>{{ metric.label }}</span>
              <strong>{{ metric.value }}</strong>
              <small>{{ metric.detail }}</small>
            </article>
          </div>

          <section class="panel healing-shell">
            <div class="healing-tabs">
              <button
                v-for="tab in healingCenter.tabs"
                :key="tab.key"
                class="tab-btn"
                :class="{ active: activeHealingTab === tab.key }"
                type="button"
                @click="switchHealingTab(tab.key)"
              >
                {{ tab.label }}
              </button>
            </div>

            <div class="panel-head">
              <div>
                <h2>自愈记录</h2>
                <p>{{ activeHealingTabConfig?.description || '失败分析、修复建议和验证闭环' }}</p>
              </div>
              <div class="toolbar">
                <div class="search">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/></svg>
                  <input v-model.trim="healingSearch" placeholder="搜索任务、场景、失败类型">
                </div>
                <button class="btn primary" type="button" :disabled="healingBusy" @click="analyzeHealingFailure">分析最新失败</button>
                <button class="btn" type="button" :disabled="healingBusy" @click="loadHealingCenter">刷新</button>
              </div>
            </div>

            <div v-if="healingBusy" class="notice">正在处理 AI 自愈请求...</div>

            <div class="healing-layout">
              <section class="healing-record-list">
                <table class="healing-record-table">
                  <thead>
                    <tr>
                      <th>失败任务</th>
                      <th>失败类型</th>
                      <th>置信度</th>
                      <th>状态</th>
                      <th>验证</th>
                      <th>更新时间</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr
                      v-for="record in filteredHealingRecords"
                      :key="record.id"
                      :class="{ selected: selectedHealingRecord?.id === record.id }"
                    >
                      <td>
                        <button class="table-title" type="button" @click="selectHealingRecord(record)">
                          {{ record.taskName }}
                        </button>
                        <small>{{ record.executionTaskId }} / {{ record.scenarioName }}</small>
                      </td>
                      <td>{{ record.failureTypeLabel }}</td>
                      <td>
                        <div class="healing-confidence-cell">
                          <span>{{ record.confidence }}%</span>
                          <div><i :style="{ width: `${record.confidence || 0}%` }"></i></div>
                        </div>
                      </td>
                      <td><span class="status" :class="record.statusTone">{{ healingStatusText(record.status) }}</span></td>
                      <td><span class="status" :class="record.verifyStatusTone">{{ healingVerifyStatusText(record.verifyStatus) }}</span></td>
                      <td>{{ record.updatedAt }}</td>
                    </tr>
                  </tbody>
                </table>
                <div v-if="!filteredHealingRecords.length" class="empty-state">暂无匹配的自愈记录。</div>
              </section>

              <aside class="healing-detail-panel">
                <div v-if="selectedHealingRecord" class="healing-detail-stack">
                  <div class="panel-head compact">
                    <div>
                      <h2>{{ selectedHealingRecord.taskName }}</h2>
                      <p>{{ selectedHealingRecord.scenarioName }} / {{ selectedHealingRecord.envName }} / {{ selectedHealingRecord.failureTime }}</p>
                    </div>
                    <div class="healing-status-pair">
                      <span class="status" :class="selectedHealingRecord.statusTone">{{ healingStatusText(selectedHealingRecord.status) }}</span>
                      <span class="status" :class="selectedHealingRecord.verifyStatusTone">{{ healingVerifyStatusText(selectedHealingRecord.verifyStatus) }}</span>
                    </div>
                  </div>

                  <section class="healing-failure-summary">
                    <div>
                      <span>失败步骤</span>
                      <strong>{{ selectedHealingRecord.failedStepId }}</strong>
                    </div>
                    <div>
                      <span>失败类型</span>
                      <strong>{{ selectedHealingRecord.failureTypeLabel }}</strong>
                    </div>
                    <div>
                      <span>影响范围</span>
                      <strong>{{ selectedHealingRecord.impactScope }}</strong>
                    </div>
                    <p>{{ selectedHealingRecord.failureSummary }}</p>
                  </section>

                  <div class="healing-evidence-grid">
                    <section class="healing-screenshot-panel">
                      <div class="browser-bar">
                        <span class="dot"></span><span class="dot"></span><span class="dot"></span>
                        <strong>{{ selectedHealingRecord.screenshot || 'failure-screenshot' }}</strong>
                      </div>
                      <div class="healing-fake-page">
                        <div class="healing-fake-nav"></div>
                        <div class="healing-fake-form">
                          <strong>{{ selectedHealingRecord.failureTypeLabel }}</strong>
                          <span>{{ selectedHealingRecord.oldSelector }}</span>
                          <div class="healing-fake-input broken"></div>
                          <div class="healing-fake-input"></div>
                          <button class="btn primary" type="button" disabled>登录</button>
                        </div>
                      </div>
                    </section>

                    <section class="healing-dom-diff-panel">
                      <div class="healing-panel-title">
                        <strong>DOM Diff</strong>
                        <span>{{ selectedHealingRecord.oldSelector }} → {{ selectedHealingRecord.recommendedSelector }}</span>
                      </div>
                      <pre v-if="healingDomDiffLines.length" class="healing-diff-code"><code
                        v-for="line in healingDomDiffLines"
                        :key="line.id"
                        :class="line.type"
                      >{{ line.content }}</code></pre>
                      <div v-else class="empty-state">暂无 DOM 差异。</div>
                    </section>
                  </div>

                  <section class="healing-ai-reason-panel">
                    <div class="healing-panel-title">
                      <strong>AI 原因判断</strong>
                      <span>{{ selectedHealingRecord.confidence }}% 置信度</span>
                    </div>
                    <p>{{ selectedHealingRecord.aiReason }}</p>
                    <div class="healing-selector-compare">
                      <label><span>旧定位</span><code>{{ selectedHealingRecord.oldSelector }}</code></label>
                      <label><span>推荐定位</span><code>{{ selectedHealingRecord.recommendedSelector }}</code></label>
                    </div>
                  </section>

                  <section class="healing-suggestion-list">
                    <div class="healing-panel-title">
                      <strong>修复建议</strong>
                      <span>{{ selectedHealingRecord.suggestions?.length || 0 }} 条建议</span>
                    </div>
                    <label
                      v-for="suggestion in selectedHealingRecord.suggestions"
                      :key="suggestion.id"
                      class="healing-suggestion-item"
                      :class="{ selected: selectedHealingSuggestionId === suggestion.id }"
                    >
                      <input v-model="selectedHealingSuggestionId" type="radio" :value="suggestion.id">
                      <div>
                        <strong>{{ suggestion.title }}</strong>
                        <p>{{ suggestion.description }}</p>
                        <div class="healing-suggestion-meta">
                          <span class="status" :class="suggestion.statusTone">{{ healingSuggestionStatusText(suggestion.status) }}</span>
                          <span>{{ suggestion.confidence }}% 置信度</span>
                          <span>{{ suggestion.autoApplicable ? '支持自动修复' : '需人工确认' }}</span>
                        </div>
                      </div>
                    </label>
                    <div v-if="!selectedHealingRecord.suggestions?.length" class="empty-state">暂无可应用建议。</div>
                    <div class="healing-actions">
                      <label class="check-row"><input v-model="healingAutoRepairEnabled" type="checkbox">自动修复后立即发起验证</label>
                      <button class="btn" type="button" :disabled="healingBusy || !selectedHealingSuggestion" @click="applySelectedHealingSuggestion">应用所选建议</button>
                      <button class="btn primary" type="button" :disabled="healingBusy || !selectedHealingRecord.suggestions?.length" @click="autoRepairSelectedHealingRecord">自动修复</button>
                    </div>
                  </section>

                  <section class="healing-verify-result-panel">
                    <div class="healing-panel-title">
                      <strong>回放验证</strong>
                      <span class="status" :class="selectedHealingRecord.verifyStatusTone">{{ healingVerifyStatusText(selectedHealingRecord.verifyStatus) }}</span>
                    </div>
                    <div class="healing-verify-grid">
                      <label><span>修复 DSL 版本</span><strong>{{ selectedHealingRecord.createdDslVersion || '待生成' }}</strong></label>
                      <label><span>验证执行任务</span><strong>{{ selectedHealingRecord.verifyExecutionTaskId || '待执行' }}</strong></label>
                      <label><span>应用建议</span><strong>{{ selectedHealingRecord.appliedSuggestionId || '未应用' }}</strong></label>
                      <label><span>历史概览</span><strong>{{ selectedHealingRecord.historySummary }}</strong></label>
                    </div>
                    <div class="healing-actions">
                      <button class="btn" type="button" :disabled="!selectedHealingRecord.createdDslVersion" @click="switchPage('dsl')">打开 DSL 版本</button>
                      <button class="btn primary" type="button" :disabled="healingBusy" @click="verifySelectedHealingRecord">验证修复</button>
                    </div>
                  </section>
                </div>
                <div v-else class="empty-state">选择左侧记录后查看失败分析和修复建议。</div>
              </aside>
            </div>
          </section>
        </section>

        <section v-else-if="activePage === 'report'" class="report-center-page">
          <div v-if="reportCenter.fromFallback" class="notice warn">报告服务暂未连接，当前显示本地种子数据。</div>
          <div v-if="reportList.fromFallback" class="notice warn">报告列表服务暂未连接，当前显示本地种子数据。</div>
          <div v-if="reportError" class="notice bad">{{ reportError }}</div>
          <div v-if="reportMessage" class="notice">{{ reportMessage }}</div>

          <section v-if="reportViewMode === 'list'" class="panel report-shell report-list-shell">
            <div class="panel-head">
              <div>
                <h2>报告中心</h2>
                <p>展示执行中心已生成的场景报告，点击查看报告进入 Allure 风格测试套件。</p>
              </div>
              <div class="toolbar">
                <button class="btn" type="button" :disabled="reportBusy" @click="refreshReportCenter">刷新</button>
                <button class="btn primary" type="button" :disabled="reportBusy || !canExportReport" @click="exportSelectedReport('daily')">生成日报</button>
              </div>
            </div>

            <div class="report-filter-bar">
              <label>
                <span>日期范围</span>
                <select v-model="reportFilters.dateRange" @change="refreshReportCenter">
                  <option v-for="item in reportFilterOptions.dateRangeOptions || []" :key="item.value" :value="item.value">{{ item.label }}</option>
                </select>
              </label>
              <label>
                <span>应用</span>
                <select v-model="reportFilters.appId" @change="refreshReportCenter">
                  <option v-for="item in reportFilterOptions.appOptions || []" :key="item.value" :value="item.value">{{ item.label }}</option>
                </select>
              </label>
              <label>
                <span>环境</span>
                <select v-model="reportFilters.envId" @change="refreshReportCenter">
                  <option v-for="item in reportFilterOptions.envOptions || []" :key="item.value" :value="item.value">{{ item.label }}</option>
                </select>
              </label>
              <label>
                <span>场景</span>
                <select v-model="reportFilters.scenarioId" @change="refreshReportCenter">
                  <option v-for="item in reportFilterOptions.scenarioOptions || []" :key="item.value" :value="item.value">{{ item.label }}</option>
                </select>
              </label>
              <label>
                <span>状态</span>
                <select v-model="reportFilters.status" @change="refreshReportCenter">
                  <option v-for="item in reportFilterOptions.statusOptions || []" :key="item.value" :value="item.value">{{ item.label }}</option>
                </select>
              </label>
            </div>

            <div v-if="reportBusy" class="notice">正在处理报告中心请求...</div>
            <div class="report-list-table-wrap">
              <table class="report-list-table">
                <thead>
                  <tr>
                    <th>场景名称</th>
                    <th>执行中心场景内容</th>
                    <th>环境</th>
                    <th>执行人</th>
                    <th>状态</th>
                    <th>操作栏</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="row in reportListItems" :key="row.reportId || row.executionTaskId">
                    <td>
                      <strong>{{ row.scenarioName }}</strong>
                      <small>{{ row.reportId || row.executionTaskId }}</small>
                    </td>
                    <td>{{ row.scenarioContent }}</td>
                    <td>{{ row.environmentName || row.envId }}</td>
                    <td>{{ row.executor || '-' }}</td>
                    <td><span class="allure-test-status" :class="reportListStatusTone(row)">{{ reportListStatusLabel(row) }}</span></td>
                    <td><button class="link" type="button" :disabled="reportBusy || !row.reportId" @click="openReportDetail(row)">{{ row.operationLabel || '查看报告' }}</button></td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!reportListItems.length" class="empty-state">暂无执行中心生成的场景报告。</div>
            </div>
          </section>

          <template v-else>
            <div class="allure-report-page">
              <section class="allure-report-header">
                <div>
                  <span>{{ selectedReportDetail?.scenarioName || 'AI TestPilot' }}</span>
                  <h1>Allure Report</h1>
                  <p>{{ selectedReportDetail?.scenarioContent || '执行中心场景报告' }}</p>
                </div>
                <div class="allure-report-header-actions">
                  <strong>{{ selectedReportDetail?.passRate || reportListPassRate + '%' }}</strong>
                  <span>{{ selectedReportDetail?.statusLabel || 'Pass Rate' }}</span>
                  <button class="btn" type="button" @click="backToReportList">返回列表</button>
                </div>
              </section>

              <div class="allure-status-strip">
                <article v-for="card in allureStatusCards" :key="card.key" :class="['allure-status-card', card.tone]">
                  <span>{{ card.label }}</span>
                  <strong>{{ card.value }}</strong>
                  <small>{{ card.detail }} / {{ card.percentage }}</small>
                </article>
              </div>
            </div>

            <section class="allure-testcase-table report-allure-detail">
              <div class="report-panel-title">
                <strong>Suites</strong>
                <span>{{ allureTestCaseRows.length }} 条执行明细</span>
              </div>
              <div class="allure-suite-view">
                <aside class="allure-suite-tree">
                  <div class="allure-suite-toolbar">
                    <input v-model.trim="allureSuiteSearch" placeholder="搜索测试套、脚本节点、case" type="search">
                    <span>order</span>
                    <button class="icon-btn" type="button" title="刷新报告" @click="refreshSelectedReportDetail">↻</button>
                  </div>
                  <div v-for="suite in allureSuiteTree" :key="suite.id" class="allure-suite-group">
                    <div class="allure-suite-node root">
                      <span class="allure-tree-toggle">⌄</span>
                      <strong>{{ suite.name }}</strong>
                      <div class="allure-suite-counts">
                        <i class="failed">{{ suite.counts.failed }}</i>
                        <i class="passed">{{ suite.counts.passed }}</i>
                        <i class="broken">{{ suite.counts.broken }}</i>
                        <i class="skipped">{{ suite.counts.skipped }}</i>
                      </div>
                    </div>
                    <div v-for="group in suite.groups" :key="group.id" class="allure-suite-branch">
                      <div class="allure-suite-node branch">
                        <span class="allure-tree-toggle">⌄</span>
                        <span class="allure-folder-icon">▣</span>
                        <strong>{{ group.name }}</strong>
                        <small>{{ group.subtitle }}</small>
                        <div class="allure-suite-counts">
                          <i class="failed">{{ group.counts.failed }}</i>
                          <i class="passed">{{ group.counts.passed }}</i>
                          <i class="broken">{{ group.counts.broken }}</i>
                          <i class="skipped">{{ group.counts.skipped }}</i>
                        </div>
                      </div>
                      <div
                        v-for="row in group.cases"
                        :key="row.id"
                        class="allure-suite-case"
                        :class="{ active: selectedAllureSuiteCase?.id === row.id }"
                        role="button"
                        tabindex="0"
                        @click="selectAllureSuiteCase(row)"
                        @keyup.enter="selectAllureSuiteCase(row)"
                        @keyup.space.prevent="selectAllureSuiteCase(row)"
                      >
                        <span class="allure-case-status-dot" :class="row.tone"></span>
                        <strong>{{ row.name }}</strong>
                        <small>{{ row.reason }}</small>
                        <em>{{ row.duration }}</em>
                      </div>
                    </div>
                  </div>
                  <div v-if="!filteredAllureTestCaseRows.length" class="empty-state">暂无匹配的测试套数据。</div>
                </aside>

                <aside class="allure-suite-detail">
                  <template v-if="selectedAllureSuiteCase">
                    <div class="allure-suite-detail-title">
                      <div>
                        <small>{{ selectedAllureSuiteCase.fullName }}</small>
                        <h3>
                          <span class="allure-case-status-dot" :class="selectedAllureSuiteCase.tone"></span>
                          <span class="allure-test-status" :class="selectedAllureSuiteCase.tone">{{ selectedAllureSuiteCase.statusText }}</span>
                          {{ selectedAllureSuiteCase.name }}
                        </h3>
                      </div>
                      <button v-if="selectedAllureSuiteCase.taskId && selectedAllureSuiteCase.taskId !== '-'" class="btn" type="button" @click="openReportExecutionTask(selectedAllureSuiteCase)">查看执行产物</button>
                    </div>
                    <div class="allure-suite-tabs">
                      <button class="tab-btn" :class="{ active: allureSuiteDetailTab === 'overview' }" type="button" @click="allureSuiteDetailTab = 'overview'">Overview</button>
                      <button class="tab-btn" :class="{ active: allureSuiteDetailTab === 'history' }" type="button" @click="allureSuiteDetailTab = 'history'">History</button>
                      <button class="tab-btn" :class="{ active: allureSuiteDetailTab === 'retries' }" type="button" @click="allureSuiteDetailTab = 'retries'">Retries</button>
                    </div>
                    <div v-if="allureSuiteDetailTab === 'overview'" class="allure-suite-overview">
                      <label><span>Severity</span><strong>normal</strong></label>
                      <label><span>Duration</span><strong>{{ selectedAllureSuiteCase.duration }}</strong></label>
                      <label><span>Execution Task</span><strong>{{ selectedAllureSuiteCase.taskId }}</strong></label>
                      <label><span>Report ID</span><strong>{{ selectedAllureSuiteCase.reportId || '未生成' }}</strong></label>
                      <section class="allure-execution-block">
                        <strong>Execution</strong>
                        <div class="allure-test-body">
                          <b>Test body</b>
                          <div v-for="step in selectedAllureSuiteCase.steps" :key="step.id || step.stepNo" class="allure-step-row">
                            <span class="allure-case-status-dot" :class="normalizeAllureTone(step.tone, step.status)"></span>
                            <div>
                              <strong>{{ step.name }}</strong>
                              <small>{{ step.action }}</small>
                              <em v-if="step.errorMessage">{{ step.errorMessage }}</em>
                            </div>
                            <i>{{ step.duration || '-' }}</i>
                          </div>
                        </div>
                      </section>
                      <div class="allure-suite-description">
                        <strong>描述</strong>
                        <p>{{ selectedAllureSuiteCase.reason }}</p>
                      </div>
                      <div class="allure-suite-params">
                        <strong>参数</strong>
                        <div v-for="param in selectedAllureSuiteCaseParameters" :key="param.name">
                          <span>{{ param.name }}:</span>
                          <em>{{ param.value }}</em>
                        </div>
                      </div>
                      <div class="allure-attachment-grid">
                        <strong>Attachments</strong>
                        <article v-for="attachment in selectedAllureSuiteCase.attachments" :key="attachment.name + attachment.ref" class="allure-attachment-card" :class="attachment.type">
                          <div>
                            <strong>{{ attachment.name }}</strong>
                            <span>{{ attachment.ref || attachment.url || attachment.type }}</span>
                          </div>
                          <button v-if="attachment.type === 'image' && canPreviewReportAttachment(attachment)" class="allure-attachment-image" type="button" @click="openReportAttachmentPreview(attachment)">
                            <img :src="reportAttachmentImageSrc(attachment)" :alt="attachment.name">
                          </button>
                          <div v-else-if="attachment.type === 'image'" class="allure-attachment-empty">{{ attachment.ref || '暂无截图文件' }}</div>
                          <video v-else-if="attachment.type === 'video' && attachment.url" controls :src="attachment.url"></video>
                          <pre v-else>{{ attachment.content || '暂无内容' }}</pre>
                        </article>
                      </div>
                    </div>
                    <div v-else-if="allureSuiteDetailTab === 'history'" class="allure-suite-history">
                      <div v-for="item in selectedAllureSuiteCaseHistory" :key="item.label">
                        <span>{{ item.label }}</span>
                        <strong>{{ item.value }}</strong>
                      </div>
                    </div>
                    <div v-else class="allure-suite-history">
                      <div>
                        <span>重试策略</span>
                        <strong>{{ selectedAllureSuiteCase.tone === 'failed' || selectedAllureSuiteCase.tone === 'broken' ? '建议重试 1 次' : '无需重试' }}</strong>
                      </div>
                      <div>
                        <span>最近重试</span>
                        <strong>{{ selectedAllureSuiteCase.reportId ? '已生成执行报告' : '暂无重试记录' }}</strong>
                      </div>
                    </div>
                  </template>
                  <div v-else class="empty-state">请选择左侧测试套中的 testcase。</div>
                </aside>
              </div>
            </section>
          </template>

          <section class="report-export-actions">
            <div>
              <strong>导出报告</strong>
              <span>支持日报、PDF、Excel、HTML 和图片快照。</span>
            </div>
            <div class="toolbar">
              <button class="btn" type="button" :disabled="reportBusy || !canExportReport" @click="exportSelectedReport('pdf')">PDF</button>
              <button class="btn" type="button" :disabled="reportBusy || !canExportReport" @click="exportSelectedReport('excel')">Excel</button>
              <button class="btn" type="button" :disabled="reportBusy || !canExportReport" @click="exportSelectedReport('html')">HTML</button>
              <button class="btn" type="button" :disabled="reportBusy || !canExportReport" @click="exportSelectedReport('image')">图片</button>
            </div>
            <p v-if="reportExportResult">
              {{ reportExportResult.exportId }} / {{ reportExportResult.format }} / {{ reportExportResult.status }}
              <span>{{ reportExportResult.downloadUrl }}</span>
            </p>
          </section>
        </section>

        <section v-else-if="activePage === 'users'" class="user-management-page">
          <UserManagementWorkspace :can-manage="canManageUsers" :can-read-data="canReadData" />
        </section>

        <section v-else-if="activePage === 'settings'" class="settings-page">
          <section class="panel settings-panel">
            <div class="panel-head">
              <div>
                <h2>AI Provider Config</h2>
                <p>Central config for AI recording and AI script assistant. Token is stored on backend and never echoed in plain text.</p>
              </div>
              <button class="btn" type="button" :disabled="settingsBusy" @click="loadAiProviderConfig">Refresh</button>
            </div>
            <form class="panel-body settings-form" @submit.prevent="saveSystemAiProviderConfig">
              <div class="settings-form-grid">
                <label class="field span-2">
                  <span>Model API</span>
                  <input v-model.trim="systemAiProviderForm.apiEndpoint" :disabled="!canManageSettings" placeholder="https://api.openai.com/v1/chat/completions" type="url" required>
                </label>
                <label class="field span-2">
                  <span>API Key / Token</span>
                  <input v-model.trim="systemAiProviderForm.apiToken" :disabled="!canManageSettings" autocomplete="off" placeholder="Leave blank to keep saved token" type="password">
                </label>
                <label class="field">
                  <span>Model</span>
                  <input v-model.trim="systemAiProviderForm.modelName" :disabled="!canManageSettings" placeholder="gpt-4o-mini" required>
                </label>
                <label class="field">
                  <span>Timeout Seconds</span>
                  <input v-model.number="systemAiProviderForm.timeoutSeconds" :disabled="!canManageSettings" min="5" max="300" type="number" required>
                </label>
                <label class="check-row settings-check">
                  <input v-model="systemAiProviderForm.visionEnabled" :disabled="!canManageSettings" type="checkbox">
                  Enable AI vision recording
                </label>
              </div>
              <div v-if="settingsError" class="notice bad">{{ settingsError }}</div>
              <div v-if="settingsMessage" class="notice">{{ settingsMessage }}</div>
              <div class="modal-actions">
                <button class="btn primary" type="submit" :disabled="settingsBusy || !canManageSettings">
                  {{ settingsBusy ? 'Saving...' : 'Save Config' }}
                </button>
              </div>
            </form>
          </section>
        </section>

        <section v-else-if="activePage === 'recordingDetail'" class="task-detail-page">
          <div v-if="recordingError" class="notice bad">{{ recordingError }}</div>
          <div v-if="detailActionMessage" class="notice">{{ detailActionMessage }}</div>
          <div v-if="nativeCodegenLaunch" class="notice notice-action">
            <span>如未看到 Playwright codegen 窗口，请点击打开。</span>
            <button class="btn" type="button" :disabled="!canManageRecording" @click="openNativeCodegenLaunch">打开录制窗口</button>
          </div>

          <div class="detail-hero">
            <button class="icon-btn" title="返回" type="button" @click="backToRecordingList">‹</button>
            <div class="detail-hero-title">
              <input
                v-if="isRecordingDetailEditable"
                v-model.trim="detailDraft.recordingName"
                class="detail-title-input"
                maxlength="128"
              >
              <h2 v-else>{{ selectedRecording?.recordingName || '未选择录制任务' }}</h2>
              <p>{{ selectedRecording?.appName || '-' }} / {{ selectedRecording?.envName || '-' }} / {{ selectedRecording?.id || '-' }}</p>
            </div>
            <span class="status" :class="selectedRecording?.statusTone || 'gray'">
              {{ recordingStatusLabel(selectedRecording) }}
            </span>
            <span class="status gray">{{ detailModeText[recordingDetailMode] }}</span>
            <div class="detail-actions">
              <button
                v-if="selectedRecording?.status === 'draft' && canManageRecording"
                class="btn primary"
                type="button"
                :disabled="recordingBusy || !canManageRecording"
                @click="startSelectedRecording(selectedRecording)"
              >
                开始录制
              </button>
              <button
                v-else-if="selectedRecording?.status === 'recording' && canManageRecording"
                class="btn primary"
                type="button"
                :disabled="recordingBusy || !canManageRecording"
                @click="stopSelectedRecording(selectedRecording)"
              >
                停止录制
              </button>
              <button
                v-else-if="canManageRecording"
                class="btn danger"
                type="button"
                :disabled="recordingBusy || !canManageRecording"
                @click="restartSelectedRecording(selectedRecording)"
              >
                重新录制
              </button>
              <button
                v-if="selectedRecording?.status === 'script_review' && !selectedRecording?.scriptConfirmed && canManageRecording"
                class="btn primary"
                type="button"
                :disabled="recordingBusy || !canManageRecording"
                @click="confirmSelectedRecording(selectedRecording)"
              >
                确认脚本
              </button>
              <button
                class="btn primary"
                type="button"
                :disabled="!selectedRecording?.rawRecordingDraft || recordingBusy || !canManageRecording"
                @click="executeSelectedRecordingValidation(selectedRecording)"
              >
                执行验证
              </button>
              <button
                v-if="!isRecordingDetailEditable && canManageRecording"
                class="btn"
                type="button"
                @click="editRawDraft"
              >
                编辑脚本
              </button>
              <button
                v-else-if="canManageRecording"
                class="btn primary"
                type="button"
                @click="saveDetailDraft"
              >
                保存草稿
              </button>
            </div>
          </div>

          <div class="detail-shell">
            <aside class="detail-sidebar">
              <section class="panel detail-card">
                <div class="panel-head compact">
                  <div>
                    <h2>任务基础信息</h2>
                    <p>录制资产的归属、入口和时间</p>
                  </div>
                </div>
                <div class="detail-list">
                  <label>
                    <span>定制脚本</span>
                    <strong>{{ selectedRecording?.stepCount || 0 }} 条</strong>
                  </label>
                  <label>
                    <span>脚本状态</span>
                    <strong>{{ recordingStatusLabel(selectedRecording) }}</strong>
                  </label>
                  <label class="span-2">
                    <span>起始地址</span>
                    <input
                      v-if="isRecordingDetailEditable"
                      v-model.trim="detailDraft.startUrl"
                      class="detail-inline-input"
                      type="url"
                    >
                    <strong v-else>{{ selectedRecording?.startUrl || '-' }}</strong>
                  </label>
                  <label>
                    <span>创建人</span>
                    <strong>QA Lead</strong>
                  </label>
                  <label>
                    <span>浏览器</span>
                    <strong>{{ selectedRecording?.browserType || '-' }}</strong>
                  </label>
                  <label class="span-2 detail-auth-precondition">
                    <span>登录前置器</span>
                    <div class="detail-auth-precondition-control">
                      <input
                        v-model="useValidationAuthPrecondition"
                        type="checkbox"
                        :disabled="!selectedRecording?.authProfileId || recordingBusy || !canManageRecording"
                        aria-label="执行验证使用登录前置器"
                      >
                      <strong>
                        {{ selectedRecording?.authProfileName
                          ? `${selectedRecording.authProfileName} · v${selectedRecording.authProfileVersion} · ${useValidationAuthPrecondition ? '免登录' : '按脚本登录'}`
                          : '未绑定登录态' }}
                      </strong>
                    </div>
                  </label>
                  <label>
                    <span>创建时间</span>
                    <strong>{{ selectedRecording?.createdAt || '-' }}</strong>
                  </label>
                  <label>
                    <span>更新时间</span>
                    <strong>{{ selectedRecording?.updatedAt || '-' }}</strong>
                  </label>
                </div>
              </section>

              <section class="panel detail-card">
                <div class="panel-head compact">
                  <div>
                    <h2>录制状态</h2>
                    <p>产物完整度和失败原因</p>
                  </div>
                </div>
                <div class="status-stack">
                  <div>
                    <span>原始录制稿</span>
                    <strong>{{ selectedRecording?.rawRecordingDraft ? '已保存' : '未生成' }}</strong>
                  </div>
                  <div>
                    <span>Pytest 代码</span>
                    <strong>{{ selectedRecording?.pytestCode ? '已生成' : '未生成' }}</strong>
                  </div>
                  <div>
                    <span>脚本确认</span>
                    <strong>{{ selectedRecording?.scriptConfirmed ? '已确认' : '待确认' }}</strong>
                  </div>
                  <div>
                    <span>DSL 产物</span>
                    <strong>{{ selectedRecording?.dslScriptId || '待生成' }}</strong>
                  </div>
                  <div v-if="selectedRecording?.recordingMode === 'ai'">
                    <span>AI 自动执行</span>
                    <strong>{{ aiExecutionStatusLabel }}</strong>
                  </div>
                  <div v-if="selectedRecording?.failureReason">
                    <span>失败原因</span>
                    <strong>{{ selectedRecording.failureReason }}</strong>
                  </div>
                </div>
              </section>
            </aside>

            <div class="detail-main">
              <section
                v-if="selectedRecording?.recordingMode === 'ai' && selectedRecording?.naturalLanguageScriptYaml"
                class="panel detail-card ai-yaml-script-card"
              >
                <div class="panel-head compact">
                  <div>
                    <h2>上传的 YAML 脚本</h2>
                    <p>AI 录制使用的自然语言步骤原文</p>
                  </div>
                  <span class="status orange">AI</span>
                </div>
                <pre class="code-block ai-yaml-script">{{ selectedAiYamlScript }}</pre>
              </section>

              <section
                v-if="selectedRecording?.recordingMode === 'ai'"
                class="panel detail-card ai-execution-card"
              >
                <div class="panel-head compact">
                  <div>
                    <h2>AI 自动执行</h2>
                    <p>AI Playwright 驱动器会读取 YAML 和模型 API，自动执行自然语言步骤。</p>
                  </div>
                  <span class="status" :class="aiExecutionStatusTone">{{ aiExecutionStatusLabel }}</span>
                </div>
                <div class="ai-execution-grid">
                  <label>
                    <span>执行状态</span>
                    <strong>{{ selectedRecording?.aiExecutionStatus || 'pending' }}</strong>
                  </label>
                  <label>
                    <span>执行脚本</span>
                    <strong class="ai-execution-path">{{ selectedRecording?.aiExecutionScriptPath || '待生成' }}</strong>
                  </label>
                  <label>
                    <span>执行日志</span>
                    <strong class="ai-execution-path">{{ selectedRecording?.aiExecutionLogPath || '待生成' }}</strong>
                  </label>
                  <label class="span-2">
                    <span>启动命令</span>
                    <strong class="ai-execution-path">{{ selectedRecording?.aiExecutionCommand || '待启动' }}</strong>
                  </label>
                </div>
                <div v-if="selectedRecording?.aiExecutionMessage" class="notice">
                  {{ selectedRecording.aiExecutionMessage }}
                </div>
              </section>

              <section class="panel detail-card raw-draft-section">
                <button
                  class="raw-draft-accordion"
                  type="button"
                  :aria-label="rawDraftExpanded ? '收起原稿' : '展开原稿'"
                  :title="rawDraftExpanded ? '收起原稿' : '展开原稿'"
                  @click="rawDraftExpanded = !rawDraftExpanded"
                >
                  <span class="raw-draft-label">
                    <span class="raw-draft-index">1</span>
                    <span class="raw-draft-spark" aria-hidden="true">✨</span>
                    <span class="raw-draft-title">原始录制稿</span>
                  </span>
                  <span class="raw-draft-chevron" aria-hidden="true">{{ rawDraftExpanded ? '⌃' : '⌄' }}</span>
                </button>
                <div v-if="rawDraftExpanded" class="raw-draft-code">
                  <div>
                    <div class="code-title">Playwright codegen / Python</div>
                    <textarea
                      v-if="isRecordingDetailEditable"
                      v-model="detailDraft.rawRecordingDraft"
                      class="code-textarea"
                      spellcheck="false"
                    ></textarea>
                    <pre v-else class="code-block">{{ selectedRawRecordingDraft }}</pre>
                  </div>
                </div>
              </section>

              <section class="panel detail-card validation-section">
                <div class="panel-head compact">
                  <div>
                    <h2>执行验证</h2>
                    <p>按原始录制稿逐步校验，并在右侧回显最终截图。</p>
                  </div>
                  <span class="status" :class="detailValidationStats.failed ? 'bad' : detailValidationStats.total ? 'ok' : 'gray'">
                    {{ detailValidationStats.total ? `通过 ${detailValidationStats.passed} / 失败 ${detailValidationStats.failed}` : '待验证' }}
                  </span>
                </div>
                <div class="validation-layout">
                  <div class="validation-console">
                    <pre class="code-block validation-output">{{ detailValidationOutput }}</pre>
                    <div class="validation-result-list">
                      <div
                        v-if="!recordingValidation.results.length"
                        class="validation-result-empty"
                      >
                        点击上方“执行验证”后，将按脚本步骤展示通过或失败。
                      </div>
                      <div
                        v-for="result in recordingValidation.results"
                        :key="`${result.index}-${result.title}`"
                        class="validation-result-row"
                        :class="result.status"
                      >
                        <span class="validation-result-index">{{ result.index }}</span>
                        <div>
                          <strong>{{ result.title }}</strong>
                          <span>{{ result.target || selectedRecording?.startUrl || '-' }}</span>
                          <small>{{ result.evidence }} · {{ result.duration }}</small>
                        </div>
                        <span class="status" :class="result.status === 'passed' ? 'ok' : 'bad'">{{ result.statusText }}</span>
                      </div>
                    </div>
                  </div>

                  <div class="final-screenshot-card validation-preview">
                    <div class="final-screenshot-head">
                      <div>
                        <strong>最终校验截图</strong>
                        <span>{{ finalValidationScreenshot.capturedAt || '-' }}</span>
                      </div>
                      <div class="validation-stats">
                        <span class="status ok">通过 {{ detailValidationStats.passed }}</span>
                        <span class="status bad">失败 {{ detailValidationStats.failed }}</span>
                      </div>
                    </div>
                    <div class="final-screenshot-frame" :class="{ failed: detailValidationStats.failed > 0 }">
                      <img
                        v-if="hasFinalValidationScreenshot"
                        class="final-screenshot-image"
                        :src="finalValidationScreenshot.dataUrl"
                        :alt="`${finalValidationScreenshot.title || '最终校验截图'} - ${finalValidationScreenshot.target || selectedRecording?.startUrl || ''}`"
                        role="button"
                        tabindex="0"
                        title="点击放大查看完整截图"
                        @click="openImagePreview(finalValidationScreenshot)"
                        @keydown.enter.prevent="openImagePreview(finalValidationScreenshot)"
                        @keydown.space.prevent="openImagePreview(finalValidationScreenshot)"
                      >
                      <div v-else class="final-screenshot-empty">
                        <strong>最终截图未生成</strong>
                        <span>请重新执行验证，或查看左侧控制台的 AITESTPILOT_SCREENSHOT_FAILED 日志。</span>
                      </div>
                      <div class="final-screenshot-caption">
                        <strong>{{ finalValidationScreenshot.title }}</strong>
                        <span class="final-screenshot-target">{{ finalValidationScreenshot.target || '暂无最终目标' }}</span>
                        <em>{{ finalValidationScreenshot.ref || 'validation-screenshot.png' }}</em>
                      </div>
                    </div>

                    <div class="final-screenshot-actions">
                      <div>
                        <strong>执行验证视频</strong>
                        <span>{{ recordingValidation.validationVideoPath || '真实回放视频未生成' }}</span>
                      </div>
                      <button
                        v-if="!isSelectedVideoPlaying"
                        class="btn"
                        type="button"
                        :disabled="!recordingValidation.results.length || !selectedRecording?.rawRecordingDraft || recordingBusy || !canManageRecording"
                        @click="playSelectedValidationVideo(selectedRecording)"
                      >
                        回放视频
                      </button>
                      <button
                        v-else
                        class="btn"
                        type="button"
                        @click="stopSelectedRecordingVideo"
                      >
                        暂停
                      </button>
                    </div>
                    <div v-if="isSelectedVideoPlaying" class="final-video-player">
                      <div class="video-frame-body" :class="{ playing: isSelectedVideoPlaying }">
                        <video
                          v-if="isSelectedVideoPlaying && recordingVideoPlayback.videoUrl"
                          ref="recordingVideoElement"
                          class="recording-playback-video"
                          :src="recordingVideoPlayback.videoUrl"
                          controls
                          autoplay
                          muted
                          playsinline
                          @ended="stopSelectedRecordingVideo"
                        ></video>
                        <div
                          v-if="isSelectedVideoPlaying && (!recordingVideoPlayback.videoUrl || recordingVideoPlayback.fallback)"
                          class="recording-video-fallback validation-video-fallback"
                        >
                          <strong>真实回放视频未生成</strong>
                          <span>请重新执行验证，系统会在无头 Chromium 完成回放后保存 WebM 视频。</span>
                        </div>
                        <div class="video-playing-badge">
                          <strong>正在回放视频</strong>
                          <span>{{ recordingVideoPlayback.startedAt }}</span>
                        </div>
                        <button
                          v-if="!recordingVideoPlayback.videoUrl && !recordingVideoPlayback.fallback"
                          class="video-play-button"
                          type="button"
                          aria-label="回放视频"
                          disabled
                        ></button>
                        <div class="video-playback-progress"><i></i></div>
                      </div>
                    </div>
                  </div>
                </div>
                <div class="check-strip">
                  <span
                    v-for="result in recordingValidation.results"
                    :key="`check-${result.index}`"
                    class="status"
                    :class="result.status === 'passed' ? 'ok' : 'bad'"
                  >
                    {{ result.title || result.actionType || '未命名事件' }}：{{ result.statusText }}
                  </span>
                  <span v-if="!recordingValidation.results.length" class="status gray">暂无验证结果</span>
                </div>
              </section>

            </div>
          </div>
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

    <div v-if="imagePreview.open" class="image-preview-backdrop" @click.self="closeImagePreview">
      <section class="image-preview-modal" role="dialog" aria-modal="true" aria-label="截图预览">
        <div class="image-preview-head">
          <div>
            <strong>{{ imagePreview.title || '截图预览' }}</strong>
            <span>{{ imagePreview.target || imagePreview.ref || '完整图片' }}</span>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="closeImagePreview">×</button>
        </div>
        <div class="image-preview-body">
          <img
            class="image-preview-img"
            :src="imagePreview.src"
            :alt="imagePreview.title || '截图预览'"
          >
        </div>
        <div v-if="imagePreview.ref" class="image-preview-caption">{{ imagePreview.ref }}</div>
      </section>
    </div>

    <div v-if="showScriptAssistantModal && canManageRecording" class="modal-backdrop">
      <section class="modal script-assistant-modal" role="dialog" aria-modal="true" aria-label="AI 脚本助手">
        <div class="modal-head script-assistant-head">
          <div class="script-assistant-title">
            <span class="assistant-avatar" aria-label="AI 机器人助手">
              <span class="assistant-robot-icon" aria-hidden="true"></span>
            </span>
            <div>
              <h2>AI 脚本助手</h2>
              <p>{{ scriptAssistantDraft.recordingName || '录制脚本' }}</p>
            </div>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="closeScriptAssistantModal">×</button>
        </div>

        <div class="script-assistant-layout">
          <aside class="script-assistant-chat">
            <div class="script-assistant-conversation">
              <div class="assistant-chat-heading">
                <strong>AI 对话</strong>
                <span>描述修改目标，AI 会直接更新右侧脚本</span>
              </div>
              <div class="assistant-message assistant-welcome">
                <span class="assistant-avatar small" aria-label="AI 机器人助手">
                  <span class="assistant-robot-icon" aria-hidden="true"></span>
                </span>
                <p>已加载原始录制稿。描述需要补充的等待、断言或定位器，右侧会保留可编辑的完整代码。</p>
              </div>
              <div class="assistant-chat-row assistant-chat-intro">
                <span class="assistant-avatar small" aria-label="AI 机器人助手">
                  <i class="assistant-robot-icon" aria-hidden="true"></i>
                </span>
                <div class="assistant-chat-bubble assistant-chat-bubble-primary">
                  <strong>{{ scriptAssistantDraft.status === 'thinking' ? '正在分析脚本修改要求' : '脚本已就绪，可开始优化' }}</strong>
                  <span>{{ scriptAssistantDraft.recordingName || '当前录制脚本' }}</span>
                </div>
              </div>
              <div
                v-for="message in scriptAssistantDraft.messages"
                :key="message.id"
                class="assistant-chat-row"
                :class="{ user: message.role === 'user' }"
              >
                <span v-if="message.role === 'assistant'" class="assistant-avatar small" aria-label="AI 机器人助手">
                  <i class="assistant-robot-icon" aria-hidden="true"></i>
                </span>
                <div
                  class="assistant-chat-bubble"
                  :class="[
                    message.role === 'user' ? 'assistant-chat-bubble-user' : 'assistant-chat-bubble-assistant',
                    { 'assistant-chat-bubble-thinking': message.state === 'thinking' }
                  ]"
                >
                  <strong>{{ message.title }}</strong>
                  <span>{{ message.content }}</span>
                </div>
              </div>
            </div>

            <div class="script-assistant-compose">
              <label class="assistant-input">
                <textarea
                  v-model="scriptAssistantDraft.instruction"
                  aria-label="输入脚本修改要求"
                  placeholder="描述你想补充的等待、断言、定位器或数据处理..."
                  spellcheck="false"
                ></textarea>
              </label>
              <input
                ref="scriptAssistantScreenshotInput"
                class="import-file-input"
                type="file"
                accept="image/*"
                @change="handleScriptAssistantScreenshotFile"
              >
              <div v-if="scriptAssistantDraft.screenshotName" class="script-assistant-attachment">
                <strong>{{ scriptAssistantDraft.screenshotName }}</strong>
                <span>{{ scriptAssistantDraft.screenshotSize }}</span>
              </div>
              <div v-if="scriptAssistantDraft.assertionScopeExpanded" class="script-assistant-attachment">
                <strong>断言范围已扩展</strong>
                <span>点击发送生成修改</span>
              </div>
              <div class="assistant-chat-actions" aria-label="AI 脚本助手操作区">
                <button class="btn" type="button" @click="triggerScriptAssistantScreenshotPicker">添加截图</button>
                <button class="btn" type="button" @click="extendScriptAssistantAssertionScope">扩展当前断言范围</button>
                <button class="btn primary" type="button" :disabled="scriptAssistantDraft.status === 'thinking' || !canManageRecording" @click="sendScriptAssistantInstruction">发送</button>
              </div>
            </div>
          </aside>

          <section class="script-assistant-preview">
            <div class="script-preview-head">
              <div>
                <h3>修改预览</h3>
                <p>在特征匹配稳定度接近 100% 后增加等待，再继续执行关键操作和结果断言。</p>
              </div>
              <div class="script-preview-actions">
                <button class="btn" type="button" @click="copyScriptAssistantPatch">复制代码</button>
                <button
                  class="btn"
                  type="button"
                  :class="{ primary: scriptAssistantDraft.previewMode === 'diff' }"
                  @click="scriptAssistantDraft.previewMode = 'diff'"
                >
                  Diff
                </button>
                <button
                  class="btn"
                  type="button"
                  :class="{ primary: scriptAssistantDraft.previewMode === 'full' }"
                  @click="scriptAssistantDraft.previewMode = 'full'"
                >
                  全文
                </button>
              </div>
            </div>
            <div class="script-assistant-review-state">
              <div>
                <span class="script-assistant-state-dot" aria-hidden="true"></span>
                <strong>{{ scriptAssistantDraft.status === 'thinking' ? '正在生成修改建议' : '脚本修改预览已准备' }}</strong>
                <span>保留原始脚本，应用后才会覆盖录制稿。</span>
              </div>
              <em>{{ scriptAssistantDraft.previewMode === 'diff' ? '差异视图' : '完整代码' }}</em>
            </div>
            <div class="script-assistant-review-checks">
              <span class="script-assistant-review-check ok">原始录制稿已加载</span>
              <span class="script-assistant-review-check pending">请确认修改后再应用</span>
            </div>
            <div class="assistant-script-edit-hint">
              <strong>{{ scriptAssistantDraft.status === 'thinking' ? 'AI 正在写入脚本预览' : 'AI 生成内容会直接写入下方脚本' }}</strong>
              <span>可继续手动补充、删除或调整 AI 添加的注释和脚本行。</span>
            </div>
            <div class="script-assistant-warning">
              当前进度已命中一个“100%”的文本，若页面同时出现多个无关进度文本，建议补充更稳定的定位器或断言。
            </div>
            <div v-if="scriptAssistantDraft.diffText" class="script-assistant-diff">{{ scriptAssistantDraft.diffText }}</div>
            <div v-if="scriptAssistantDraft.riskTips.length" class="script-assistant-tips">
              <span v-for="tip in scriptAssistantDraft.riskTips" :key="tip">{{ tip }}</span>
            </div>
            <div class="script-assistant-preview-editor">
              <textarea
                v-model="scriptAssistantDraft.patchedScript"
                class="script-assistant-code"
                spellcheck="false"
              ></textarea>
            </div>
          </section>
        </div>

        <div class="modal-actions script-assistant-footer">
          <p>{{ scriptAssistantDraft.applied ? '修改已应用到当前原始录制稿。' : '请确认右侧代码后应用修改。' }}</p>
          <div>
            <button class="btn" type="button" @click="closeScriptAssistantModal">关闭</button>
            <button
              class="btn primary"
              type="button"
              :disabled="scriptAssistantDraft.status === 'thinking' || scriptAssistantDraft.patchedScript === scriptAssistantDraft.originalScript || !canManageRecording"
              @click="applyScriptAssistantPatch"
            >
              应用修改
            </button>
            <span class="status gray">{{ scriptAssistantDraft.applied ? '已应用' : '待应用' }}</span>
          </div>
        </div>
      </section>
    </div>

    <div v-if="showManualModal && canManageRecording" class="modal-backdrop">
      <form class="modal" @submit.prevent="submitManualRecording">
        <div class="modal-head">
          <div>
            <h2>手动操作录制</h2>
            <p>创建录制会话并启动浏览器，停止后保留完整视频和原始录制稿。</p>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="closeManualModal">×</button>
        </div>

        <div class="modal-body grid cols-2">
          <label class="field">
            <span>被测应用</span>
            <select v-model="manualForm.appId" required @change="resetManualAuthProfileSelection">
              <option v-for="item in recordingApplicationOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <label class="field">
            <span>执行环境</span>
            <select v-model="manualForm.envId" required @change="resetManualAuthProfileSelection">
              <option v-for="item in recordingEnvironmentOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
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
          <label class="field">
            <span>登录前置器</span>
            <select v-model="manualForm.authProfileId">
              <option value="">不使用登录态</option>
              <option v-for="profile in recordingAuthProfileOptions" :key="profile.id" :value="profile.id">
                {{ profile.name }} · {{ profile.role }} · v{{ profile.version }}
              </option>
            </select>
            <small>{{ recordingAuthProfileOptions.length ? '启动录制时自动加载所选登录状态。' : '当前应用和环境暂无可用登录态。' }}</small>
          </label>
          <div class="field span-2">
            <span>捕获策略</span>
            <div class="recording-video-card manual-recording-video">
              <div class="video-frame">
                <div class="video-frame-top">
                  <span>完整视频</span>
                  <strong>停止录制后生成</strong>
                </div>
                <div class="video-frame-body">
                  <button class="video-play-button" type="button" disabled aria-label="录制完成后回放视频"></button>
                </div>
              </div>
              <div class="video-meta">
                <strong>完整视频</strong>
                <span>创建并停止录制后，将在任务详情中看到录制视频并点击回放。</span>
              </div>
            </div>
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

    <div v-if="showImportModal && canManageRecording" class="modal-backdrop">
      <form class="modal artifact-modal" @submit.prevent="submitImportRecording">
        <div class="modal-head">
          <div>
            <h2>导入录制</h2>
            <p>导入 Playwright codegen 最终保留的 Python/Pytest 原始录制稿，进入脚本确认状态。</p>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="closeImportModal">×</button>
        </div>

        <div class="modal-body grid cols-2">
          <label class="field">
            <span>被测应用</span>
            <select v-model="importForm.appId" required>
              <option v-for="item in recordingApplicationOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <label class="field">
            <span>执行环境</span>
            <select v-model="importForm.envId" required>
              <option v-for="item in recordingEnvironmentOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <label class="field span-2">
            <span>录制名称</span>
            <input v-model.trim="importForm.recordingName" maxlength="128" required>
          </label>
          <label class="field span-2">
            <span>起始 URL</span>
            <input v-model.trim="importForm.startUrl" type="url" required>
          </label>
          <label class="field">
            <span>浏览器</span>
            <select v-model="importForm.browserType" required>
              <option v-for="item in browserOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <div class="field span-2 import-file-picker">
            <span>脚本文件</span>
            <input
              ref="importFileInput"
              class="import-file-input"
              type="file"
              accept=".py,.json,.yaml,.yml"
              @change="handleImportScriptFile"
            >
            <div class="import-file-card">
              <button class="btn" type="button" :disabled="recordingBusy" @click="triggerImportFilePicker">添加脚本文件</button>
              <div>
                <strong>支持 Python、JSON、YAML 脚本稿</strong>
                <small>.py / .json / .yaml / .yml，选择后自动填入原始录制稿。</small>
              </div>
            </div>
            <div v-if="selectedImportFile" class="import-file-meta">
              <strong>{{ selectedImportFile.name }}</strong>
              <span>{{ selectedImportFile.format }} · {{ selectedImportFile.size }}</span>
            </div>
          </div>
          <label class="field span-2">
            <span>原始录制稿</span>
            <textarea v-model="importForm.rawRecordingDraft" class="code-textarea" spellcheck="false" required></textarea>
          </label>
          <div v-if="recordingError" class="notice bad span-2">{{ recordingError }}</div>
        </div>

        <div class="modal-actions">
          <button class="btn" type="button" :disabled="recordingBusy" @click="closeImportModal">取消</button>
          <button class="btn primary" type="submit" :disabled="recordingBusy">
            {{ recordingBusy ? '导入中...' : '导入并进入确认' }}
          </button>
        </div>
      </form>
    </div>

    <div v-if="showAiModal && canManageRecording" class="modal-backdrop">
      <form class="modal artifact-modal" @submit.prevent="submitAiRecording">
        <div class="modal-head">
          <div>
            <h2>AI 录制</h2>
            <p>按 MVP 闭环自动完成元素摸底、测试点生成、DSL 草稿、Dry Run、审核和发布。</p>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="closeAiModal">×</button>
        </div>

        <div class="modal-body grid cols-2">
          <label class="field">
            <span>被测应用</span>
            <select v-model="aiForm.appId" required @change="resetAiAuthProfileSelection">
              <option v-for="item in recordingApplicationOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <label class="field">
            <span>执行环境</span>
            <select v-model="aiForm.envId" required @change="resetAiAuthProfileSelection">
              <option v-for="item in recordingEnvironmentOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>
          <label class="field span-2">
            <span>业务目标</span>
            <textarea v-model.trim="aiForm.businessGoal" required></textarea>
          </label>
          <div class="field span-2 import-file-picker ai-natural-language-import">
            <span>自然语言脚本</span>
            <input
              ref="aiNaturalLanguageFileInput"
              class="import-file-input"
              type="file"
              accept=".yaml,.yml"
              @change="handleAiNaturalLanguageScriptFile"
            >
            <div class="import-file-card">
              <div>
                <strong>导入 YAML，让 AI 视觉模型按自然语言录制</strong>
                <small>支持 .yaml / .yml，导入后会自动预填业务目标、目标 URL 和安全边界。</small>
              </div>
              <div class="ai-natural-language-actions">
                <button class="btn" type="button" :disabled="recordingBusy" @click="downloadAiNaturalLanguageTemplate">下载模板</button>
                <button class="btn primary" type="button" :disabled="recordingBusy" @click="triggerAiNaturalLanguageFilePicker">导入 YAML</button>
              </div>
            </div>
            <div v-if="selectedAiNaturalLanguageFile" class="import-file-meta">
              <strong>{{ selectedAiNaturalLanguageFile.name }}</strong>
              <span>{{ selectedAiNaturalLanguageFile.format }} · {{ selectedAiNaturalLanguageFile.size }}</span>
            </div>
          </div>
          <label class="ai-natural-language-preview">
            <span>自然语言脚本预览</span>
            <textarea v-model="aiForm.naturalLanguageScriptYaml" spellcheck="false" @blur="applyAiNaturalLanguageYaml()"></textarea>
          </label>
          <label class="field">
            <span>执行模式</span>
            <select v-model="aiForm.executionMode" required>
              <option value="ai">AI</option>
              <option value="mock">模拟</option>
            </select>
          </label>
          <section v-if="aiForm.executionMode === 'ai'" class="ai-provider-config">
            <label class="field">
              <span>AI API</span>
              <input v-model.trim="aiForm.aiApiEndpoint" placeholder="https://api.openai.com/v1/chat/completions" type="url">
            </label>
            <label class="field">
              <span>Token</span>
              <input v-model.trim="aiForm.aiApiToken" autocomplete="off" placeholder="请输入 AI API Token" type="password">
            </label>
          </section>
          <label class="field span-2">
            <span>目标 URL</span>
            <input v-model.trim="aiForm.startUrl" type="url" required>
          </label>
          <label class="field span-2">
            <span>登录前置器</span>
            <select v-model="aiForm.authProfileId">
              <option value="">不使用登录态</option>
              <option v-for="profile in aiRecordingAuthProfileOptions" :key="profile.id" :value="profile.id">
                {{ profile.name }} · {{ profile.role }} · v{{ profile.version }}
              </option>
            </select>
            <small>{{ aiRecordingAuthProfileOptions.length ? 'AI 录制和执行验证时自动加载所选登录状态。' : '当前应用和环境暂无可用登录态。' }}</small>
          </label>
          <label class="field span-2">
            <span>允许范围</span>
            <textarea v-model="aiForm.allowScope" required></textarea>
          </label>
          <label class="field span-2">
            <span>禁止动作</span>
            <textarea v-model="aiForm.deniedActions" required></textarea>
          </label>
          <label class="field">
            <span>账号策略</span>
            <select v-model="aiForm.accountStrategy" required>
              <option value="account_pool">账号池</option>
              <option value="manual">人工提供</option>
              <option value="anonymous">匿名访问</option>
            </select>
          </label>
          <label class="field">
            <span>输出格式</span>
            <select v-model="aiForm.outputFormat" required>
              <option value="json_yaml">JSON + YAML</option>
              <option value="json">JSON</option>
              <option value="yaml">YAML</option>
            </select>
          </label>
          <label class="field">
            <span>最低置信度</span>
            <input v-model.number="aiForm.minConfidence" min="1" max="100" type="number" required>
          </label>
          <div v-if="recordingError" class="notice bad span-2">{{ recordingError }}</div>
        </div>

        <div class="modal-actions">
          <button class="btn" type="button" :disabled="recordingBusy" @click="closeAiModal">取消</button>
          <button class="btn primary" type="submit" :disabled="recordingBusy">
            {{ recordingBusy ? '生成中...' : aiForm.executionMode === 'ai' ? '执行 AI 录制' : '创建 AI 录制' }}
          </button>
        </div>
      </form>
    </div>

    <div v-if="dslVersionsOpen" class="modal-backdrop">
      <section class="modal artifact-modal">
        <div class="modal-head">
          <div>
            <h2>DSL 版本</h2>
            <p>{{ selectedDslScript?.name || '-' }} 的发布历史</p>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="dslVersionsOpen = false">×</button>
        </div>
        <div class="modal-body">
          <div v-if="!dslVersions.length" class="empty-state">暂无已发布版本</div>
          <div v-for="version in dslVersions" :key="version.versionNo" class="version-row">
            <strong>{{ version.versionNo }}</strong>
            <span>{{ version.comment }}</span>
            <small>{{ version.createdAt }} / {{ version.createdBy }}</small>
          </div>
        </div>
      </section>
    </div>

    <div v-if="scenarioVersionsOpen" class="modal-backdrop">
      <section class="modal artifact-modal">
        <div class="modal-head">
          <div>
            <h2>场景版本</h2>
            <p>{{ selectedScenario?.name || '-' }} 的发布历史</p>
          </div>
          <button class="icon-btn" title="关闭" type="button" @click="scenarioVersionsOpen = false">×</button>
        </div>
        <div class="modal-body">
          <div v-if="!scenarioVersions.length" class="empty-state">暂无已发布版本</div>
          <div v-for="version in scenarioVersions" :key="version.versionNo" class="version-row">
            <strong>{{ version.versionNo }}</strong>
            <span>{{ version.comment }}</span>
            <small>{{ version.createdAt }} / {{ version.createdBy }} / {{ version.nodeCount }} 节点 {{ version.edgeCount }} 连线</small>
          </div>
        </div>
      </section>
    </div>

  </div>
</template>
