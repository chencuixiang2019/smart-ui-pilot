# Script Variables Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement the approved script-variable prototype and resolve variables safely before recording replay.

**Architecture:** A standalone Spring service owns variable definitions, environment bindings, preflight resolution, masking, and persisted JSON storage. A dedicated Vue component consumes that API; `RecordingService` receives only an execution-time resolved draft so stored recordings stay unchanged.

**Tech Stack:** Java 8, Spring Boot, Jackson, JUnit/MockMvc, Vue 3, Vite, Vitest.

## Global Constraints

- Preserve all existing modules and API contracts.
- Variable keys use `^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$`.
- Existing recordings without variables execute unchanged.
- Sensitive values are masked outside the resolver and never logged.

---

### Task 1: Script-variable domain and API

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/scriptvariable/*.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/scriptvariable/ScriptVariableControllerTest.java`

**Interfaces:**
- Produces CRUD endpoints under `/api/script-variables` and `POST /api/script-variables/preflight`.
- Produces `ScriptVariableResolution resolve(String scriptId, String envId, Map<String,String> runtimeValues)`.

- [ ] Write MockMvc tests for list, create, update, delete, invalid keys, masked sensitive values, and preflight failures.
- [ ] Run `mvn -Dtest=ScriptVariableControllerTest test` and confirm the tests fail because the API is absent.
- [ ] Implement records/beans, request DTOs, service, controller, source resolvers, and JSON persistence.
- [ ] Re-run the focused backend tests and confirm they pass.

### Task 2: Replay integration

**Files:**
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingService.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/RecordingServiceTest.java`

**Interfaces:**
- Consumes `ScriptVariableService.resolveScript(recordingId, envId, rawDraft, runtimeValues)`.
- Preserves `RecordingSession.rawRecordingDraft` and launches a minimal detached replay session containing the resolved draft.

- [ ] Add tests proving placeholders are resolved for replay, stored source is unchanged, and scripts without variables are unchanged.
- [ ] Run the focused recording tests and confirm the new assertions fail.
- [ ] Inject the variable service and launch replay with a detached execution snapshot.
- [ ] Re-run the focused recording tests and confirm they pass.

### Task 3: Frontend API and workspace

**Files:**
- Create: `frontend/src/services/scriptVariableApi.js`
- Create: `frontend/src/components/data/ScriptVariablesWorkspace.vue`
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/assets/main.css`
- Test: `frontend/tests/scriptVariableApi.test.js`
- Test: `frontend/tests/scriptVariablesContract.test.js`

**Interfaces:**
- Consumes `/api/script-variables` CRUD and preflight endpoints.
- Emits `open-recording` with a recording ID so `App.vue` can reuse the current recording detail workflow.

- [ ] Add failing API and component-contract tests for all prototype buttons and views.
- [ ] Run `npm test -- --run scriptVariableApi.test.js scriptVariablesContract.test.js` and confirm failure.
- [ ] Implement variable management, environment matrix, preflight, drawer validation, edit/delete actions, and recording-detail navigation.
- [ ] Re-run focused frontend tests and confirm they pass.

### Task 4: Regression verification

**Files:**
- No production-file changes expected.

- [ ] Run `mvn test` in `backend`.
- [ ] Run `npm test -- --run` in `frontend`.
- [ ] Run `npm run build` in `frontend`.
- [ ] Start both services and smoke-check Data Management, variable preflight, and existing recording pages.
