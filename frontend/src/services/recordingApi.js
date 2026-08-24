import { apiFetch } from './apiClient.js';
import { isApiSessionError } from './apiClient.js';

export const fallbackRecordingCenter = {
  metrics: [
    { label: '总录制数', value: '2', detail: '我的与团队资产', tone: 'blue' },
    { label: '手动操作录制', value: '2', detail: '真实操作采集步骤', tone: 'cyan' },
    { label: 'AI 录制', value: '0', detail: '后续接入智能生成', tone: 'orange' },
    { label: '成功转 DSL', value: '1', detail: '可进入 DSL 设计器', tone: 'green' },
    { label: '失败', value: '1', detail: '保留失败原因与步骤', tone: 'red' }
  ],
  recordings: [
    {
      id: 'rec_901',
      recordingMode: 'manual',
      recordingName: '登录流程录制',
      appId: 'app_001',
      appName: '电商系统',
      envId: 'env_test',
      envName: 'test',
      startUrl: 'https://test.shop.com/login',
      browserType: 'chromium',
      status: 'converted',
      statusTone: 'ok',
      scriptConfirmed: true,
      scriptConfirmedAt: '2026-06-18 10:30',
      recordingVideoStatus: 'ready',
      recordingVideoPath: 'videos/rec_901/full-video.webm',
      stepCount: 5,
      dslScriptId: 'dsl_rec_901',
      dslDraft: `{
  "scriptId": "dsl_rec_901",
  "recordingId": "rec_901",
  "steps": [
    {"action": "navigate", "target": "https://test.shop.com/login", "value": ""},
    {"action": "input", "target": "#username", "value": "admin"},
    {"action": "click", "target": "#loginBtn", "value": ""}
  ]
}`,
      rawRecordingDraft: `# 原始录制稿：Playwright codegen Python/Pytest captured before cleanup
from playwright.sync_api import Page, expect


def test_example(page: Page) -> None:
    page.goto("https://test.shop.com/login")
    page.locator("#username").fill("admin")
    page.locator("#password").fill("******")
    page.locator("#loginBtn").click()
    expect(page).to_have_title("首页")
`,
      pytestCode: `from playwright.sync_api import Page, expect


def test_login_flow(page: Page):
    page.goto("https://test.shop.com/login")
    page.locator("#username").fill("admin")
    page.locator("#password").fill("******")
    page.locator("#loginBtn").click()
    expect(page).to_have_title("首页")
`,
      createdAt: '2026-06-18 10:30',
      steps: [
        { stepIndex: 1, actionType: 'navigate', title: '打开页面', target: 'https://test.shop.com/login', value: '', status: 'ok', screenshotRef: 'screenshots/rec_901/step-01.png', domSnapshotRef: 'dom/rec_901/step-01.html' },
        { stepIndex: 2, actionType: 'input', title: '输入用户名', target: '#username', value: 'admin', status: 'ok', screenshotRef: 'screenshots/rec_901/step-02.png', domSnapshotRef: 'dom/rec_901/step-02.html' },
        { stepIndex: 3, actionType: 'input', title: '输入密码', target: '#password', value: '******', status: 'ok', screenshotRef: 'screenshots/rec_901/step-03.png', domSnapshotRef: 'dom/rec_901/step-03.html' },
        { stepIndex: 4, actionType: 'click', title: '点击登录按钮', target: '#loginBtn', value: '', status: 'warn', screenshotRef: 'screenshots/rec_901/step-04.png', domSnapshotRef: 'dom/rec_901/step-04.html' },
        { stepIndex: 5, actionType: 'assert', title: '断言页面标题', target: 'page_title', value: '首页', status: 'ok', screenshotRef: 'screenshots/rec_901/step-05.png', domSnapshotRef: 'dom/rec_901/step-05.html' }
      ]
    }
  ],
  selectedRecording: null
};

fallbackRecordingCenter.selectedRecording = fallbackRecordingCenter.recordings[0];

function normalizeRecordingCenter(data, fromFallback = false) {
  const recordings = data?.recordings || fallbackRecordingCenter.recordings;
  return {
    ...fallbackRecordingCenter,
    ...data,
    recordings,
    selectedRecording: data?.selectedRecording || recordings[0] || null,
    fromFallback
  };
}

async function unwrap(response) {
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    payload = null;
  }
  if (!response.ok) {
    const error = new Error(payload?.message || `录制接口请求失败：${response.status}`);
    error.status = response.status;
    throw error;
  }
  return payload?.success ? payload.data : payload;
}

async function postJson(fetcher, url, body) {
  return unwrap(await fetcher(url, {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json'
    },
    body: body === undefined ? undefined : JSON.stringify(body)
  }));
}

function valueAsString(value) {
  if (Array.isArray(value)) {
    return value.filter((item) => item !== null && item !== undefined).join('\n').trim();
  }
  return value === null || value === undefined ? '' : String(value).trim();
}

function valueAsList(value) {
  if (Array.isArray(value)) {
    return value.map((item) => valueAsString(item)).filter(Boolean);
  }
  return valueAsString(value).split(/\r?\n/).map((item) => item.trim()).filter(Boolean);
}

function validateAiApiEndpoint(endpoint, startUrl) {
  const apiEndpoint = valueAsString(endpoint);
  if (!apiEndpoint) {
    return apiEndpoint;
  }
  let parsed;
  try {
    parsed = new URL(apiEndpoint);
  } catch (error) {
    throw new Error('AI API 地址格式不正确，请填写模型服务接口地址。');
  }
  if (!['http:', 'https:'].includes(parsed.protocol)) {
    throw new Error('AI API 地址格式不正确，请填写 http 或 https 接口地址。');
  }
  if (parsed.hash || /\/#\//.test(apiEndpoint)) {
    throw new Error('AI API 地址不能填写被测页面地址，请填写模型服务接口地址。');
  }
  const targetUrl = valueAsString(startUrl);
  if (targetUrl) {
    try {
      const target = new URL(targetUrl);
      if (target.host === parsed.host && target.hash) {
        throw new Error('AI API 地址不能填写被测页面地址，请填写模型服务接口地址。');
      }
    } catch (error) {
      if (error?.message?.includes('AI API 地址')) throw error;
    }
  }
  return apiEndpoint;
}

export function buildAiRecordingCreatePayload(input = {}) {
  return {
    appId: input.appId,
    envId: input.envId,
    authProfileId: valueAsString(input.authProfileId),
    businessGoal: valueAsString(input.businessGoal),
    startUrl: valueAsString(input.startUrl),
    allowScope: valueAsList(input.allowScope),
    deniedActions: valueAsList(input.deniedActions),
    naturalLanguageScript: valueAsString(input.naturalLanguageScript) || valueAsString(input.businessGoal),
    naturalLanguageScriptYaml: valueAsString(input.naturalLanguageScriptYaml),
    executionMode: valueAsString(input.executionMode) || 'ai',
    aiApiEndpoint: validateAiApiEndpoint(input.aiApiEndpoint, input.startUrl),
    aiApiToken: valueAsString(input.aiApiToken),
    accountStrategy: valueAsString(input.accountStrategy) || 'account_pool',
    outputFormat: valueAsString(input.outputFormat) || 'json_yaml',
    minConfidence: input.minConfidence ?? 85
  };
}

async function putJson(fetcher, url, body) {
  return unwrap(await fetcher(url, {
    method: 'PUT',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json'
    },
    body: body === undefined ? undefined : JSON.stringify(body)
  }));
}

export async function fetchRecordingCenter(fetcher = apiFetch) {
  try {
    if (typeof fetcher !== 'function') {
      throw new Error('fetch is unavailable');
    }
    const data = await unwrap(await fetcher('/api/recordings', {
      headers: { Accept: 'application/json' }
    }));
    return normalizeRecordingCenter(data, false);
  } catch (error) {
    if (isApiSessionError(error) || error?.status === 401 || error?.status === 403) throw error;
    return normalizeRecordingCenter(fallbackRecordingCenter, true);
  }
}

export async function createAndStartManualRecording(input, fetcher = apiFetch) {
  const createPayload = {
    recordingMode: 'manual',
    appId: input.appId,
    envId: input.envId,
    recordingName: input.recordingName,
    startUrl: input.startUrl,
    browserType: input.browserType || 'chromium',
    capturePolicy: input.capturePolicy || {
      screenshots: 'none',
      domSnapshots: 'none',
      fullVideo: true
    }
  };
  if (input.authProfileId) {
    createPayload.authProfileId = input.authProfileId;
  }
  const created = await postJson(fetcher, '/api/recordings', createPayload);
  return postJson(fetcher, `/api/recordings/${created.id}/start`);
}

export async function importRecordingDraft(input, fetcher = apiFetch) {
  return postJson(fetcher, '/api/recordings/import', {
    appId: input.appId,
    envId: input.envId,
    recordingName: input.recordingName,
    startUrl: input.startUrl,
    browserType: input.browserType || 'chromium',
    sourceFileName: input.sourceFileName || input.fileName || '',
    rawRecordingDraft: input.rawRecordingDraft
  });
}

export async function createAiRecording(input, fetcher = apiFetch) {
  return postJson(fetcher, '/api/ai-recordings', buildAiRecordingCreatePayload(input));
}

export async function fetchAiProviderConfig(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/settings/ai-provider', {
    headers: { Accept: 'application/json' }
  }));
}

export async function saveAiProviderConfig(input, fetcher = apiFetch) {
  return putJson(fetcher, '/api/settings/ai-provider', {
    apiEndpoint: input.apiEndpoint || '',
    apiToken: input.apiToken || '',
    modelName: input.modelName || '',
    timeoutSeconds: Number(input.timeoutSeconds) || 60,
    visionEnabled: input.visionEnabled !== false
  });
}

export async function suggestScriptAssistantPatch(recordingId, input, fetcher = apiFetch) {
  return postJson(fetcher, `/api/recordings/${recordingId}/script-assistant/suggest`, {
    instruction: input.instruction || '',
    originalScript: input.originalScript || '',
    useSystemConfig: input.useSystemConfig !== false,
    apiEndpoint: input.apiEndpoint || '',
    apiToken: input.apiToken || '',
    modelName: input.modelName || ''
  });
}

export async function applyScriptAssistantPatchApi(recordingId, input, fetcher = apiFetch) {
  return postJson(fetcher, `/api/recordings/${recordingId}/script-assistant/apply`, {
    patchedScript: input.patchedScript || ''
  });
}

export async function runAiRecordingMvpFlow(input, fetcher = apiFetch) {
  const created = await createAiRecording(input, fetcher);
  const aiTaskId = created.aiTaskId;
  await postJson(fetcher, `/api/ai-recordings/${aiTaskId}/scan-elements`);
  await postJson(fetcher, `/api/ai-recordings/${aiTaskId}/generate-test-points`);
  await postJson(fetcher, `/api/ai-recordings/${aiTaskId}/test-points/review`, {
    reviewStatus: 'approved',
    comment: '测试点通过'
  });
  await postJson(fetcher, `/api/ai-recordings/${aiTaskId}/generate-dsl`, {
    formatType: input.outputFormat || 'json_yaml'
  });
  await postJson(fetcher, `/api/ai-recordings/${aiTaskId}/dry-run`);
  await postJson(fetcher, `/api/ai-recordings/${aiTaskId}/script-review`, {
    reviewStatus: 'approved'
  });
  return postJson(fetcher, `/api/ai-recordings/${aiTaskId}/publish`);
}

export async function startRecording(id, fetcher = apiFetch) {
  return postJson(fetcher, `/api/recordings/${id}/start`);
}

export async function stopRecording(id, fetcher = apiFetch) {
  return postJson(fetcher, `/api/recordings/${id}/stop`);
}

export async function convertRecordingToDsl(id, fetcher = apiFetch) {
  return postJson(fetcher, `/api/recordings/${id}/convert-dsl`);
}

export async function confirmRecordingScript(id, fetcher = apiFetch) {
  return postJson(fetcher, `/api/recordings/${id}/confirm-script`);
}

export async function replayRecording(id, inputOrFetcher = {}, fetcher = apiFetch) {
  const legacyCall = typeof inputOrFetcher === 'function';
  const requestFetcher = legacyCall ? inputOrFetcher : fetcher;
  const input = legacyCall ? {} : inputOrFetcher || {};
  const structuredInput = Object.prototype.hasOwnProperty.call(input, 'runtimeValues')
    || Object.prototype.hasOwnProperty.call(input, 'useAuthPrecondition');
  const runtimeValues = structuredInput ? input.runtimeValues || {} : input;
  const body = {};
  if (Object.keys(runtimeValues).length) {
    body.runtimeValues = runtimeValues;
  }
  if (structuredInput) {
    body.useAuthPrecondition = input.useAuthPrecondition !== false;
  }
  return postJson(requestFetcher, `/api/recordings/${id}/replay`, body);
}

export async function copyRecording(id, fetcher = apiFetch) {
  return postJson(fetcher, `/api/recordings/${id}/copy`);
}

export async function deleteRecording(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/recordings/${id}`, {
    method: 'DELETE',
    headers: { Accept: 'application/json' }
  }));
}
