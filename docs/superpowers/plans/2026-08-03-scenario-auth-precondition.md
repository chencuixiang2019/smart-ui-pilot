# Scenario Authentication Precondition Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Bind one reusable authentication state to a whole scenario and validate it before queueing scenario execution.

**Architecture:** Keep `authProfileId` as the scenario source of truth. `ScenarioService` performs structural validation during scenario validation and target-page validation during run, stores a non-sensitive snapshot, and prepends an authentication precondition run log. The Vue settings modal loads matching valid profiles and preserves existing behavior when no profile is selected.

**Tech Stack:** Java 8, Spring Boot 2.7, JUnit 5, Vue 3, Vite, Node test runner.

## Global Constraints

- One optional login state applies to the entire scenario.
- Empty `authProfileId` must preserve all existing scenario behavior.
- Cookie values, tokens, storage-state content, and filesystem paths must never be exposed by scenario APIs.
- Scenario execution is queued only after real target-page authentication validation succeeds.
- All browser nodes consume one future shared BrowserContext contract; node-level login-state overrides are out of scope.

---

### Task 1: Backend Scenario Authentication Contract

**Files:**
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioDefinition.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioService.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioController.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/scenario/ScenarioControllerTest.java`

**Interfaces:**
- Consumes: `AuthStateService.requireAvailableArtifact(id, appId, envId)` and `requireUsableForTarget(id, appId, envId, targetUrl)`.
- Produces: `authProfileName`, `authProfileVersion`, `authPreconditionStatus`, and `authPreconditionMessage` on `ScenarioDefinition`.

- [ ] Add failing controller tests for matching profile persistence, target validation, precondition log ordering, and failed precondition response.
- [ ] Run `mvn -Dtest=ScenarioControllerTest test` and confirm the new assertions fail.
- [ ] Inject `AuthStateService`, resolve the first recording URL, validate profiles, update snapshot fields, and prepend the synthetic `auth_precondition` run log.
- [ ] Return readable `400/409` API responses for scenario business errors.
- [ ] Run `mvn -Dtest=ScenarioControllerTest test` and confirm all scenario tests pass.

### Task 2: Vue Scenario Settings Integration

**Files:**
- Modify: `frontend/src/components/scenario/ScenarioDesigner.vue`
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/services/scenarioApi.js`
- Test: `frontend/tests/scenarioDesignerContract.test.js`
- Test: `frontend/tests/scenarioApi.test.js`

**Interfaces:**
- Consumes: `fetchAuthStates`, `validateAuthState`, and `filterUsableAuthProfiles` from `dataApi.js`.
- Produces: scenario settings payload field `authProfileId` and `open-data-management` navigation event.

- [ ] Add failing tests for the settings selector, status details, validation action, environment mismatch clearing, payload persistence, and readable API errors.
- [ ] Run the two frontend test files and confirm the new assertions fail.
- [ ] Load authentication profiles with environments, add computed matching options, and implement validation plus environment synchronization.
- [ ] Render the settings control and toolbar status without adding a draggable graph node.
- [ ] Wire “前往数据管理” to the login-state tab in `App.vue`.
- [ ] Run the two frontend test files and confirm they pass.

### Task 3: Regression And Real Preflight Verification

**Files:**
- Verify only; no additional production files.

**Interfaces:**
- Consumes: running frontend at port 5173 and backend at port 8080.
- Produces: test evidence for the full feature contract.

- [ ] Run full backend tests with `mvn test` and require zero failures.
- [ ] Run full frontend tests with `npm test` and require zero failures.
- [ ] Run `npm run build` and require a successful production bundle.
- [ ] Restart the backend and create a scenario bound to `auth_1002` through the API.
- [ ] Validate and run it; assert authentication status is `passed`, the first run log is `auth_precondition`, and an execution task is queued.
- [ ] Delete the temporary scenario and run `git diff --check` on touched files.
