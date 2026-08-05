package com.aitestpilot.workbench.usermanagement;

import com.aitestpilot.workbench.security.CurrentUserProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class UserManagementService {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z][A-Za-z0-9._-]{2,31}");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final String SYSTEM_ADMIN_ROLE = "role_system_admin";

    private final UserManagementStore store;
    private final CurrentUserProvider currentUserProvider;
    private final List<PermissionDefinition> permissions;
    private UserManagementStore.State state;

    public UserManagementService(UserManagementStore store) {
        this(store, new CurrentUserProvider());
    }

    @Autowired
    public UserManagementService(UserManagementStore store, CurrentUserProvider currentUserProvider) {
        this.store = store;
        this.currentUserProvider = currentUserProvider;
        this.permissions = permissionDefinitions();
        this.state = store.load();
        if (state.getUsers().isEmpty() && state.getRoles().isEmpty()) {
            seed();
            persist();
        } else if (migrateSystemAdministratorPermissions()) {
            persist();
        }
    }

    public synchronized UserManagementStore.StoredUser findStoredUserByUsername(String username) {
        if (!hasText(username)) return null;
        String normalized = username.trim().toLowerCase(Locale.ROOT);
        for (UserManagementStore.StoredUser user : state.getUsers()) {
            if (user.getUsername() != null && normalized.equals(user.getUsername().toLowerCase(Locale.ROOT))) {
                return user;
            }
        }
        return null;
    }

    public synchronized UserManagementStore.StoredUser findStoredUserById(String id) {
        if (!hasText(id)) return null;
        for (UserManagementStore.StoredUser user : state.getUsers()) {
            if (id.equals(user.getId())) return user;
        }
        return null;
    }

    public synchronized UserRole roleById(String id) {
        if (!hasText(id)) return null;
        for (UserRole role : state.getRoles()) {
            if (id.equals(role.getId())) return copyRole(role);
        }
        return null;
    }

    public synchronized void recordAuthenticationAudit(String action, String targetId, String targetName, String detail) {
        audit(action, "user", targetId, targetName, detail);
        persist();
    }

    public synchronized void markLoginSucceeded(String id) {
        UserManagementStore.StoredUser user = storedUser(id);
        user.setLastLoginAt(now());
        persist();
    }

    public synchronized UserManagementSummary summary() {
        List<PlatformUser> users = users();
        int enabled = 0;
        int scoped = 0;
        for (PlatformUser user : users) {
            if ("enabled".equals(user.getStatus())) enabled++;
            if ("applications".equals(user.getScopeType())) scoped++;
        }
        int customRoles = 0;
        for (UserRole role : state.getRoles()) if (!role.isPreset()) customRoles++;
        List<UserManagementSummary.Tab> tabs = Arrays.asList(
                new UserManagementSummary.Tab("users", "用户列表", users.size()),
                new UserManagementSummary.Tab("roles", "角色与权限", state.getRoles().size()),
                new UserManagementSummary.Tab("audit", "操作审计", state.getAuditLogs().size()));
        List<UserManagementSummary.Metric> metrics = Arrays.asList(
                new UserManagementSummary.Metric("total", "平台用户", users.size(), "blue"),
                new UserManagementSummary.Metric("enabled", "已启用", enabled, "green"),
                new UserManagementSummary.Metric("scoped", "应用级授权", scoped, "cyan"),
                new UserManagementSummary.Metric("customRoles", "自定义角色", customRoles, "orange"));
        return new UserManagementSummary(tabs, metrics, users, roles(), permissionDefinitions(), auditLogs());
    }

    public synchronized List<PlatformUser> users() {
        List<PlatformUser> result = new ArrayList<PlatformUser>();
        for (UserManagementStore.StoredUser stored : state.getUsers()) result.add(toView(stored));
        return result;
    }

    public synchronized PlatformUser createUser(PlatformUserRequest request) {
        validateUserRequest(request, null, true);
        String now = now();
        UserManagementStore.StoredUser user = new UserManagementStore.StoredUser();
        user.setId("user_" + shortId());
        applyUserRequest(user, request);
        user.setPasswordHash(PasswordHasher.hash(request.getPassword()));
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        state.getUsers().add(0, user);
        audit("user_created", "user", user.getId(), user.getName(), "创建平台用户 " + user.getUsername());
        persist();
        return toView(user);
    }

    public synchronized PlatformUser updateUser(String id, PlatformUserRequest request) {
        UserManagementStore.StoredUser user = storedUser(id);
        validateUserRequest(request, id, false);
        ensureAdminChangeSafe(user, request.getRoleId(), request.getStatus());
        applyUserRequest(user, request);
        if (hasText(request.getPassword())) user.setPasswordHash(PasswordHasher.hash(request.getPassword()));
        user.setUpdatedAt(now());
        audit("user_updated", "user", user.getId(), user.getName(), "更新用户资料和授权范围");
        persist();
        return toView(user);
    }

    public synchronized PlatformUser changeStatus(String id, String status) {
        requireStatus(status);
        UserManagementStore.StoredUser user = storedUser(id);
        ensureAdminChangeSafe(user, user.getRoleId(), status);
        user.setStatus(status);
        user.setUpdatedAt(now());
        audit("user_status_changed", "user", user.getId(), user.getName(), "状态变更为 " + status);
        persist();
        return toView(user);
    }

    public synchronized PasswordResetResult resetPassword(String id, PasswordResetRequest request) {
        UserManagementStore.StoredUser user = storedUser(id);
        String password = request == null ? null : request.getNewPassword();
        if (!hasText(password)) password = temporaryPassword();
        requirePassword(password);
        user.setPasswordHash(PasswordHasher.hash(password));
        user.setMustChangePassword(true);
        user.setUpdatedAt(now());
        audit("password_reset", "user", user.getId(), user.getName(), "重置本地登录密码，首次登录不强制修改");
        persist();
        return new PasswordResetResult(user.getId(), password, true);
    }

    public synchronized boolean deleteUser(String id) {
        UserManagementStore.StoredUser user = storedUser(id);
        if (isLastEnabledAdmin(user)) {
            throw new IllegalStateException("the last enabled system administrator cannot be deleted");
        }
        state.getUsers().remove(user);
        audit("user_deleted", "user", user.getId(), user.getName(), "删除平台用户 " + user.getUsername());
        persist();
        return true;
    }

    public synchronized List<UserRole> roles() {
        List<UserRole> result = new ArrayList<UserRole>();
        for (UserRole role : state.getRoles()) result.add(copyRole(role));
        return result;
    }

    public synchronized UserRole createRole(UserRoleRequest request) {
        validateRoleRequest(request, null);
        String now = now();
        UserRole role = new UserRole();
        role.setId("role_" + shortId());
        role.setPreset(false);
        applyRoleRequest(role, request);
        role.setCreatedAt(now);
        role.setUpdatedAt(now);
        state.getRoles().add(role);
        audit("role_created", "role", role.getId(), role.getName(), "创建自定义角色");
        persist();
        return copyRole(role);
    }

    public synchronized UserRole updateRole(String id, UserRoleRequest request) {
        UserRole role = role(id);
        validateRoleRequest(request, id);
        if (role.isPreset()) {
            if (!role.getName().equals(request.getName().trim())
                    || !role.getDescription().equals(trim(request.getDescription()))
                    || !role.getDataScope().equals(request.getDataScope())) {
                throw new IllegalStateException("preset role identity cannot be changed");
            }
            role.setPermissionKeys(unique(request.getPermissionKeys()));
        } else {
            applyRoleRequest(role, request);
        }
        role.setUpdatedAt(now());
        audit("role_updated", "role", role.getId(), role.getName(), role.isPreset() ? "更新预置角色权限分配" : "更新角色权限");
        persist();
        return copyRole(role);
    }

    public synchronized boolean deleteRole(String id) {
        UserRole role = role(id);
        if (role.isPreset()) throw new IllegalStateException("preset role cannot be deleted");
        for (UserManagementStore.StoredUser user : state.getUsers()) {
            if (id.equals(user.getRoleId())) throw new IllegalStateException("role is assigned to users");
        }
        state.getRoles().remove(role);
        audit("role_deleted", "role", role.getId(), role.getName(), "删除自定义角色");
        persist();
        return true;
    }

    public synchronized List<PermissionDefinition> permissions() { return permissionDefinitions(); }
    public synchronized List<UserAuditLog> auditLogs() { return new ArrayList<UserAuditLog>(state.getAuditLogs()); }

    private void seed() {
        String createdAt = now();
        List<String> all = new ArrayList<String>();
        for (PermissionDefinition permission : permissions) all.add(permission.getKey());
        state.getRoles().add(seedRole(SYSTEM_ADMIN_ROLE, "系统管理员", "平台全量管理权限", all, "all", createdAt));
        state.getRoles().add(seedRole("role_qa_lead", "QA 负责人", "测试资产、执行和报告管理", Arrays.asList(
                "menu.dashboard.view", "menu.recording.view", "menu.scenario.view", "menu.data.view",
                "menu.execution.view", "menu.report.view", "menu.users.view", "action.recording.manage",
                "action.scenario.manage", "action.data.manage", "action.execution.run", "action.report.export"), "all", createdAt));
        state.getRoles().add(seedRole("role_test_engineer", "测试工程师", "在授权应用内维护并执行测试", Arrays.asList(
                "menu.dashboard.view", "menu.recording.view", "menu.scenario.view", "menu.data.view",
                "menu.execution.view", "menu.report.view", "action.recording.manage", "action.scenario.manage",
                "action.execution.run"), "applications", createdAt));
        state.getRoles().add(seedRole("role_readonly", "只读成员", "查看授权应用的测试资产和报告", Arrays.asList(
                "menu.dashboard.view", "menu.recording.view", "menu.scenario.view", "menu.execution.view",
                "menu.report.view"), "applications", createdAt));

        state.getUsers().add(seedUser("user_admin", "系统管理员", "admin", "admin@aitestpilot.local", "", SYSTEM_ADMIN_ROLE,
                "all", Collections.<String>emptyList(), "enabled", false, "2026-08-04 09:00:00", createdAt));
        state.getUsers().add(seedUser("user_qa_lead", "赵敏", "zhaomin", "zhaomin@example.com", "13800138001", "role_qa_lead",
                "all", Collections.<String>emptyList(), "enabled", false, "2026-08-04 08:45:00", createdAt));
        state.getUsers().add(seedUser("user_test_engineer", "陈曦", "chenxi", "chenxi@example.com", "13800138002", "role_test_engineer",
                "applications", Arrays.asList("app_001", "app_member"), "enabled", false, "2026-08-03 17:20:00", createdAt));
        state.getUsers().add(seedUser("user_readonly", "观察员", "viewer", "viewer@example.com", "", "role_readonly",
                "applications", Arrays.asList("app_001"), "disabled", true, "", createdAt));
    }

    private UserRole seedRole(String id, String name, String description, List<String> keys, String dataScope, String now) {
        UserRole role = new UserRole();
        role.setId(id); role.setName(name); role.setDescription(description); role.setPreset(true);
        role.setPermissionKeys(keys); role.setDataScope(dataScope); role.setCreatedAt(now); role.setUpdatedAt(now);
        return role;
    }

    private UserManagementStore.StoredUser seedUser(String id, String name, String username, String email, String phone,
            String roleId, String scopeType, List<String> applicationIds, String status, boolean mustChange,
            String lastLoginAt, String createdAt) {
        UserManagementStore.StoredUser user = new UserManagementStore.StoredUser();
        user.setId(id); user.setName(name); user.setUsername(username); user.setEmail(email); user.setPhone(phone);
        user.setPasswordHash(PasswordHasher.hash("Admin123!")); user.setRoleId(roleId); user.setScopeType(scopeType);
        user.setApplicationIds(new ArrayList<String>(applicationIds)); user.setStatus(status);
        user.setMustChangePassword(mustChange); user.setLastLoginAt(lastLoginAt);
        user.setCreatedAt(createdAt); user.setUpdatedAt(createdAt);
        return user;
    }

    private List<PermissionDefinition> permissionDefinitions() {
        return Arrays.asList(
                permission("menu.dashboard.view", "工作台", "menu", "查看工作台"),
                permission("menu.recording.view", "录制中心", "menu", "查看录制资产"),
                permission("menu.scenario.view", "场景编排", "menu", "查看业务场景"),
                permission("menu.data.view", "数据管理", "menu", "查看测试数据"),
                permission("menu.execution.view", "执行中心", "menu", "查看执行任务"),
                permission("menu.report.view", "报告中心", "menu", "查看测试报告"),
                permission("menu.users.view", "用户管理", "menu", "查看平台用户和角色"),
                permission("menu.settings.view", "系统设置", "menu", "查看系统设置"),
                permission("action.recording.manage", "管理录制", "action", "新增、编辑和删除录制"),
                permission("action.scenario.manage", "管理场景", "action", "新增、编辑和发布场景"),
                permission("action.data.manage", "管理数据", "action", "维护应用、环境和测试数据"),
                permission("action.execution.run", "运行测试", "action", "发起、取消和重试执行"),
                permission("action.report.export", "导出报告", "action", "导出测试报告"),
                permission("action.users.manage", "管理用户", "action", "维护用户、角色和授权范围"),
                permission("action.settings.manage", "管理系统设置", "action", "修改系统设置"));
    }

    private boolean migrateSystemAdministratorPermissions() {
        UserRole administrator = null;
        for (UserRole role : state.getRoles()) {
            if (SYSTEM_ADMIN_ROLE.equals(role.getId())) {
                administrator = role;
                break;
            }
        }
        if (administrator == null) return false;

        boolean changed = false;
        List<String> keys = administrator.getPermissionKeys();
        if (!keys.contains("menu.settings.view")) {
            keys.add("menu.settings.view");
            changed = true;
        }
        if (!keys.contains("action.settings.manage")) {
            keys.add("action.settings.manage");
            changed = true;
        }
        return changed;
    }

    private PermissionDefinition permission(String key, String name, String group, String description) {
        return new PermissionDefinition(key, name, group, description);
    }

    private void validateUserRequest(PlatformUserRequest request, String currentId, boolean creating) {
        if (request == null) throw new IllegalArgumentException("user request is required");
        requireText(request.getName(), "name is required");
        if (!hasText(request.getUsername()) || !USERNAME_PATTERN.matcher(request.getUsername().trim()).matches()) {
            throw new IllegalArgumentException("username format is invalid");
        }
        String username = request.getUsername().trim().toLowerCase(Locale.ROOT);
        for (UserManagementStore.StoredUser existing : state.getUsers()) {
            if (!existing.getId().equals(currentId) && existing.getUsername().toLowerCase(Locale.ROOT).equals(username)) {
                throw new IllegalArgumentException("username already exists");
            }
        }
        if (hasText(request.getEmail()) && !EMAIL_PATTERN.matcher(request.getEmail().trim()).matches()) {
            throw new IllegalArgumentException("email format is invalid");
        }
        if (creating || hasText(request.getPassword())) requirePassword(request.getPassword());
        role(request.getRoleId());
        requireScope(request.getScopeType(), request.getApplicationIds());
        requireStatus(request.getStatus());
    }

    private void validateRoleRequest(UserRoleRequest request, String currentId) {
        if (request == null) throw new IllegalArgumentException("role request is required");
        requireText(request.getName(), "role name is required");
        for (UserRole existing : state.getRoles()) {
            if (!existing.getId().equals(currentId) && existing.getName().equalsIgnoreCase(request.getName().trim())) {
                throw new IllegalArgumentException("role name already exists");
            }
        }
        if (request.getPermissionKeys() == null || request.getPermissionKeys().isEmpty()) {
            throw new IllegalArgumentException("at least one permission is required");
        }
        Set<String> valid = new LinkedHashSet<String>();
        for (PermissionDefinition permission : permissions) valid.add(permission.getKey());
        for (String key : request.getPermissionKeys()) {
            if (!valid.contains(key)) throw new IllegalArgumentException("permission is invalid: " + key);
        }
        if (!"all".equals(request.getDataScope()) && !"applications".equals(request.getDataScope())) {
            throw new IllegalArgumentException("dataScope must be all or applications");
        }
    }

    private void applyUserRequest(UserManagementStore.StoredUser user, PlatformUserRequest request) {
        user.setName(request.getName().trim());
        user.setUsername(request.getUsername().trim());
        user.setEmail(trim(request.getEmail()));
        user.setPhone(trim(request.getPhone()));
        user.setRoleId(request.getRoleId());
        user.setScopeType(request.getScopeType());
        user.setApplicationIds("all".equals(request.getScopeType())
                ? new ArrayList<String>() : unique(request.getApplicationIds()));
        user.setStatus(request.getStatus());
        user.setMustChangePassword(request.isMustChangePassword());
    }

    private void applyRoleRequest(UserRole role, UserRoleRequest request) {
        role.setName(request.getName().trim());
        role.setDescription(trim(request.getDescription()));
        role.setPermissionKeys(unique(request.getPermissionKeys()));
        role.setDataScope(request.getDataScope());
    }

    private void ensureAdminChangeSafe(UserManagementStore.StoredUser user, String nextRoleId, String nextStatus) {
        if (SYSTEM_ADMIN_ROLE.equals(user.getRoleId()) && "enabled".equals(user.getStatus())
                && (!SYSTEM_ADMIN_ROLE.equals(nextRoleId) || !"enabled".equals(nextStatus)) && enabledAdminCount() <= 1) {
            throw new IllegalStateException("the last enabled system administrator cannot be disabled");
        }
    }

    private boolean isLastEnabledAdmin(UserManagementStore.StoredUser user) {
        return SYSTEM_ADMIN_ROLE.equals(user.getRoleId()) && "enabled".equals(user.getStatus()) && enabledAdminCount() <= 1;
    }

    private int enabledAdminCount() {
        int count = 0;
        for (UserManagementStore.StoredUser user : state.getUsers()) {
            if (SYSTEM_ADMIN_ROLE.equals(user.getRoleId()) && "enabled".equals(user.getStatus())) count++;
        }
        return count;
    }

    private PlatformUser toView(UserManagementStore.StoredUser stored) {
        PlatformUser user = new PlatformUser();
        user.setId(stored.getId()); user.setName(stored.getName()); user.setUsername(stored.getUsername());
        user.setEmail(stored.getEmail()); user.setPhone(stored.getPhone()); user.setRoleId(stored.getRoleId());
        user.setRoleName(role(stored.getRoleId()).getName()); user.setScopeType(stored.getScopeType());
        user.setApplicationIds(stored.getApplicationIds()); user.setStatus(stored.getStatus());
        user.setMustChangePassword(stored.isMustChangePassword()); user.setLastLoginAt(stored.getLastLoginAt());
        user.setCreatedAt(stored.getCreatedAt()); user.setUpdatedAt(stored.getUpdatedAt());
        return user;
    }

    private UserRole copyRole(UserRole source) {
        UserRole role = new UserRole();
        role.setId(source.getId()); role.setName(source.getName()); role.setDescription(source.getDescription());
        role.setPreset(source.isPreset()); role.setPermissionKeys(source.getPermissionKeys());
        role.setDataScope(source.getDataScope()); role.setCreatedAt(source.getCreatedAt()); role.setUpdatedAt(source.getUpdatedAt());
        return role;
    }

    private UserManagementStore.StoredUser storedUser(String id) {
        for (UserManagementStore.StoredUser user : state.getUsers()) if (user.getId().equals(id)) return user;
        throw new IllegalArgumentException("user not found: " + id);
    }

    private UserRole role(String id) {
        for (UserRole role : state.getRoles()) if (role.getId().equals(id)) return role;
        throw new IllegalArgumentException("role not found: " + id);
    }

    private void audit(String action, String targetType, String targetId, String targetName, String detail) {
        UserAuditLog log = new UserAuditLog();
        log.setId("audit_" + shortId()); log.setOperator(currentUserProvider.currentNameOrSystem()); log.setAction(action);
        log.setTargetType(targetType); log.setTargetId(targetId); log.setTargetName(targetName);
        log.setDetail(detail); log.setCreatedAt(now());
        state.getAuditLogs().add(0, log);
        while (state.getAuditLogs().size() > 500) state.getAuditLogs().remove(state.getAuditLogs().size() - 1);
    }

    private void persist() { store.save(state); }
    private String now() { return LocalDateTime.now().format(TIME_FORMAT); }
    private String shortId() { return UUID.randomUUID().toString().replace("-", "").substring(0, 12); }
    private String temporaryPassword() { return "Tmp" + shortId().substring(0, 8) + "!9"; }
    private boolean hasText(String value) { return value != null && !value.trim().isEmpty(); }
    private String trim(String value) { return value == null ? "" : value.trim(); }
    private void requireText(String value, String message) { if (!hasText(value)) throw new IllegalArgumentException(message); }
    private void requirePassword(String password) {
        if (!hasText(password) || password.length() < 8) throw new IllegalArgumentException("password must contain at least 8 characters");
    }
    private void requireStatus(String status) {
        if (!"enabled".equals(status) && !"disabled".equals(status)) throw new IllegalArgumentException("status must be enabled or disabled");
    }
    private void requireScope(String scopeType, List<String> applicationIds) {
        if (!"all".equals(scopeType) && !"applications".equals(scopeType)) {
            throw new IllegalArgumentException("scopeType must be all or applications");
        }
        if ("applications".equals(scopeType) && (applicationIds == null || applicationIds.isEmpty())) {
            throw new IllegalArgumentException("at least one application is required");
        }
    }
    private List<String> unique(List<String> values) {
        if (values == null) return new ArrayList<String>();
        return new ArrayList<String>(new LinkedHashSet<String>(values));
    }
}
