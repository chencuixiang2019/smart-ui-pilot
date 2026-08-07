import test from 'node:test';
import assert from 'node:assert/strict';
import {
  captureAuthState,
  createDataset,
  createAuthState,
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
  fetchDatasets,
  fetchExecutionEnvironments,
  fetchEnvironmentVariables,
  fetchMockRules,
  fetchTestApplications,
  fetchTestAccounts,
  generateAiDatasetRecords,
  importDatasetRecords,
  revealEnvironmentVariable,
  revealTestAccountSecret,
  updateExecutionEnvironment,
  updateAuthStateStatus,
  uploadAuthStateScript,
  validateAuthState,
  filterUsableAuthProfiles,
  updateTestApplication
} from '../src/services/dataApi.js';

test('fetchDataCenter unwraps data management summary', async () => {
  const result = await fetchDataCenter(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        tabs: [{ key: 'accounts', label: '账号池' }],
        metrics: [{ label: '账号', value: '1' }],
        applications: [{ id: 'app_shop', value: 'app_shop', label: '电商系统', status: 'enabled' }],
        executionEnvironments: [{ id: 'env_test', value: 'env_test', label: 'test', baseUrl: 'https://test.shop.com', status: 'enabled' }],
        accounts: [{ id: 'acc_1', username: 'admin', passwordMasked: '******' }],
        environmentVariables: [{ id: 'var_1', key: 'baseUrl', value: 'https://test.shop.com' }],
        datasets: [{ id: 'ds_login', name: 'loginData', recordCount: 120 }],
        mockRules: [{ id: 'mock_order', path: '/api/order/create' }],
        aiGenerationPresets: [{ targetDatasetId: 'ds_login' }]
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.applications[0].value, 'app_shop');
  assert.equal(result.executionEnvironments[0].baseUrl, 'https://test.shop.com');
  assert.equal(result.accounts[0].username, 'admin');
  assert.equal(result.datasets[0].name, 'loginData');
  assert.equal(result.aiGenerationPresets[0].targetDatasetId, 'ds_login');
  assert.deepEqual(result.authProfiles, []);
});

test('fetchDataCenter returns seeded fallback when API fails', async () => {
  const result = await fetchDataCenter(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.ok(result.applications.length >= 3);
  assert.ok(result.executionEnvironments.length >= 3);
  assert.equal(result.accounts.length, fallbackDataCenter.accounts.length);
  assert.equal(result.environmentVariables[0].key, 'baseUrl');
});

test('data API actions call detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'created_id',
          secretValue: 'secret',
          auditLogId: 'audit_1',
          recordCount: 3,
          generatedCount: 2
        }
      })
    };
  };

  await fetchTestApplications(fetcher);
  await createTestApplication({ value: 'app_crm', label: 'CRM 系统', status: 'enabled' }, fetcher);
  await updateTestApplication('app_crm', { value: 'app_crm', label: 'CRM 新系统', status: 'disabled' }, fetcher);
  await deleteTestApplication('app_crm', fetcher);
  await fetchExecutionEnvironments(fetcher);
  await createExecutionEnvironment({ value: 'env_uat', label: 'uat', baseUrl: 'https://uat.shop.com', status: 'enabled' }, fetcher);
  await updateExecutionEnvironment('env_uat', { value: 'env_uat', label: 'uat-new', baseUrl: 'https://uat-new.shop.com', status: 'enabled' }, fetcher);
  await deleteExecutionEnvironment('env_uat', fetcher);
  await fetchTestAccounts(fetcher);
  await createTestAccount({ username: 'buyer01', password: '123456' }, fetcher);
  await revealTestAccountSecret('acc_1', { reason: 'debug' }, fetcher);
  await fetchEnvironmentVariables('env_test', fetcher);
  await createEnvironmentVariable('env_test', { key: 'baseUrl', value: 'https://test.shop.com' }, fetcher);
  await revealEnvironmentVariable('env_test', 'var_token', { reason: 'debug' }, fetcher);
  await fetchDatasets(fetcher);
  await createDataset({ name: 'loginData' }, fetcher);
  await importDatasetRecords('ds_login', { sourceType: 'csv', records: [] }, fetcher);
  await generateAiDatasetRecords('ds_login', { generateCount: 2 }, fetcher);
  await fetchMockRules(fetcher);
  await createMockRule({ method: 'GET', path: '/api/pay/status' }, fetcher);
  await fetchAuthStates(fetcher);
  await createAuthState({ name: '买家登录态', appId: 'app_001', envId: 'env_test' }, fetcher);
  await captureAuthState('auth_1', fetcher);
  await validateAuthState('auth_1', fetcher);
  await updateAuthStateStatus('auth_1', 'disabled', fetcher);
  await deleteAuthState('auth_1', fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/test-applications',
    'POST /api/test-applications',
    'PUT /api/test-applications/app_crm',
    'DELETE /api/test-applications/app_crm',
    'GET /api/execution-environments',
    'POST /api/execution-environments',
    'PUT /api/execution-environments/env_uat',
    'DELETE /api/execution-environments/env_uat',
    'GET /api/test-accounts',
    'POST /api/test-accounts',
    'POST /api/test-accounts/acc_1/reveal',
    'GET /api/environments/env_test/variables',
    'POST /api/environments/env_test/variables',
    'POST /api/environments/env_test/variables/var_token/reveal',
    'GET /api/datasets',
    'POST /api/datasets',
    'POST /api/datasets/ds_login/records/import',
    'POST /api/datasets/ds_login/ai-generate',
    'GET /api/mock-rules',
    'POST /api/mock-rules',
    'GET /api/auth-states',
    'POST /api/auth-states',
    'POST /api/auth-states/auth_1/capture',
    'POST /api/auth-states/auth_1/validate',
    'PUT /api/auth-states/auth_1/status',
    'DELETE /api/auth-states/auth_1'
  ]);
});

test('filterUsableAuthProfiles only keeps valid states for the selected application and environment', () => {
  const result = filterUsableAuthProfiles([
    { id: 'auth_valid', appId: 'app_001', envId: 'env_test', status: 'valid', stateAvailable: true },
    { id: 'auth_other_env', appId: 'app_001', envId: 'env_uat', status: 'valid', stateAvailable: true },
    { id: 'auth_invalid', appId: 'app_001', envId: 'env_test', status: 'invalid', stateAvailable: false },
    { id: 'auth_disabled', appId: 'app_001', envId: 'env_test', status: 'disabled', stateAvailable: true }
  ], 'app_001', 'env_test');

  assert.deepEqual(result.map((item) => item.id), ['auth_valid']);
});

test('auth state actions preserve the backend validation message', async () => {
  await assert.rejects(
    validateAuthState('auth_disabled', async () => ({
      ok: false,
      status: 409,
      json: async () => ({ success: false, message: '登录态已禁用，请先启用后再验证' })
    })),
    /登录态已禁用，请先启用后再验证/
  );
});

test('uploadAuthStateScript sends a multipart Python file without overriding its boundary', async () => {
  const script = new Blob(['from playwright.sync_api import sync_playwright'], { type: 'text/x-python' });
  Object.defineProperty(script, 'name', { value: 'login.py' });
  let request;

  const result = await uploadAuthStateScript('auth_1', script, async (url, options) => {
    request = { url, options };
    return {
      ok: true,
      json: async () => ({ success: true, data: { id: 'auth_1', scriptFileName: 'login.py' } })
    };
  });

  assert.equal(request.url, '/api/auth-states/auth_1/script');
  assert.equal(request.options.method, 'POST');
  assert.ok(request.options.body instanceof FormData);
  assert.equal(request.options.headers.Accept, 'application/json');
  assert.equal(request.options.headers['Content-Type'], undefined);
  assert.equal(request.options.body.get('file').name, 'login.py');
  assert.equal(result.scriptFileName, 'login.py');
});
