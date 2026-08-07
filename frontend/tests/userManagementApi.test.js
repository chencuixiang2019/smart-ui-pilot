import test from 'node:test';
import assert from 'node:assert/strict';
import {
  changePlatformUserStatus,
  createPlatformRole,
  createPlatformUser,
  deletePlatformRole,
  deletePlatformUser,
  fetchPlatformPermissions,
  fetchTestApplications,
  fetchUserAuditLogs,
  fetchUserManagement,
  resetPlatformUserPassword,
  updatePlatformRole,
  updatePlatformUser
} from '../src/services/userManagementApi.js';

function ok(data = {}) {
  return { ok: true, async json() { return { success: true, data }; } };
}

test('user management api maps every approved endpoint and payload', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, options });
    return ok({ id: 'result' });
  };

  await fetchUserManagement(fetcher);
  await createPlatformUser({ username: 'qa' }, fetcher);
  await updatePlatformUser('user 1', { name: 'QA' }, fetcher);
  await changePlatformUserStatus('user 1', 'disabled', fetcher);
  await resetPlatformUserPassword('user 1', {}, fetcher);
  await deletePlatformUser('user 1', fetcher);
  await createPlatformRole({ name: 'Reviewer' }, fetcher);
  await updatePlatformRole('role 1', { name: 'Reviewer 2' }, fetcher);
  await deletePlatformRole('role 1', fetcher);
  await fetchPlatformPermissions(fetcher);
  await fetchUserAuditLogs(fetcher);
  await fetchTestApplications(fetcher);

  assert.deepEqual(calls.map((call) => [call.url, call.options.method || 'GET']), [
    ['/api/user-management', 'GET'],
    ['/api/platform-users', 'POST'],
    ['/api/platform-users/user%201', 'PUT'],
    ['/api/platform-users/user%201/status', 'POST'],
    ['/api/platform-users/user%201/reset-password', 'POST'],
    ['/api/platform-users/user%201', 'DELETE'],
    ['/api/platform-roles', 'POST'],
    ['/api/platform-roles/role%201', 'PUT'],
    ['/api/platform-roles/role%201', 'DELETE'],
    ['/api/platform-permissions', 'GET'],
    ['/api/user-management/audit-logs', 'GET'],
    ['/api/test-applications', 'GET']
  ]);
  assert.equal(JSON.parse(calls[3].options.body).status, 'disabled');
});

test('user management api localizes backend validation messages', async () => {
  const fetcher = async () => ({
    ok: false,
    status: 400,
    async json() { return { success: false, message: 'username already exists' }; }
  });

  await assert.rejects(() => createPlatformUser({ username: 'qa' }, fetcher), /用户名已存在，请更换后重试/);
});
