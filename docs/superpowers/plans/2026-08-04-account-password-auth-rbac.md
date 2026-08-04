# Account Password Authentication and RBAC Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add real username/password login, server-side sessions, menu/API RBAC, and application data-scope enforcement without resetting existing persisted users or business data.

**Architecture:** Spring Security owns authentication, CSRF, session persistence, and route authorization. A refreshed `AuthenticatedUser` principal supplies current permissions and an `ApplicationScopeGuard` protects app-owned resources; Vue boots through `/api/auth/me`, uses one API client for CSRF and `401/403`, and filters navigation and commands from the same permission keys.

**Tech Stack:** Java 8, Spring Boot 2.7.18, Spring Security 5.7, JUnit 5, MockMvc, Vue 3 Composition API, Vite, Node test runner.

## Global Constraints

- Session timeout is exactly 8 hours; cookie is `HttpOnly` and `SameSite=Lax`.
- Do not implement remember-me, failed-login lockout, or mandatory first-login password change.
- Preserve all files under `.aitestpilot` and `backend/.aitestpilot`; migrations are additive only.
- Keep `dsl`, `assertion`, and `healing` menus hidden.
- Production security defaults to enabled; existing business controller tests explicitly disable security, while dedicated security tests enable it.
- Never expose password hashes, raw passwords, CSRF tokens, Session IDs, or the configured AI token in logs or API payloads.

---

### Task 1: Password Verification and Additive Permission Migration

**Files:**
- Modify: `backend/pom.xml`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/usermanagement/PasswordHasher.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/usermanagement/UserManagementService.java`
- Create: `backend/src/test/java/com/aitestpilot/workbench/usermanagement/PasswordHasherTest.java`
- Modify: `backend/src/test/java/com/aitestpilot/workbench/usermanagement/UserManagementStoreTest.java`

**Interfaces:**
- Produces: `PasswordHasher.matches(String rawPassword, String encodedPassword)`.
- Produces: `UserManagementService.findStoredUserByUsername(String username)`, `findStoredUserById(String id)`, `roleById(String id)`, `recordAuthenticationAudit(...)`, and `markLoginSucceeded(String id)` for the security package.
- Produces permissions `menu.settings.view` and `action.settings.manage`.

- [ ] **Step 1: Add failing hash and migration tests**

```java
@Test
void verifiesValidPbkdf2PasswordAndRejectsInvalidOrDamagedHashes() {
    String hash = PasswordHasher.hash("Admin123!");
    assertTrue(PasswordHasher.matches("Admin123!", hash));
    assertFalse(PasswordHasher.matches("wrong", hash));
    assertFalse(PasswordHasher.matches("Admin123!", "pbkdf2$bad"));
}

@Test
void reloadAddsSettingsPermissionsOnlyToSystemAdministrator() throws Exception {
    UserManagementService first = new UserManagementService(store);
    UserRole qaBefore = role(first.roles(), "role_qa_lead");
    UserManagementService reloaded = new UserManagementService(store);
    assertTrue(role(reloaded.roles(), "role_system_admin").getPermissionKeys().contains("menu.settings.view"));
    assertEquals(qaBefore.getPermissionKeys(), role(reloaded.roles(), "role_qa_lead").getPermissionKeys());
}
```

- [ ] **Step 2: Run tests and verify they fail**

Run: `mvn -Dtest=PasswordHasherTest,UserManagementStoreTest test`

Expected: compilation failure because `matches` and new permission migration do not exist.

- [ ] **Step 3: Add Spring Security dependencies and minimal implementation**

Add `spring-boot-starter-security` and test-scoped `spring-security-test`. Parse `pbkdf2$iterations$salt$key`, derive with `PBKDF2WithHmacSHA256`, and compare with `MessageDigest.isEqual`. After store load, append missing setting permissions to the system administrator role and persist only when data changed.

- [ ] **Step 4: Run focused tests**

Run: `mvn -Dtest=PasswordHasherTest,UserManagementStoreTest test`

Expected: all focused tests pass and the temporary store never contains plaintext passwords.

### Task 2: Session Authentication and JSON Security Responses

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/AuthenticatedUser.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/LoginRequest.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/CsrfResponse.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/AuthenticationService.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/AuthenticationController.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/JsonAuthenticationEntryPoint.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/JsonAccessDeniedHandler.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/SessionUserRefreshFilter.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/SecurityConfiguration.java`
- Modify: `backend/src/main/resources/application.yml`
- Modify: `backend/src/test/resources/application.yml`
- Create: `backend/src/test/java/com/aitestpilot/workbench/security/AuthenticationControllerTest.java`

**Interfaces:**
- `POST /api/auth/login` consumes `{username,password}` and returns `AuthenticatedUser`.
- `GET /api/auth/me` returns the current principal.
- `POST /api/auth/logout` invalidates the session.
- `GET /api/auth/csrf` returns `{headerName,token}`.

- [ ] **Step 1: Write failing MockMvc session tests**

```java
MvcResult login = mockMvc.perform(post("/api/auth/login").with(csrf())
        .contentType(APPLICATION_JSON)
        .content("{\"username\":\"admin\",\"password\":\"Admin123!\"}"))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.data.name").value("系统管理员"))
    .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
    .andReturn();

MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
mockMvc.perform(get("/api/auth/me").session(session))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.data.username").value("admin"));
```

Also assert wrong password `401`, disabled account `403`, anonymous `/api/auth/me` `401`, logout invalidation, and `GET /api/auth/csrf` success.

- [ ] **Step 2: Run authentication tests and verify failure**

Run: `mvn -Dtest=AuthenticationControllerTest test`

Expected: endpoints and security classes are missing.

- [ ] **Step 3: Implement authentication and session refresh**

Create authorities from exact permission keys. Use `SessionAuthenticationStrategy` to rotate the session ID on login. `SessionUserRefreshFilter` reloads user status, role, and scope by ID on each authenticated request; deleted or disabled users receive JSON `401` and the session is invalidated.

Configure:

```yaml
server:
  servlet:
    session:
      timeout: 8h
      cookie:
        http-only: true
        same-site: lax
```

Use `CookieCsrfTokenRepository` only as Spring storage while returning the token through `/api/auth/csrf`; login and logout require the header. CORS permits credentialed local origins.

- [ ] **Step 4: Run authentication tests**

Run: `mvn -Dtest=AuthenticationControllerTest test`

Expected: all authentication and session cases pass with JSON `401/403`.

### Task 3: Route RBAC and Current Operator Auditing

**Files:**
- Modify: `backend/src/main/java/com/aitestpilot/workbench/security/SecurityConfiguration.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/CurrentUserProvider.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/usermanagement/UserManagementService.java`
- Create: `backend/src/test/java/com/aitestpilot/workbench/security/SecurityAuthorizationTest.java`
- Modify: `backend/src/test/java/com/aitestpilot/workbench/usermanagement/UserManagementControllerTest.java`

**Interfaces:**
- Produces `CurrentUserProvider.current()` and `currentNameOrSystem()`.
- Route authorities use the exact `menu.*.view` and `action.*` permission keys from the design.

- [ ] **Step 1: Write failing route authorization tests**

```java
@Test
@WithMockUser(authorities = "menu.recording.view")
void recordingReaderCanListButCannotCreate() throws Exception {
    mockMvc.perform(get("/api/recordings")).andExpect(status().isOk());
    mockMvc.perform(post("/api/recordings").with(csrf())
            .contentType(APPLICATION_JSON).content(validRecordingJson))
        .andExpect(status().isForbidden());
}

@Test
@WithMockUser(authorities = "action.recording.manage")
void writeAuthorityAloneDoesNotGrantMenuRead() throws Exception {
    mockMvc.perform(get("/api/recordings")).andExpect(status().isForbidden());
}
```

Cover dashboard, recording/AI recording, scenario/run, data, execution, report/export, users, settings, DSL, assertions, healing, artifacts, and unmatched `/api/**` authentication.

- [ ] **Step 2: Run and verify route tests fail**

Run: `mvn -Dtest=SecurityAuthorizationTest test`

Expected: current broad authenticated policy does not enforce each permission.

- [ ] **Step 3: Implement ordered route authorization and operator resolution**

Match specific action endpoints and HTTP methods before broad path rules. Permit auth CSRF/login/logout, authenticate `/api/auth/me` and artifacts, and require authentication for unmatched API routes. Replace fixed audit operator `本地管理员` with `CurrentUserProvider.currentNameOrSystem()`.

- [ ] **Step 4: Run authorization and user-management tests**

Run: `mvn -Dtest=SecurityAuthorizationTest,UserManagementControllerTest test`

Expected: route matrix passes and audit records identify the logged-in operator.

### Task 4: Application Scope Enforcement

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/ApplicationAccessDeniedException.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/security/ApplicationScopeGuard.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/AiRecordingController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/execution/ExecutionController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/report/ReportController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/data/DataManagementController.java`
- Create: `backend/src/test/java/com/aitestpilot/workbench/security/ApplicationScopeGuardTest.java`
- Create: `backend/src/test/java/com/aitestpilot/workbench/security/ApplicationScopeIntegrationTest.java`

**Interfaces:**
- `canAccess(String appId)`, `requireAccess(String appId)`, `requireAllApplications()`, and `filter(List<T>, Function<T,String>)`.
- Security-disabled tests allow all; production and security-enabled tests require a real `AuthenticatedUser`.

- [ ] **Step 1: Write failing unit and integration tests**

Login as seeded `chenxi / Admin123!`, then assert:

```java
mockMvc.perform(get("/api/recordings/rec_for_app_admin").session(session))
    .andExpect(status().isForbidden())
    .andExpect(jsonPath("$.message").value("无权访问该应用数据"));

mockMvc.perform(post("/api/recordings").session(session).with(csrf())
        .contentType(APPLICATION_JSON).content(appAdminRecordingJson))
    .andExpect(status().isForbidden());
```

Also assert authorized app success, recording/scenario/execution/auth-state list filtering, application option filtering, report query rejection, and restricted users cannot create a new application.

- [ ] **Step 2: Run scope tests and verify failure**

Run: `mvn -Dtest=ApplicationScopeGuardTest,ApplicationScopeIntegrationTest test`

Expected: unauthorized resources are currently visible or mutable.

- [ ] **Step 3: Implement guards at every resource boundary**

For lists, filter before selecting the default and recompute visible counts. For ID actions, load the entity, call `requireAccess(entity.getAppId())`, then mutate. For create, validate request `appId` first. For report requests, reject explicit unauthorized IDs and interpret missing/`all` through the current authorized application set. Keep model-without-`appId` shared resources protected by data menu/action permissions only.

- [ ] **Step 4: Run scope and affected business tests**

Run: `mvn -Dtest=ApplicationScopeGuardTest,ApplicationScopeIntegrationTest,RecordingControllerTest,ScenarioControllerTest,AuthStateControllerTest,ExecutionControllerTest,ReportControllerTest,DataManagementControllerTest test`

Expected: scope tests pass and security-disabled business behavior remains unchanged.

### Task 5: Frontend API Client and Login Experience

**Files:**
- Create: `frontend/src/services/apiClient.js`
- Create: `frontend/src/services/authApi.js`
- Create: `frontend/src/components/auth/LoginPage.vue`
- Modify: `frontend/src/assets/main.css`
- Modify: `frontend/src/services/assertionApi.js`
- Modify: `frontend/src/services/dataApi.js`
- Modify: `frontend/src/services/dslApi.js`
- Modify: `frontend/src/services/executionApi.js`
- Modify: `frontend/src/services/healingApi.js`
- Modify: `frontend/src/services/recordingApi.js`
- Modify: `frontend/src/services/reportApi.js`
- Modify: `frontend/src/services/scenarioApi.js`
- Modify: `frontend/src/services/scriptVariableApi.js`
- Modify: `frontend/src/services/userManagementApi.js`
- Modify: `frontend/src/services/workbenchApi.js`
- Create: `frontend/tests/apiClient.test.js`
- Create: `frontend/tests/authApi.test.js`
- Create: `frontend/tests/loginContract.test.js`

**Interfaces:**
- `apiFetch(url, options, fetcher = globalThis.fetch)`, `setCsrfToken(token, headerName)`, `setUnauthorizedHandler(handler)`, `setForbiddenHandler(handler)`.
- `bootstrapAuthentication()`, `login(credentials)`, and `logout()`.
- `LoginPage` emits `authenticated` with the returned current user.

- [ ] **Step 1: Write failing API and component tests**

```js
test('api client adds csrf and emits one unauthorized event', async () => {
  setCsrfToken('token-1', 'X-CSRF-TOKEN');
  const response = await apiFetch('/api/example', { method: 'POST' }, fetcher);
  assert.equal(fetcher.calls[0].options.headers['X-CSRF-TOKEN'], 'token-1');
  assert.equal(response.status, 401);
  assert.equal(unauthorizedCount, 1);
});
```

Contract checks require username/password fields, Chinese labels, submit busy state, and no local/session storage usage.

- [ ] **Step 2: Run frontend focused tests and verify failure**

Run: `npm test -- --test-name-pattern="auth|api client|login"`

Expected: modules and component are missing.

- [ ] **Step 3: Implement API client, auth API, and login page**

Use in-memory CSRF and current-user state only. Migrate service defaults to `apiFetch` while preserving explicit `fetcher` arguments used by existing tests. Services that support fallback must rethrow `401/403` instead of returning demo data.

- [ ] **Step 4: Run service and login tests**

Run: `npm test`

Expected: all API endpoint contracts still pass plus the new authentication tests.

### Task 6: App Bootstrap, Menu RBAC, User Chip, and Command Permissions

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/components/users/UserManagementWorkspace.vue`
- Modify: `frontend/src/components/data/ScriptVariablesWorkspace.vue`
- Create: `frontend/tests/appAuthContract.test.js`
- Modify: `frontend/tests/userManagementContract.test.js`
- Modify: `frontend/tests/recordingListContract.test.js`
- Modify: `frontend/tests/recordingDetailContract.test.js`
- Modify: `frontend/tests/scenarioDesignerContract.test.js`
- Modify: `frontend/tests/dataManagementContract.test.js`
- Modify: `frontend/tests/executionCenterContract.test.js`
- Modify: `frontend/tests/reportCenterContract.test.js`

**Interfaces:**
- `hasPermission(key)` is the single UI authorization check.
- Child workspaces receive `canManage` booleans and hide mutation commands when false.

- [ ] **Step 1: Write failing app authorization contract tests**

Assert source contracts for `checking/anonymous/authenticated`, `<LoginPage>`, `/api/auth/me` bootstrap, real `currentUser.name/currentUser.roleName`, logout, nav permission mapping, hidden legacy menus, and action permission guards.

- [ ] **Step 2: Run app contract tests and verify failure**

Run: `node --test tests/appAuthContract.test.js tests/userManagementContract.test.js tests/recordingListContract.test.js tests/scenarioDesignerContract.test.js tests/dataManagementContract.test.js tests/executionCenterContract.test.js tests/reportCenterContract.test.js`

Expected: App still renders directly with a hard-coded `QA Lead` chip and unguarded commands.

- [ ] **Step 3: Implement authenticated app shell**

Boot CSRF and `/me` before business loading. Render `LoginPage` for anonymous state. Filter navigation with the exact menu map, retain `HIDDEN_NAV_KEYS`, switch away from unauthorized active pages, render the current name/role, and expose logout. Guard all primary create/edit/delete/run/export/settings/user-management commands with their matching action permission.

- [ ] **Step 4: Run frontend tests and build**

Run: `npm test`

Expected: all tests pass.

Run: `npm run build`

Expected: Vite production build completes without template or import errors.

### Task 7: Full Regression and Real Session Smoke Test

**Files:**
- No planned source edits. Any regression failure returns to the owning file listed in Tasks 1-6 before verification is rerun.

- [ ] **Step 1: Run complete backend suite**

Run: `mvn test`

Expected: all existing and new tests pass.

- [ ] **Step 2: Run complete frontend suite and build**

Run: `npm test`

Expected: all tests pass.

Run: `npm run build`

Expected: production build passes.

- [ ] **Step 3: Start isolated backend and frontend ports**

Start backend on `8089` with the real existing data path and frontend on an unused `518x` port pointing to it. Do not delete or replace data files.

- [ ] **Step 4: Execute browser smoke cases**

Verify login, refresh persistence, real user chip, logout, bad password, disabled user, admin full menu, test-engineer scoped app options, direct unauthorized API `403`, and that manual recording/scenario/data flows still open without frontend runtime errors.

- [ ] **Step 5: Inspect git scope**

Run: `git status --short` and `git diff --check`.

Expected: no whitespace errors and no persisted data, build output, screenshots, videos, logs, or unrelated user changes staged.
