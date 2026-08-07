import test from 'node:test';
import assert from 'node:assert/strict';
import {
  createScriptVariable,
  deleteScriptVariable,
  fetchScriptVariables,
  preflightScriptVariables,
  updateScriptVariable
} from '../src/services/scriptVariableApi.js';

test('script variable api uses CRUD and preflight endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({ success: true, data: options.method === 'DELETE' ? true : [] })
    };
  };

  await fetchScriptVariables({ scriptId: 'rec_1', environmentId: 'env_test' }, fetcher);
  await createScriptVariable({ scriptId: 'rec_1', key: 'login.username' }, fetcher);
  await updateScriptVariable('script_var_1', { displayName: 'Username' }, fetcher);
  await deleteScriptVariable('script_var_1', fetcher);
  await preflightScriptVariables({ scriptId: 'rec_1', environmentId: 'env_test' }, fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/script-variables?scriptId=rec_1&environmentId=env_test',
    'POST /api/script-variables',
    'PUT /api/script-variables/script_var_1',
    'DELETE /api/script-variables/script_var_1',
    'POST /api/script-variables/preflight'
  ]);
});

test('script variable api preserves backend validation messages', async () => {
  await assert.rejects(
    createScriptVariable({ key: 'Login User' }, async () => ({
      ok: false,
      status: 400,
      json: async () => ({ success: false, message: 'variable key format is invalid' })
    })),
    /variable key format is invalid/
  );
});
