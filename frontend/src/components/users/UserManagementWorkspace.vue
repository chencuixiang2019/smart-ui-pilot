<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import {
  changePlatformUserStatus,
  createPlatformRole,
  createPlatformUser,
  deletePlatformRole,
  deletePlatformUser,
  fallbackUserManagement,
  fetchTestApplications,
  fetchUserManagement,
  resetPlatformUserPassword,
  updatePlatformRole,
  updatePlatformUser
} from '../../services/userManagementApi.js';

const props = defineProps({
  canManage: { type: Boolean, default: false },
  canReadData: { type: Boolean, default: false }
});
const workspace = ref({ ...fallbackUserManagement });
const applications = ref([]);
const activeTab = ref('users');
const busy = ref(false);
const loading = ref(true);
const error = ref('');
const message = ref('');
const keyword = ref('');
const statusFilter = ref('all');
const roleFilter = ref('all');
const auditActionFilter = ref('all');
const drawer = ref({ open: false, type: 'user', mode: 'create' });
const userDraft = ref(defaultUserDraft());
const roleDraft = ref(defaultRoleDraft());
const passwordConfirm = ref('');
const usernameError = ref('');
const deleteDialog = ref({ open: false, type: '', item: null });
const passwordDialog = ref({ open: false, user: null, temporaryPassword: '' });
const usernamePattern = /^[A-Za-z][A-Za-z0-9._-]{2,31}$/;
const usernameFormatMessage = '用户名需以英文字母开头，长度 3-32 位，仅支持字母、数字、点、下划线和短横线。';

const users = computed(() => workspace.value.users || []);
const roles = computed(() => workspace.value.roles || []);
const permissions = computed(() => workspace.value.permissions || []);
const auditLogs = computed(() => workspace.value.auditLogs || []);
const menuPermissions = computed(() => permissions.value.filter((item) => item.group === 'menu'));
const actionPermissions = computed(() => permissions.value.filter((item) => item.group === 'action'));
const filteredUsers = computed(() => {
  const search = keyword.value.trim().toLowerCase();
  return users.value.filter((user) => {
    const matchesKeyword = !search || [user.name, user.username, user.email, user.phone]
      .some((value) => String(value || '').toLowerCase().includes(search));
    const matchesStatus = statusFilter.value === 'all' || user.status === statusFilter.value;
    const matchesRole = roleFilter.value === 'all' || user.roleId === roleFilter.value;
    return matchesKeyword && matchesStatus && matchesRole;
  });
});
const auditActions = computed(() => [...new Set(auditLogs.value.map((item) => item.action))]);
const filteredAuditLogs = computed(() => {
  const search = keyword.value.trim().toLowerCase();
  return auditLogs.value.filter((item) => {
    const matchesAction = auditActionFilter.value === 'all' || item.action === auditActionFilter.value;
    const matchesKeyword = !search || [item.operator, item.targetName, item.detail]
      .some((value) => String(value || '').toLowerCase().includes(search));
    return matchesAction && matchesKeyword;
  });
});

function defaultUserDraft() {
  return {
    id: '', name: '', username: '', email: '', phone: '', password: '', roleId: 'role_test_engineer',
    scopeType: 'applications', applicationIds: [], status: 'enabled', mustChangePassword: false
  };
}

function defaultRoleDraft() {
  return { id: '', name: '', description: '', permissionKeys: [], dataScope: 'applications', preset: false };
}

function clearNotice() {
  error.value = '';
  message.value = '';
}

function validateUsername() {
  const username = userDraft.value.username.trim();
  if (!username) {
    usernameError.value = '请输入用户名。';
    return false;
  }
  if (!usernamePattern.test(username)) {
    usernameError.value = usernameFormatMessage;
    return false;
  }
  usernameError.value = '';
  return true;
}

function handleUsernameInput() {
  if (usernameError.value) validateUsername();
}

function applicationOptionsFromUsers(summary) {
  const ids = new Set();
  for (const user of summary?.users || []) {
    for (const applicationId of user.applicationIds || []) {
      if (applicationId) ids.add(applicationId);
    }
  }
  return [...ids].map((applicationId) => ({ value: applicationId, label: applicationId }));
}

async function loadWorkspace() {
  loading.value = true;
  clearNotice();
  try {
    const summary = await fetchUserManagement();
    workspace.value = summary;
    applications.value = applicationOptionsFromUsers(summary);
    if (props.canReadData) {
      applications.value = (await fetchTestApplications()) || [];
    }
  } catch (loadError) {
    error.value = loadError.message || '读取用户管理数据失败，请检查后端服务。';
  } finally {
    loading.value = false;
  }
}

function switchTab(key) {
  activeTab.value = key;
  keyword.value = '';
  clearNotice();
}

function openCreateUser() {
  if (!props.canManage) return;
  clearNotice();
  userDraft.value = defaultUserDraft();
  userDraft.value.applicationIds = applications.value[0]?.value ? [applications.value[0].value] : [];
  passwordConfirm.value = '';
  usernameError.value = '';
  drawer.value = { open: true, type: 'user', mode: 'create' };
}

function openUserDrawer(user, mode = 'view') {
  if (mode !== 'view' && !props.canManage) return;
  clearNotice();
  userDraft.value = { ...defaultUserDraft(), ...user, password: '', applicationIds: [...(user.applicationIds || [])] };
  passwordConfirm.value = '';
  usernameError.value = '';
  drawer.value = { open: true, type: 'user', mode };
}

function openCreateRole() {
  if (!props.canManage) return;
  clearNotice();
  roleDraft.value = defaultRoleDraft();
  drawer.value = { open: true, type: 'role', mode: 'create' };
}

function openRoleDrawer(role, mode = 'view') {
  if (mode !== 'view' && !props.canManage) return;
  clearNotice();
  roleDraft.value = { ...defaultRoleDraft(), ...role, permissionKeys: [...(role.permissionKeys || [])] };
  drawer.value = { open: true, type: 'role', mode };
}

function closeDrawer() {
  drawer.value.open = false;
  usernameError.value = '';
}

function userPayload() {
  return {
    name: userDraft.value.name,
    username: userDraft.value.username,
    email: userDraft.value.email,
    phone: userDraft.value.phone,
    password: userDraft.value.password,
    roleId: userDraft.value.roleId,
    scopeType: userDraft.value.scopeType,
    applicationIds: userDraft.value.scopeType === 'all' ? [] : userDraft.value.applicationIds,
    status: userDraft.value.status,
    mustChangePassword: userDraft.value.mustChangePassword
  };
}

async function saveUser() {
  if (!props.canManage) return;
  clearNotice();
  if (!validateUsername()) return;
  if (drawer.value.mode === 'create' && userDraft.value.password !== passwordConfirm.value) {
    error.value = '两次输入的密码不一致。';
    return;
  }
  if (userDraft.value.scopeType === 'applications' && !userDraft.value.applicationIds.length) {
    error.value = '请至少选择一个授权应用。';
    return;
  }
  busy.value = true;
  try {
    if (drawer.value.mode === 'create') {
      await createPlatformUser(userPayload());
    } else {
      await updatePlatformUser(userDraft.value.id, userPayload());
    }
    closeDrawer();
    await loadWorkspace();
    message.value = drawer.value.mode === 'create' ? '用户已创建。' : '用户资料和权限已保存。';
  } catch (saveError) {
    error.value = saveError.message || '保存用户失败。';
  } finally {
    busy.value = false;
  }
}

async function toggleUserStatus(user) {
  if (!props.canManage) return;
  clearNotice();
  busy.value = true;
  const nextStatus = user.status === 'enabled' ? 'disabled' : 'enabled';
  try {
    await changePlatformUserStatus(user.id, nextStatus);
    await loadWorkspace();
    message.value = nextStatus === 'enabled' ? '用户已启用。' : '用户已禁用。';
  } catch (statusError) {
    error.value = statusError.message || '更新用户状态失败。';
  } finally {
    busy.value = false;
  }
}

async function resetPassword(user) {
  if (!props.canManage) return;
  clearNotice();
  busy.value = true;
  try {
    const result = await resetPlatformUserPassword(user.id, {});
    passwordDialog.value = { open: true, user, temporaryPassword: result.temporaryPassword };
    await loadWorkspace();
  } catch (resetError) {
    error.value = resetError.message || '重置密码失败。';
  } finally {
    busy.value = false;
  }
}

async function saveRole() {
  if (!props.canManage) return;
  clearNotice();
  if (!roleDraft.value.permissionKeys.length) {
    error.value = '请至少选择一项权限。';
    return;
  }
  busy.value = true;
  const payload = {
    name: roleDraft.value.name,
    description: roleDraft.value.description,
    permissionKeys: roleDraft.value.permissionKeys,
    dataScope: roleDraft.value.dataScope
  };
  try {
    if (drawer.value.mode === 'create') {
      await createPlatformRole(payload);
    } else {
      await updatePlatformRole(roleDraft.value.id, payload);
    }
    closeDrawer();
    await loadWorkspace();
    message.value = drawer.value.mode === 'create' ? '角色已创建。' : '角色权限已保存。';
  } catch (saveError) {
    error.value = saveError.message || '保存角色失败。';
  } finally {
    busy.value = false;
  }
}

function requestDelete(type, item) {
  if (!props.canManage) return;
  deleteDialog.value = { open: true, type, item };
}

async function confirmDelete() {
  if (!props.canManage) return;
  const { type, item } = deleteDialog.value;
  if (!item) return;
  busy.value = true;
  clearNotice();
  try {
    if (type === 'user') {
      await deletePlatformUser(item.id);
    } else {
      await deletePlatformRole(item.id);
    }
    deleteDialog.value = { open: false, type: '', item: null };
    await loadWorkspace();
    message.value = type === 'user' ? '用户已删除。' : '角色已删除。';
  } catch (deleteError) {
    error.value = deleteError.message || '删除失败。';
  } finally {
    busy.value = false;
  }
}

function roleUserCount(roleId) {
  return users.value.filter((user) => user.roleId === roleId).length;
}

function applicationLabel(id) {
  return applications.value.find((item) => item.value === id)?.label || id;
}

function scopeLabel(user) {
  if (user.scopeType === 'all') return '全部应用';
  const names = (user.applicationIds || []).map(applicationLabel);
  return names.length > 2 ? `${names.slice(0, 2).join('、')} 等 ${names.length} 个` : names.join('、') || '未配置';
}

function actionLabel(action) {
  return {
    user_created: '新增用户', user_updated: '编辑用户', user_status_changed: '状态变更',
    password_reset: '重置密码', user_deleted: '删除用户', role_created: '新增角色',
    role_updated: '编辑角色', role_deleted: '删除角色'
  }[action] || action;
}

watch(() => userDraft.value.scopeType, (scopeType) => {
  if (scopeType === 'all') userDraft.value.applicationIds = [];
});

onMounted(loadWorkspace);
</script>

<template>
  <div class="user-management-workspace">
    <div v-if="loading" class="notice">正在加载用户与权限...</div>
    <div v-if="error" class="notice bad">{{ error }}</div>
    <div v-if="message" class="notice">{{ message }}</div>

    <section class="um-surface">
      <header class="um-toolbar">
        <nav class="um-tabs" aria-label="用户管理视图">
          <button v-for="tab in workspace.tabs || []" :key="tab.key" type="button" :class="{ active: activeTab === tab.key }" @click="switchTab(tab.key)">
            {{ tab.label }} <span>{{ tab.count }}</span>
          </button>
        </nav>
        <div class="um-primary-actions">
          <button class="btn" type="button" :disabled="loading" @click="loadWorkspace">刷新</button>
          <button v-if="activeTab === 'users' && canManage" class="btn primary" type="button" @click="openCreateUser">新增用户</button>
          <button v-if="activeTab === 'roles' && canManage" class="btn primary" type="button" @click="openCreateRole">新增角色</button>
        </div>
      </header>

      <template v-if="activeTab === 'users'">
        <div class="um-filters">
          <label><span>搜索用户</span><input v-model="keyword" type="search" placeholder="姓名、用户名、邮箱或手机号"></label>
          <label><span>角色</span><select v-model="roleFilter"><option value="all">全部角色</option><option v-for="role in roles" :key="role.id" :value="role.id">{{ role.name }}</option></select></label>
          <label><span>状态</span><select v-model="statusFilter"><option value="all">全部状态</option><option value="enabled">已启用</option><option value="disabled">已禁用</option></select></label>
          <span class="um-filter-result">共 {{ filteredUsers.length }} 人</span>
        </div>
        <div class="um-table-wrap" aria-label="用户列表">
          <table class="data-table um-table">
            <thead><tr><th>用户</th><th>角色</th><th>应用范围</th><th>状态</th><th>最后登录</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="user in filteredUsers" :key="user.id">
                <td><div class="um-user-cell"><span>{{ user.name?.slice(0, 1) }}</span><div><strong>{{ user.name }}</strong><small>{{ user.username }} · {{ user.email || '-' }}</small></div></div></td>
                <td><strong>{{ user.roleName }}</strong><small v-if="user.mustChangePassword" class="um-warning-text">已设置改密提醒</small></td>
                <td><span class="um-scope">{{ scopeLabel(user) }}</span></td>
                <td><span class="status" :class="user.status === 'enabled' ? 'ok' : 'gray'">{{ user.status === 'enabled' ? '已启用' : '已禁用' }}</span></td>
                <td>{{ user.lastLoginAt || '从未登录' }}</td>
                <td><div class="row-actions um-row-actions"><button class="link" type="button" @click="openUserDrawer(user)">查看</button><button v-if="canManage" class="link" type="button" @click="openUserDrawer(user, 'edit')">编辑</button><button v-if="canManage" class="link" type="button" :disabled="busy" @click="toggleUserStatus(user)">{{ user.status === 'enabled' ? '禁用' : '启用' }}</button><button v-if="canManage" class="link" type="button" :disabled="busy" @click="resetPassword(user)">重置密码</button><button v-if="canManage" class="link danger-text" type="button" @click="requestDelete('user', user)">删除</button></div></td>
              </tr>
            </tbody>
          </table>
          <div v-if="!filteredUsers.length" class="empty-state">没有符合条件的平台用户。</div>
        </div>
      </template>

      <template v-else-if="activeTab === 'roles'">
        <div class="um-section-caption"><div><strong>角色权限矩阵</strong><span>预置角色用于稳定授权基线，自定义角色可按实际职责维护。</span></div><span>{{ roles.length }} 个角色</span></div>
        <div class="um-table-wrap" aria-label="角色与权限">
          <table class="data-table um-table">
            <thead><tr><th>角色</th><th>类型</th><th>数据范围</th><th>权限数</th><th>用户数</th><th>更新时间</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="role in roles" :key="role.id">
                <td><strong>{{ role.name }}</strong><small>{{ role.description }}</small></td>
                <td><span class="status" :class="role.preset ? 'gray' : 'ok'">{{ role.preset ? '预置' : '自定义' }}</span></td>
                <td>{{ role.dataScope === 'all' ? '全部应用' : '指定应用' }}</td>
                <td>{{ role.permissionKeys?.length || 0 }}</td><td>{{ roleUserCount(role.id) }}</td><td>{{ role.updatedAt }}</td>
                <td><div class="row-actions um-row-actions"><button class="link" type="button" @click="openRoleDrawer(role)">查看权限</button><button v-if="canManage" class="link" type="button" @click="openRoleDrawer(role, 'edit')">编辑</button><button v-if="canManage && !role.preset" class="link danger-text" type="button" @click="requestDelete('role', role)">删除</button></div></td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>

      <template v-else>
        <div class="um-filters um-audit-filters">
          <label><span>搜索审计</span><input v-model="keyword" type="search" placeholder="操作人、对象或内容"></label>
          <label><span>操作类型</span><select v-model="auditActionFilter"><option value="all">全部操作</option><option v-for="action in auditActions" :key="action" :value="action">{{ actionLabel(action) }}</option></select></label>
          <span class="um-filter-result">共 {{ filteredAuditLogs.length }} 条</span>
        </div>
        <div class="um-table-wrap" aria-label="操作审计">
          <table class="data-table um-table">
            <thead><tr><th>时间</th><th>操作人</th><th>操作</th><th>对象</th><th>详情</th></tr></thead>
            <tbody><tr v-for="log in filteredAuditLogs" :key="log.id"><td>{{ log.createdAt }}</td><td>{{ log.operator }}</td><td><span class="um-audit-action">{{ actionLabel(log.action) }}</span></td><td>{{ log.targetName }}<small>{{ log.targetId }}</small></td><td>{{ log.detail }}</td></tr></tbody>
          </table>
          <div v-if="!filteredAuditLogs.length" class="empty-state">暂无符合条件的审计记录。</div>
        </div>
      </template>
    </section>

    <div v-if="drawer.open" class="um-drawer-backdrop" @mousedown.self="closeDrawer">
      <form v-if="drawer.type === 'user'" class="um-drawer" @submit.prevent="saveUser">
        <header><div><h2>{{ drawer.mode === 'create' ? '新增用户' : drawer.mode === 'edit' ? '编辑用户' : '用户详情' }}</h2><p>平台账号、分配角色和应用范围在此统一维护。</p></div><button class="icon-btn" title="关闭" type="button" @click="closeDrawer">×</button></header>
        <div class="um-drawer-body">
          <section class="um-form-section"><h3>基本信息</h3><div class="um-form-grid">
            <label class="field"><span>姓名</span><input v-model.trim="userDraft.name" :disabled="drawer.mode === 'view'" required></label>
            <label class="field" :class="{ 'has-error': usernameError }"><span>用户名</span><input v-model.trim="userDraft.username" :disabled="drawer.mode === 'view'" pattern="[A-Za-z][A-Za-z0-9._-]{2,31}" :aria-invalid="Boolean(usernameError)" :aria-describedby="usernameError ? 'username-format-error' : undefined" required @blur="validateUsername" @input="handleUsernameInput"><small v-if="usernameError" id="username-format-error" class="field-error">{{ usernameError }}</small></label>
            <label class="field"><span>邮箱</span><input v-model.trim="userDraft.email" :disabled="drawer.mode === 'view'" type="email"></label>
            <label class="field"><span>手机号</span><input v-model.trim="userDraft.phone" :disabled="drawer.mode === 'view'"></label>
            <template v-if="drawer.mode === 'create'"><label class="field"><span>初始密码</span><input v-model="userDraft.password" minlength="8" type="password" required></label><label class="field"><span>确认密码</span><input v-model="passwordConfirm" minlength="8" type="password" required></label></template>
          </div></section>
          <section class="um-form-section"><h3>分配角色与应用范围</h3><div class="um-form-grid">
            <label class="field span-2"><span>分配角色</span><select v-model="userDraft.roleId" :disabled="drawer.mode === 'view'" required><option v-for="role in roles" :key="role.id" :value="role.id">{{ role.name }} · {{ role.description }}</option></select></label>
            <div class="field span-2"><span>应用范围</span><div class="um-segments"><label :class="{ active: userDraft.scopeType === 'all' }"><input v-model="userDraft.scopeType" type="radio" value="all" :disabled="drawer.mode === 'view'">全部应用</label><label :class="{ active: userDraft.scopeType === 'applications' }"><input v-model="userDraft.scopeType" type="radio" value="applications" :disabled="drawer.mode === 'view'">指定应用</label></div></div>
            <div v-if="userDraft.scopeType === 'applications'" class="um-application-list span-2"><label v-for="application in applications" :key="application.id || application.value"><input v-model="userDraft.applicationIds" type="checkbox" :value="application.value" :disabled="drawer.mode === 'view'"> <span><strong>{{ application.label }}</strong><small>{{ application.value }}</small></span></label></div>
          </div></section>
          <section class="um-form-section"><h3>账号策略</h3><div class="um-inline-checks"><label><input v-model="userDraft.status" type="checkbox" true-value="enabled" false-value="disabled" :disabled="drawer.mode === 'view'">启用账号</label><label><input v-model="userDraft.mustChangePassword" type="checkbox" :disabled="drawer.mode === 'view'">首次登录提醒修改密码</label></div></section>
          <div v-if="error" class="notice bad">{{ error }}</div>
        </div>
        <footer><button class="btn" type="button" @click="closeDrawer">{{ drawer.mode === 'view' ? '关闭' : '取消' }}</button><button v-if="drawer.mode === 'view' && canManage" class="btn primary" type="button" @click="drawer.mode = 'edit'">编辑</button><button v-else-if="canManage" class="btn primary" type="submit" :disabled="busy">{{ busy ? '保存中...' : '保存用户' }}</button></footer>
      </form>

      <form v-else class="um-drawer um-role-drawer" @submit.prevent="saveRole">
        <header><div><h2>{{ drawer.mode === 'create' ? '新增角色' : drawer.mode === 'edit' ? '编辑角色' : '角色权限' }}</h2><p>权限采用菜单可见与操作能力两层控制。</p></div><button class="icon-btn" title="关闭" type="button" @click="closeDrawer">×</button></header>
        <div class="um-drawer-body">
          <section class="um-form-section"><div class="um-form-grid"><label class="field"><span>角色名称</span><input v-model.trim="roleDraft.name" :disabled="drawer.mode === 'view' || roleDraft.preset" required></label><label class="field"><span>数据范围</span><select v-model="roleDraft.dataScope" :disabled="drawer.mode === 'view' || roleDraft.preset"><option value="all">全部应用</option><option value="applications">按用户指定应用</option></select></label><label class="field span-2"><span>角色说明</span><textarea v-model.trim="roleDraft.description" :disabled="drawer.mode === 'view' || roleDraft.preset"></textarea></label></div></section>
          <section class="um-form-section"><h3>菜单权限</h3><div class="um-permission-grid"><label v-for="permission in menuPermissions" :key="permission.key"><input v-model="roleDraft.permissionKeys" type="checkbox" :value="permission.key" :disabled="drawer.mode === 'view'"><span><strong>{{ permission.name }}</strong><small>{{ permission.description }}</small></span></label></div></section>
          <section class="um-form-section"><h3>操作权限</h3><div class="um-permission-grid"><label v-for="permission in actionPermissions" :key="permission.key"><input v-model="roleDraft.permissionKeys" type="checkbox" :value="permission.key" :disabled="drawer.mode === 'view'"><span><strong>{{ permission.name }}</strong><small>{{ permission.description }}</small></span></label></div></section>
          <div v-if="roleDraft.preset && drawer.mode === 'edit'" class="notice warn">预置角色仅支持调整权限分配，名称、说明和数据范围不可修改。</div><div v-else-if="roleDraft.preset" class="notice warn">预置角色的身份信息受保护，可点击编辑调整权限分配。</div><div v-if="error" class="notice bad">{{ error }}</div>
        </div>
        <footer><button class="btn" type="button" @click="closeDrawer">{{ drawer.mode === 'view' ? '关闭' : '取消' }}</button><button v-if="drawer.mode === 'view' && canManage" class="btn primary" type="button" @click="drawer.mode = 'edit'">编辑</button><button v-else-if="canManage" class="btn primary" type="submit" :disabled="busy">{{ busy ? '保存中...' : '保存角色' }}</button></footer>
      </form>
    </div>

    <div v-if="deleteDialog.open" class="modal-backdrop">
      <section class="modal um-dialog" role="dialog" aria-modal="true"><div class="modal-head compact"><div><h2>确认删除{{ deleteDialog.type === 'user' ? '用户' : '角色' }}</h2><p>系统会校验管理员数量和角色引用，只有安全时才会删除。</p></div><button class="icon-btn" title="关闭" type="button" @click="deleteDialog.open = false">×</button></div><div class="modal-body"><strong>{{ deleteDialog.item?.name }}</strong><p>{{ deleteDialog.type === 'user' ? deleteDialog.item?.username : deleteDialog.item?.description }}</p><div v-if="error" class="notice bad">{{ error }}</div></div><div class="modal-actions"><button class="btn" type="button" @click="deleteDialog.open = false">取消</button><button v-if="canManage" class="btn danger" type="button" :disabled="busy" @click="confirmDelete">确认删除</button></div></section>
    </div>

    <div v-if="passwordDialog.open" class="modal-backdrop">
      <section class="modal um-dialog" role="dialog" aria-modal="true"><div class="modal-head compact"><div><h2>临时密码已生成</h2><p>仅在本次弹窗展示，请通过安全渠道交给 {{ passwordDialog.user?.name }}。</p></div><button class="icon-btn" title="关闭" type="button" @click="passwordDialog.open = false">×</button></div><div class="modal-body"><label class="field"><span>临时密码</span><input :value="passwordDialog.temporaryPassword" readonly></label><div class="notice warn">建议用户首次登录后及时修改密码。</div></div><div class="modal-actions"><button class="btn primary" type="button" @click="passwordDialog.open = false">我已记录</button></div></section>
    </div>
  </div>
</template>

<style scoped>
.user-management-workspace { display: grid; gap: 14px; min-width: 0; color: #172033; }
.um-surface { min-width: 0; overflow: hidden; border: 1px solid #dce3ee; border-radius: 7px; background: #fff; }
.um-toolbar, .um-section-caption { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 0 16px; border-bottom: 1px solid #e6eaf0; }
.um-tabs { display: flex; gap: 24px; }
.um-tabs button { border: 0; border-bottom: 2px solid transparent; padding: 15px 1px 13px; background: transparent; color: #667085; cursor: pointer; }
.um-tabs button.active { border-color: #2563eb; color: #1d4ed8; font-weight: 700; }
.um-tabs span { margin-left: 5px; color: #8a94a4; font-size: 12px; }
.um-primary-actions, .um-row-actions { display: flex; align-items: center; gap: 8px; }
.um-filters { display: grid; grid-template-columns: minmax(260px, 1.4fr) minmax(150px, .6fr) minmax(150px, .6fr) auto; gap: 10px; align-items: end; padding: 14px 16px; background: #f8fafc; }
.um-filters label { display: grid; gap: 5px; min-width: 0; color: #667085; font-size: 12px; }
.um-filters input, .um-filters select { width: 100%; min-width: 0; height: 36px; border: 1px solid #cfd7e3; border-radius: 5px; background: #fff; color: #172033; padding: 0 10px; }
.um-filter-result { align-self: center; color: #667085; font-size: 13px; white-space: nowrap; }
.um-audit-filters { grid-template-columns: minmax(260px, 1fr) minmax(180px, .4fr) auto; }
.um-table-wrap { min-width: 0; overflow-x: auto; }
.um-table { min-width: 980px; }
.um-table th { white-space: nowrap; }
.um-table td { vertical-align: middle; }
.um-table td > small, .um-table td > strong { display: block; }
.um-table td > small { max-width: 280px; margin-top: 4px; color: #7a8597; overflow-wrap: anywhere; }
.um-user-cell { display: flex; align-items: center; gap: 10px; }
.um-user-cell > span { display: grid; flex: 0 0 34px; width: 34px; height: 34px; place-items: center; border-radius: 50%; background: #e8f0ff; color: #1d4ed8; font-weight: 700; }
.um-user-cell strong, .um-user-cell small { display: block; }
.um-user-cell small { margin-top: 3px; color: #7a8597; }
.um-scope { display: inline-block; max-width: 220px; overflow-wrap: anywhere; }
.um-warning-text { color: #b45309 !important; }
.um-row-actions { flex-wrap: wrap; min-width: 240px; }
.danger-text { color: #c63f3f !important; }
.um-section-caption { min-height: 68px; background: #f8fafc; }
.um-section-caption strong, .um-section-caption span { display: block; }
.um-section-caption span { margin-top: 4px; color: #667085; font-size: 12px; }
.um-audit-action { color: #2459b8; font-weight: 700; }
.um-drawer-backdrop { position: fixed; z-index: 80; inset: 0; display: flex; justify-content: flex-end; background: rgba(15, 23, 42, .42); }
.um-drawer { display: grid; grid-template-rows: auto minmax(0, 1fr) auto; width: min(720px, 94vw); height: 100%; background: #fff; box-shadow: -12px 0 36px rgba(15, 23, 42, .18); }
.um-drawer > header, .um-drawer > footer { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding: 16px 20px; border-bottom: 1px solid #e4e8ef; }
.um-drawer > footer { justify-content: flex-end; border-top: 1px solid #e4e8ef; border-bottom: 0; }
.um-drawer h2, .um-drawer p { margin: 0; }
.um-drawer h2 { font-size: 20px; }
.um-drawer p { margin-top: 5px; color: #667085; font-size: 13px; }
.um-drawer-body { min-height: 0; overflow-y: auto; padding: 18px 20px 28px; }
.um-form-section { padding: 0 0 20px; }
.um-form-section + .um-form-section { padding-top: 20px; border-top: 1px solid #e7ebf1; }
.um-form-section h3 { margin: 0 0 13px; font-size: 14px; }
.um-form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.um-form-grid textarea { min-height: 78px; resize: vertical; }
.field.has-error input { border-color: #dc2626; box-shadow: 0 0 0 1px rgba(220, 38, 38, .08); }
.field-error { color: #c63f3f; font-size: 12px; line-height: 1.45; }
.um-segments { display: grid; grid-template-columns: 1fr 1fr; gap: 0; margin-top: 7px; }
.um-segments label { padding: 9px 12px; border: 1px solid #cfd7e3; background: #fff; color: #667085; text-align: center; cursor: pointer; }
.um-segments label:first-child { border-radius: 5px 0 0 5px; }
.um-segments label:last-child { border-left: 0; border-radius: 0 5px 5px 0; }
.um-segments label.active { border-color: #2563eb; background: #eff6ff; color: #1d4ed8; font-weight: 700; }
.um-segments input { position: absolute; width: 1px; height: 1px; opacity: 0; pointer-events: none; }
.um-application-list, .um-permission-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.um-application-list label, .um-permission-grid label { display: flex; align-items: flex-start; gap: 9px; min-width: 0; padding: 10px; border: 1px solid #dce3ee; border-radius: 5px; background: #fff; }
.um-application-list input, .um-permission-grid input { margin-top: 3px; }
.um-application-list strong, .um-application-list small, .um-permission-grid strong, .um-permission-grid small { display: block; overflow-wrap: anywhere; }
.um-application-list small, .um-permission-grid small { margin-top: 3px; color: #7a8597; font-size: 12px; }
.um-inline-checks { display: flex; flex-wrap: wrap; gap: 22px; }
.um-inline-checks label { display: flex; align-items: center; gap: 8px; }
.um-role-drawer { width: min(820px, 94vw); }
.um-dialog { width: min(520px, 92vw); }
.um-dialog .modal-body p { color: #667085; }
@media (max-width: 960px) { .um-toolbar { align-items: flex-start; flex-direction: column; padding-top: 12px; } .um-filters, .um-audit-filters { grid-template-columns: 1fr 1fr; } }
@media (max-width: 640px) { .um-form-grid, .um-application-list, .um-permission-grid, .um-filters, .um-audit-filters { grid-template-columns: 1fr; } .um-tabs { gap: 12px; overflow-x: auto; } .um-primary-actions { padding-bottom: 12px; } }
</style>
