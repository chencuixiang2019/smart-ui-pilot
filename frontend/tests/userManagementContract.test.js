import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const currentDir = dirname(fileURLToPath(import.meta.url));
const componentPath = resolve(currentDir, '../src/components/users/UserManagementWorkspace.vue');
const appPath = resolve(currentDir, '../src/App.vue');
const workbenchApiPath = resolve(currentDir, '../src/services/workbenchApi.js');

test('user management workspace implements users roles permissions and audit tabs', async () => {
  const source = await readFile(componentPath, 'utf8');

  assert.match(source, /用户列表/);
  assert.match(source, /角色与权限/);
  assert.match(source, /操作审计/);
  assert.match(source, /新增用户/);
  assert.match(source, /分配角色/);
  assert.match(source, /应用范围/);
  assert.match(source, /重置密码/);
  assert.match(source, /启用/);
  assert.match(source, /禁用/);
  assert.match(source, /新增角色/);
  assert.match(source, /菜单权限/);
  assert.match(source, /操作权限/);
  assert.match(source, /async function saveUser/);
  assert.match(source, /async function saveRole/);
  assert.match(source, /async function toggleUserStatus/);
  assert.match(source, /async function resetPassword/);
  assert.match(source, /async function confirmDelete/);
  assert.match(source, /const usernameError = ref\(''\)/);
  assert.match(source, /function validateUsername/);
  assert.match(source, /@blur="validateUsername"/);
  assert.match(source, /@input="handleUsernameInput"/);
  assert.match(source, /用户名需以英文字母开头/);
  assert.match(source, /class="field-error"/);
  assert.match(source, /if \(!validateUsername\(\)\) return;/);
  assert.match(source, /openRoleDrawer\(role, 'edit'\)">编辑<\/button>/);
  assert.doesNotMatch(source, /v-if="!role\.preset" class="link" type="button" @click="openRoleDrawer\(role, 'edit'\)"/);
  assert.match(source, /drawer\.mode === 'view' \|\| roleDraft\.preset/);
  assert.match(source, /预置角色仅支持调整权限分配/);
  assert.match(source, /\.um-segments input \{[^}]*width: 1px;[^}]*height: 1px;/s);
  assert.doesNotMatch(source, /aria-label="用户管理统计"/);
  assert.doesNotMatch(source, /\.um-metrics/);
  assert.doesNotMatch(source, /globalThis\.alert/);
  assert.doesNotMatch(source, /globalThis\.confirm/);
});

test('app mounts independent user management menu without restoring hidden modules or bubbles', async () => {
  const [app, workbenchApi] = await Promise.all([
    readFile(appPath, 'utf8'),
    readFile(workbenchApiPath, 'utf8')
  ]);

  assert.match(app, /import UserManagementWorkspace/);
  assert.match(app, /users: \['用户管理'/);
  assert.match(app, /activePage === 'users'/);
  assert.match(app, /<UserManagementWorkspace/);
  assert.match(workbenchApi, /key: 'users', label: '用户管理'/);
  assert.match(app, /new Set\(\['dsl', 'assertion', 'healing'\]\)/);
  assert.doesNotMatch(app, /class="nav-count"/);
});

test('user management guards top-level row drawer and dialog mutations with canManage', async () => {
  const source = await readFile(componentPath, 'utf8');

  assert.match(source, /canManage: \{ type: Boolean, default: false \}/);
  assert.match(source, /if \(!props\.canManage\) return;/);
  assert.match(source, /v-if="activeTab === 'users' && canManage"/);
  assert.match(source, /v-if="activeTab === 'roles' && canManage"/);
  assert.match(source, /v-if="canManage" class="link" type="button" @click="openUserDrawer\(user, 'edit'\)"/);
  assert.match(source, /v-if="canManage" class="link" type="button" :disabled="busy" @click="toggleUserStatus\(user\)"/);
  assert.match(source, /v-if="canManage" class="link" type="button" :disabled="busy" @click="resetPassword\(user\)"/);
  assert.match(source, /v-if="canManage" class="link danger-text" type="button" @click="requestDelete\('user', user\)"/);
  assert.match(source, /v-if="drawer\.mode === 'view' && canManage"/);
  assert.match(source, /v-if="canManage" class="btn danger"/);
});

test('user management loads application scope options only with data read permission', async () => {
  const [source, app] = await Promise.all([
    readFile(componentPath, 'utf8'),
    readFile(appPath, 'utf8')
  ]);

  assert.match(source, /canReadData: \{ type: Boolean, default: false \}/);
  assert.match(source, /if \(props\.canReadData\) \{\s*applications\.value = \(await fetchTestApplications\(\)\) \|\| \[\];\s*\}/s);
  assert.doesNotMatch(source, /Promise\.all\(\[fetchUserManagement\(\), fetchTestApplications\(\)\]\)/);
  assert.match(app, /<UserManagementWorkspace :can-manage="canManageUsers" :can-read-data="canReadData" \/>/);
});

test('new users keep first-login password change non-mandatory', async () => {
  const source = await readFile(componentPath, 'utf8');

  assert.match(source, /mustChangePassword: false/);
  assert.match(source, /v-model="userDraft\.mustChangePassword"/);
  assert.match(source, /首次登录提醒修改密码/);
  assert.doesNotMatch(source, /首次登录必须修改密码|首次登录需改密/);
});
