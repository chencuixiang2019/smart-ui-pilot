import { apiFetch } from './apiClient.js';

export const fallbackUserManagement = {
  tabs: [
    { key: 'users', label: '用户列表', count: 4 },
    { key: 'roles', label: '角色与权限', count: 4 },
    { key: 'audit', label: '操作审计', count: 0 }
  ],
  metrics: [
    { key: 'total', label: '平台用户', value: 4, tone: 'blue' },
    { key: 'enabled', label: '已启用', value: 3, tone: 'green' },
    { key: 'scoped', label: '应用级授权', value: 2, tone: 'cyan' },
    { key: 'customRoles', label: '自定义角色', value: 0, tone: 'orange' }
  ],
  users: [],
  roles: [],
  permissions: [],
  auditLogs: []
};

const errorMessages = {
  'user request is required': '用户信息不能为空。',
  'name is required': '请输入姓名。',
  'username format is invalid': '用户名格式不正确，请按提示修改。',
  'username already exists': '用户名已存在，请更换后重试。',
  'email format is invalid': '邮箱格式不正确。',
  'role request is required': '角色信息不能为空。',
  'role name is required': '请输入角色名称。',
  'role name already exists': '角色名称已存在，请更换后重试。',
  'at least one permission is required': '请至少选择一项权限。',
  'dataScope must be all or applications': '角色数据范围设置不正确。',
  'password must contain at least 8 characters': '密码长度不能少于 8 位。',
  'status must be enabled or disabled': '用户状态设置不正确。',
  'scopeType must be all or applications': '应用范围设置不正确。',
  'at least one application is required': '请至少选择一个授权应用。',
  'the last enabled system administrator cannot be deleted': '不能删除最后一个已启用的系统管理员。',
  'the last enabled system administrator cannot be disabled': '不能禁用最后一个已启用的系统管理员。',
  'preset role identity cannot be changed': '预置角色的名称、说明和数据范围不可修改。',
  'preset role cannot be edited': '当前后端版本不支持编辑预置角色，请重启最新后端服务。',
  'preset role cannot be deleted': '预置角色不能删除。',
  'role is assigned to users': '该角色仍分配给用户，无法删除。'
};

function localizedErrorMessage(message, status) {
  if (errorMessages[message]) return errorMessages[message];
  if (message?.startsWith('permission is invalid:')) return '权限配置中包含无效权限，请刷新后重试。';
  if (message?.startsWith('user not found:')) return '用户不存在或已被删除。';
  if (message?.startsWith('role not found:')) return '角色不存在或已被删除。';
  if (message && /[\u4e00-\u9fff]/.test(message)) return message;
  return status ? `用户管理操作失败（状态码 ${status}），请稍后重试。` : '用户管理操作失败，请稍后重试。';
}

async function unwrap(response) {
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    payload = null;
  }
  if (!response.ok) {
    throw new Error(localizedErrorMessage(payload?.message, response.status));
  }
  return payload?.success ? payload.data : payload;
}

function jsonOptions(method, body) {
  return {
    method,
    headers: { Accept: 'application/json', 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body)
  };
}

function getOptions() {
  return { headers: { Accept: 'application/json' } };
}

export async function fetchUserManagement(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/user-management', getOptions()));
}

export async function createPlatformUser(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/platform-users', jsonOptions('POST', input)));
}

export async function updatePlatformUser(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/platform-users/${encodeURIComponent(id)}`, jsonOptions('PUT', input)));
}

export async function changePlatformUserStatus(id, status, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/platform-users/${encodeURIComponent(id)}/status`, jsonOptions('POST', { status })));
}

export async function resetPlatformUserPassword(id, input = {}, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/platform-users/${encodeURIComponent(id)}/reset-password`, jsonOptions('POST', input)));
}

export async function deletePlatformUser(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/platform-users/${encodeURIComponent(id)}`, jsonOptions('DELETE')));
}

export async function createPlatformRole(input, fetcher = apiFetch) {
  return unwrap(await fetcher('/api/platform-roles', jsonOptions('POST', input)));
}

export async function updatePlatformRole(id, input, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/platform-roles/${encodeURIComponent(id)}`, jsonOptions('PUT', input)));
}

export async function deletePlatformRole(id, fetcher = apiFetch) {
  return unwrap(await fetcher(`/api/platform-roles/${encodeURIComponent(id)}`, jsonOptions('DELETE')));
}

export async function fetchPlatformPermissions(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/platform-permissions', getOptions()));
}

export async function fetchUserAuditLogs(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/user-management/audit-logs', getOptions()));
}

export async function fetchTestApplications(fetcher = apiFetch) {
  return unwrap(await fetcher('/api/test-applications', getOptions()));
}
