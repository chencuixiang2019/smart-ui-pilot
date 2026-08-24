import test from 'node:test';
import assert from 'node:assert/strict';
import {
  confirmRecordingScript,
  convertRecordingToDsl,
  copyRecording,
  createAndStartManualRecording,
  createAiRecording,
  deleteRecording,
  applyScriptAssistantPatchApi,
  buildAiRecordingCreatePayload,
  fetchAiProviderConfig,
  fetchRecordingCenter,
  importRecordingDraft,
  replayRecording,
  runAiRecordingMvpFlow,
  saveAiProviderConfig,
  suggestScriptAssistantPatch,
  startRecording,
  stopRecording
} from '../src/services/recordingApi.js';

test('fetchRecordingCenter unwraps API summary', async () => {
  const result = await fetchRecordingCenter(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        metrics: [{ label: '总录制数', value: '90' }],
        recordings: [{ id: 'rec_1', recordingName: '登录流程录制' }],
        selectedRecording: null
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.metrics[0].value, '90');
  assert.equal(result.recordings[0].recordingName, '登录流程录制');
});

test('fetchRecordingCenter returns fallback data when API fails', async () => {
  const result = await fetchRecordingCenter(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.ok(result.recordings.length >= 1);
  assert.equal(result.selectedRecording.steps[0].actionType, 'navigate');
  assert.match(result.selectedRecording.rawRecordingDraft, /from playwright\.sync_api import Page, expect/);
  assert.match(result.selectedRecording.rawRecordingDraft, /def test_example\(page: Page\) -> None:/);
  assert.match(result.selectedRecording.rawRecordingDraft, /page\.goto\("https:\/\/test\.shop\.com\/login"\)/);
  assert.doesNotMatch(result.selectedRecording.rawRecordingDraft, /await page\.goto/);
});

test('createAndStartManualRecording posts create then start', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body });
    if (url === '/api/recordings') {
      return {
        ok: true,
        json: async () => ({ success: true, data: { id: 'rec_100', status: 'draft' } })
      };
    }
    return {
      ok: true,
      json: async () => ({ success: true, data: { id: 'rec_100', status: 'recording' } })
    };
  };

  const result = await createAndStartManualRecording({
    appId: 'app_001',
    envId: 'env_test',
    recordingName: '手动操作录制',
    startUrl: 'https://test.shop.com/login',
    browserType: 'chromium',
    authProfileId: 'auth_buyer',
    capturePolicy: { screenshots: 'none', domSnapshots: 'none', fullVideo: true }
  }, fetcher);

  assert.equal(result.status, 'recording');
  assert.deepEqual(JSON.parse(calls[0].body).capturePolicy, {
    screenshots: 'none',
    domSnapshots: 'none',
    fullVideo: true
  });
  assert.equal(JSON.parse(calls[0].body).authProfileId, 'auth_buyer');
  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'POST /api/recordings',
    'POST /api/recordings/rec_100/start'
  ]);
});

test('createAndStartManualRecording exposes readable backend errors', async () => {
  const fetcher = async () => ({
    ok: false,
    status: 409,
    json: async () => ({
      success: false,
      message: '登录态不可用，请重新获取并验证'
    })
  });

  await assert.rejects(
    createAndStartManualRecording({
      appId: 'app_001',
      envId: 'env_test',
      recordingName: '登录态异常录制',
      startUrl: 'https://test.shop.com/orders',
      authProfileId: 'auth_expired'
    }, fetcher),
    /登录态不可用，请重新获取并验证/
  );
});

test('stopRecording and convertRecordingToDsl call lifecycle endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    const converted = url.endsWith('/convert-dsl');
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_100',
          status: converted ? 'converted' : 'script_review',
          dslScriptId: converted ? 'dsl_rec_100' : null
        }
      })
    };
  };

  const stopped = await stopRecording('rec_100', fetcher);
  const converted = await convertRecordingToDsl('rec_100', fetcher);

  assert.equal(stopped.status, 'script_review');
  assert.equal(converted.dslScriptId, 'dsl_rec_100');
  assert.deepEqual(calls, [
    'POST /api/recordings/rec_100/stop',
    'POST /api/recordings/rec_100/convert-dsl'
  ]);
});

test('confirmRecordingScript posts the manual review confirmation endpoint', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_100',
          status: 'script_review',
          scriptConfirmed: true,
          scriptConfirmedAt: '2026-07-01 18:00:00'
        }
      })
    };
  };

  const confirmed = await confirmRecordingScript('rec_100', fetcher);

  assert.equal(confirmed.scriptConfirmed, true);
  assert.equal(confirmed.status, 'script_review');
  assert.deepEqual(calls, ['POST /api/recordings/rec_100/confirm-script']);
});

test('importRecordingDraft creates a script review asset from saved raw draft', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_imported',
          status: 'script_review',
          sourceFileName: options.body && JSON.parse(options.body).sourceFileName,
          rawRecordingDraft: options.body && JSON.parse(options.body).rawRecordingDraft,
          scriptConfirmed: false
        }
      })
    };
  };

  const imported = await importRecordingDraft({
    appId: 'app_001',
    envId: 'env_test',
    recordingName: '导入登录录制',
    startUrl: 'https://test.shop.com/login',
    browserType: 'chromium',
    sourceFileName: 'login.py',
    rawRecordingDraft: 'from playwright.sync_api import Page\n\ndef test_example(page: Page):\n    page.goto("https://test.shop.com/login")\n'
  }, fetcher);

  assert.equal(imported.status, 'script_review');
  assert.equal(imported.scriptConfirmed, false);
  assert.equal(imported.sourceFileName, 'login.py');
  assert.match(imported.rawRecordingDraft, /def test_example/);
  assert.equal(calls[0].method, 'POST');
  assert.equal(calls[0].url, '/api/recordings/import');
  assert.equal(calls[0].body.sourceFileName, 'login.py');
});

test('runAiRecordingMvpFlow follows the detailed design AI recording loop', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    const aiTaskId = 'ai_2001';
    const recordingId = 'rec_1001';
    const data = {
      aiTaskId,
      recordingId,
      status: 'published',
      elementCount: 5,
      testPointCount: 4,
      reviewStatus: 'approved',
      dryRunStatus: 'passed',
      publishStatus: 'published',
      dslScriptId: `dsl_${recordingId}`
    };
    return {
      ok: true,
      json: async () => ({ success: true, data })
    };
  };

  const task = await runAiRecordingMvpFlow({
    appId: 'app_001',
    envId: 'env_test',
    businessGoal: '以普通买家身份登录，搜索 iPhone，加入购物车并走到支付确认页，不提交真实支付。',
    startUrl: 'https://test.shop.com/login',
    allowScope: ['https://test.shop.com/*'],
    deniedActions: ['真实支付', '删除数据', '修改权限'],
    accountStrategy: 'account_pool',
    outputFormat: 'json_yaml',
    minConfidence: 85
  }, fetcher);

  assert.equal(task.status, 'published');
  assert.equal(task.dslScriptId, 'dsl_rec_1001');
  assert.deepEqual(calls, [
    'POST /api/ai-recordings',
    'POST /api/ai-recordings/ai_2001/scan-elements',
    'POST /api/ai-recordings/ai_2001/generate-test-points',
    'POST /api/ai-recordings/ai_2001/test-points/review',
    'POST /api/ai-recordings/ai_2001/generate-dsl',
    'POST /api/ai-recordings/ai_2001/dry-run',
    'POST /api/ai-recordings/ai_2001/script-review',
    'POST /api/ai-recordings/ai_2001/publish'
  ]);
});

test('createAiRecording posts the AI recording create endpoint', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          aiTaskId: 'ai_2002',
          recordingId: 'rec_1002',
          status: 'created'
        }
      })
    };
  };

  const task = await createAiRecording({
    appId: 'app_001',
    envId: 'env_test',
    businessGoal: '覆盖用户登录和搜索商品主链路。',
    startUrl: 'https://test.shop.com/login'
  }, fetcher);

  assert.equal(task.aiTaskId, 'ai_2002');
  assert.deepEqual(calls, ['POST /api/ai-recordings']);
});

test('createAiRecording sends imported natural language YAML to AI recording endpoint', async () => {
  let requestBody;
  const fetcher = async (url, options = {}) => {
    requestBody = JSON.parse(options.body);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          aiTaskId: 'ai_2003',
          recordingId: 'rec_1003',
          status: 'created',
          naturalLanguageScriptYaml: requestBody.naturalLanguageScriptYaml,
          executionMode: requestBody.executionMode,
          aiApiEndpoint: requestBody.aiApiEndpoint
        }
      })
    };
  };

  const yaml = [
    'businessGoal: 以普通买家身份登录并搜索 iPhone',
    'startUrl: https://test.shop.com/login',
    'allowScope:',
    '  - https://test.shop.com/*',
    'deniedActions:',
    '  - 真实支付'
  ].join('\n');

  const task = await createAiRecording({
    appId: 'app_001',
    envId: 'env_test',
    businessGoal: '以普通买家身份登录并搜索 iPhone',
    startUrl: 'https://test.shop.com/login',
    naturalLanguageScript: '以普通买家身份登录并搜索 iPhone',
    naturalLanguageScriptYaml: yaml,
    executionMode: 'ai',
    aiApiEndpoint: 'https://api.example.com/v1/chat/completions',
    aiApiToken: 'sk-test-token'
  }, fetcher);

  assert.equal(task.naturalLanguageScriptYaml, yaml);
  assert.equal(task.executionMode, 'ai');
  assert.equal(task.aiApiEndpoint, 'https://api.example.com/v1/chat/completions');
  assert.equal(requestBody.naturalLanguageScript, '以普通买家身份登录并搜索 iPhone');
  assert.equal(requestBody.naturalLanguageScriptYaml, yaml);
  assert.equal(requestBody.executionMode, 'ai');
  assert.equal(requestBody.aiApiEndpoint, 'https://api.example.com/v1/chat/completions');
  assert.equal(requestBody.aiApiToken, 'sk-test-token');
});

test('createAiRecording sends selected authentication precondition to AI recording endpoint', async () => {
  let requestBody;
  const fetcher = async (url, options = {}) => {
    requestBody = JSON.parse(options.body);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          aiTaskId: 'ai_2005',
          recordingId: 'rec_1005',
          status: 'created',
          authProfileId: requestBody.authProfileId
        }
      })
    };
  };

  const task = await createAiRecording({
    appId: 'app_001',
    envId: 'env_test',
    authProfileId: 'auth_refund_admin',
    businessGoal: '使用已保存登录态进入退款审核页面',
    startUrl: 'https://tktest.laiu8.cn/#/refund-check',
    aiApiEndpoint: 'https://api.example.com/v1/chat/completions'
  }, fetcher);

  assert.equal(task.authProfileId, 'auth_refund_admin');
  assert.equal(requestBody.authProfileId, 'auth_refund_admin');
});

test('createAiRecording normalizes empty YAML token fields before posting', async () => {
  let requestBody;
  const fetcher = async (url, options = {}) => {
    requestBody = JSON.parse(options.body);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          aiTaskId: 'ai_2004',
          recordingId: 'rec_1004',
          status: 'created'
        }
      })
    };
  };

  await createAiRecording({
    appId: 'app_001',
    envId: 'env_test',
    businessGoal: '导入 YAML 后执行 AI 录制',
    startUrl: 'https://tktest.laiu8.cn/#/login',
    aiApiEndpoint: 'https://api.example.com/v1/chat/completions',
    aiApiToken: []
  }, fetcher);

  assert.equal(requestBody.aiApiToken, '');
});

test('AI recording create payload rejects page URLs used as AI API endpoints', () => {
  assert.throws(
    () => buildAiRecordingCreatePayload({
      appId: 'app_001',
      envId: 'env_test',
      businessGoal: '导入 YAML 后执行 AI 录制',
      startUrl: 'https://tktest.laiu8.cn/#/login',
      aiApiEndpoint: 'https://tktest.laiu8.cn/#/refund-check',
      aiApiToken: ''
    }),
    /AI API 地址不能填写被测页面地址/
  );
});

test('startRecording calls the existing lifecycle start endpoint', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_100',
          status: 'recording',
          codegenLaunchStatus: 'started'
        }
      })
    };
  };

  const started = await startRecording('rec_100', fetcher);

  assert.equal(started.status, 'recording');
  assert.equal(started.codegenLaunchStatus, 'started');
  assert.deepEqual(calls, ['POST /api/recordings/rec_100/start']);
});

test('replayRecording posts the saved raw draft replay endpoint', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_100',
          replayStatus: 'started',
          replayCommand: 'python -m pytest replay-rec_100.py --browser chromium',
          validationLog: '[AITESTPILOT_STEP_PASS] 1|0.4s'
        }
      })
    };
  };

  const replayed = await replayRecording('rec_100', fetcher);

  assert.equal(replayed.replayStatus, 'started');
  assert.doesNotMatch(replayed.replayCommand, /--headed/);
  assert.match(replayed.replayCommand, /--browser chromium/);
  assert.match(replayed.validationLog, /\[AITESTPILOT_STEP_PASS\] 1/);
  assert.deepEqual(calls, ['POST /api/recordings/rec_100/replay']);
});

test('replayRecording sends runtime script variables when execution provides them', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method, body: JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({ success: true, data: { id: 'rec_100', replayStatus: 'started' } })
    };
  };

  await replayRecording('rec_100', { 'search.keyword': 'iPhone 16' }, fetcher);

  assert.deepEqual(calls, [{
    url: '/api/recordings/rec_100/replay',
    method: 'POST',
    body: { runtimeValues: { 'search.keyword': 'iPhone 16' } }
  }]);
});

test('replayRecording sends the per-run authentication precondition choice', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method, body: JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({ success: true, data: { id: 'rec_100', replayStatus: 'started' } })
    };
  };

  await replayRecording('rec_100', {
    runtimeValues: { 'search.keyword': 'iPhone 16' },
    useAuthPrecondition: false
  }, fetcher);

  assert.deepEqual(calls, [{
    url: '/api/recordings/rec_100/replay',
    method: 'POST',
    body: {
      runtimeValues: { 'search.keyword': 'iPhone 16' },
      useAuthPrecondition: false
    }
  }]);
});

test('copyRecording clones an existing recording through the asset endpoint', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_1001',
          recordingName: '登录流程录制 副本',
          status: 'converted'
        }
      })
    };
  };

  const copied = await copyRecording('rec_901', fetcher);

  assert.equal(copied.id, 'rec_1001');
  assert.equal(copied.recordingName, '登录流程录制 副本');
  assert.deepEqual(calls, ['POST /api/recordings/rec_901/copy']);
});

test('deleteRecording deletes an existing recording through the asset endpoint', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          metrics: [{ label: '总录制数', value: '1' }],
          recordings: [{ id: 'rec_902' }],
          selectedRecording: { id: 'rec_902' }
        }
      })
    };
  };

  const center = await deleteRecording('rec_901', fetcher);

  assert.equal(center.recordings[0].id, 'rec_902');
  assert.deepEqual(calls, ['DELETE /api/recordings/rec_901']);
});

test('fetchAiProviderConfig reads the configured AI provider without raw token', async () => {
  const calls = [];
  const config = await fetchAiProviderConfig(async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          apiEndpoint: 'https://api.example.com/v1/chat/completions',
          apiToken: '******',
          modelName: 'gpt-4o-mini',
          timeoutSeconds: 60,
          tokenConfigured: true,
          visionEnabled: true
        }
      })
    };
  });

  assert.equal(config.apiEndpoint, 'https://api.example.com/v1/chat/completions');
  assert.equal(config.apiToken, '******');
  assert.equal(config.tokenConfigured, true);
  assert.equal(config.modelName, 'gpt-4o-mini');
  assert.deepEqual(calls, ['GET /api/settings/ai-provider']);
});

test('saveAiProviderConfig persists endpoint token model and timeout', async () => {
  let requestBody;
  const config = await saveAiProviderConfig({
    apiEndpoint: 'https://api.example.com/v1/chat/completions',
    apiToken: 'sk-test-token',
    modelName: 'gpt-4o',
    timeoutSeconds: 45,
    visionEnabled: true
  }, async (url, options = {}) => {
    requestBody = JSON.parse(options.body);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          ...requestBody,
          apiToken: '******',
          tokenConfigured: true
        }
      })
    };
  });

  assert.equal(requestBody.apiEndpoint, 'https://api.example.com/v1/chat/completions');
  assert.equal(requestBody.apiToken, 'sk-test-token');
  assert.equal(requestBody.modelName, 'gpt-4o');
  assert.equal(requestBody.timeoutSeconds, 45);
  assert.equal(config.apiToken, '******');
  assert.equal(config.tokenConfigured, true);
});

test('suggestScriptAssistantPatch sends script assistant prompt with AI config', async () => {
  let requestBody;
  const suggestion = await suggestScriptAssistantPatch('rec_901', {
    instruction: 'add stable wait',
    originalScript: 'from playwright.sync_api import Page, expect\n',
    useSystemConfig: true,
    apiEndpoint: 'https://api.example.com/v1/chat/completions',
    apiToken: 'sk-test-token',
    modelName: 'gpt-4o-mini'
  }, async (url, options = {}) => {
    requestBody = JSON.parse(options.body);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          status: 'suggested',
          patchedScript: 'from playwright.sync_api import Page, expect\n# patched',
          diffText: '+# patched',
          riskTips: ['review locator stability'],
          modelName: requestBody.modelName,
          apiEndpoint: requestBody.apiEndpoint,
          apiToken: '******'
        }
      })
    };
  });

  assert.equal(requestBody.instruction, 'add stable wait');
  assert.equal(requestBody.originalScript, 'from playwright.sync_api import Page, expect\n');
  assert.equal(requestBody.useSystemConfig, true);
  assert.equal(requestBody.apiEndpoint, 'https://api.example.com/v1/chat/completions');
  assert.equal(requestBody.apiToken, 'sk-test-token');
  assert.equal(requestBody.modelName, 'gpt-4o-mini');
  assert.equal(suggestion.apiToken, '******');
});

test('applyScriptAssistantPatchApi persists the accepted assistant patch', async () => {
  let call;
  const session = await applyScriptAssistantPatchApi('rec_901', {
    patchedScript: 'from playwright.sync_api import Page, expect\n# patched'
  }, async (url, options = {}) => {
    call = { url, method: options.method, body: JSON.parse(options.body) };
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_901',
          rawRecordingDraft: call.body.patchedScript,
          pytestCode: call.body.patchedScript
        }
      })
    };
  });

  assert.equal(call.method, 'POST');
  assert.equal(call.url, '/api/recordings/rec_901/script-assistant/apply');
  assert.match(session.rawRecordingDraft, /# patched/);
});
