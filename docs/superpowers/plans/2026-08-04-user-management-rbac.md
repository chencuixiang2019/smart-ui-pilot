# User Management RBAC Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add an independent platform user-management workspace with local credentials, standard RBAC, application-level data scope, and operation auditing.

**Architecture:** A new Spring Boot `usermanagement` package owns its models, service, controller, PBKDF2 password hashing, and atomic JSON store at `.aitestpilot/user-management.json`. A self-contained Vue workspace consumes those APIs and is mounted as a new first-level menu without enabling global authentication interception or changing existing business data.

**Tech Stack:** Java 8, Spring Boot 2.7, Jackson, PBKDF2, Vue 3, Vite, Node test runner.

## Global Constraints

- Do not enable mandatory login interception in this iteration.
- Do not alter existing recording, scenario, data, execution, report, or persisted data contracts.
- Keep user-management persistence in a separate `.aitestpilot/user-management.json` file.
- Never return password hashes through an API.
- Protect built-in roles and the final enabled system administrator from unsafe deletion.

---

### Task 1: Lock Backend Contracts

**Files:**
- Create: `backend/src/test/java/com/aitestpilot/workbench/usermanagement/UserManagementControllerTest.java`
- Create: `backend/src/test/java/com/aitestpilot/workbench/usermanagement/UserManagementStoreTest.java`

- [x] Write MockMvc tests for summary seeds, user lifecycle, duplicate usernames, scoped applications, password reset, role lifecycle, protected roles, and audit logs.
- [x] Write a store test proving PBKDF2 persistence, reload, and absence of plain-text passwords.
- [x] Run `mvn -Dtest=UserManagementControllerTest,UserManagementStoreTest test` and confirm compilation fails because the feature does not exist.

### Task 2: Implement Backend RBAC

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/usermanagement/*.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/workbench/WorkbenchService.java`

- [x] Add user, role, permission, audit, request, summary, and password-reset models.
- [x] Add PBKDF2 password hashing and an atomic JSON store configured by `aitestpilot.user-management.data.path`.
- [x] Add synchronized service validation and safe-delete rules.
- [x] Add `/api/user-management`, `/api/platform-users`, `/api/platform-roles`, permissions, and audit endpoints.
- [x] Add the `users` navigation item immediately before settings.
- [x] Run the focused backend tests and confirm they pass.

### Task 3: Lock And Implement Frontend Contracts

**Files:**
- Create: `frontend/tests/userManagementApi.test.js`
- Create: `frontend/tests/userManagementContract.test.js`
- Create: `frontend/src/services/userManagementApi.js`
- Create: `frontend/src/components/users/UserManagementWorkspace.vue`
- Modify: `frontend/src/services/workbenchApi.js`
- Modify: `frontend/src/App.vue`

- [x] Write API endpoint and component contract tests, then run them and confirm RED.
- [x] Implement API helpers and fallback data.
- [x] Implement user list, role and permission, and operation audit tabs with drawers and confirmation dialogs.
- [x] Mount the workspace at `activePage === 'users'` and add fallback navigation metadata.
- [x] Run focused frontend tests and confirm GREEN.

### Task 4: Regression Verification

**Files:**
- Verify only.

- [x] Run `mvn test` in `backend`.
- [x] Run `npm test` in `frontend`.
- [x] Run `npm run build` in `frontend`.
- [x] Inspect the final diff to ensure existing data files and unrelated modules were not modified.
