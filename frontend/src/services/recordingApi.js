import { apiFetch } from './apiClient.js';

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
      rawRecordingDraft: `// 原始录制稿：Playwright codegen captured before cleanup
import { test, expect } from '@playwright/test';

test('登录流程录制', async ({ page }) => {
  await page.goto('https://test.shop.com/login');
  await page.locator('#username').fill('admin');
  await page.locator('#password').fill('******');
  await page.locator('#loginBtn').click();
  await expect(page).toHaveTitle('首页');
});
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
  if (!response.ok) {
    const error = new Error(`recording api failed: ${response.status}`);
    error.status = response.status;
    throw error;
  }
  const payload = await response.json();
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
    if (error?.status === 401 || error?.status === 403) throw error;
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
      screenshots: 'key_only',
      domSnapshots: 'key_only',
      fullVideo: false
    }
  };
  const created = await postJson(fetcher, '/api/recordings', createPayload);
  return postJson(fetcher, `/api/recordings/${created.id}/start`);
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
