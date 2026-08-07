# Login State Script Import And Real Validation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make login-state reuse work for Cookie, LocalStorage, and SessionStorage based applications, add trusted Playwright Python login-script import, and replace structural validation with real browser validation.

**Architecture:** Keep the existing optional `authProfileId` contract. Extend each profile with a capture mode and a companion SessionStorage artifact; use small Node/Python runner resources for headed capture, authenticated codegen, script execution, and headless validation. Candidate artifacts are published atomically only after real validation.

**Tech Stack:** Java 8, Spring Boot 2.7, Jackson, Playwright Node/Python runtimes already installed on the workstation, Vue 3, Vite, Node test runner, JUnit 5, Mockito.

## Global Constraints

- Imported scripts support Playwright Python `.py` only.
- Script credentials remain inside the trusted uploaded script and must never be returned by APIs or written to logs.
- Real validation checks main-document HTTP status, login-page redirect, and an optional success selector.
- Failed capture, execution, or validation preserves the previous valid artifact version.
- `authProfileId` remains optional; empty values preserve every existing recording and replay command.
- Existing browser capture remains available.

---

### Task 1: Artifact And Validation Contracts

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateArtifacts.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateValidation.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateValidator.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateProfile.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateProfileRequest.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/authstate/AuthStateServiceTest.java`

**Interfaces:**
- Produces: `AuthStateArtifacts(File storageState, File sessionState)` and `AuthStateValidation(boolean valid, String stage, String message, String finalUrl)`.
- Consumes: existing profile metadata and state directory.

- [ ] Write tests proving an empty structural Storage State is not promoted without a successful `AuthStateValidator` result, and that failed recapture preserves the previous version.
- [ ] Run `mvn -Dtest=AuthStateServiceTest test` and confirm the new tests fail because the validator contract is absent.
- [ ] Add the contracts and inject `AuthStateValidator` into `AuthStateService`; add `captureMode`, `scriptFileName`, `successSelector`, and `timeoutSeconds` with backward-compatible defaults.
- [ ] Run `mvn -Dtest=AuthStateServiceTest test` and confirm all service tests pass.

### Task 2: Browser Capture And SessionStorage Snapshot

**Files:**
- Create: `backend/src/main/resources/playwright/auth-state-capture.cjs`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/ProcessAuthStateCaptureLauncher.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateCaptureLauncher.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/authstate/ProcessAuthStateCaptureLauncherTest.java`

**Interfaces:**
- Consumes: profile login URL and candidate artifact paths.
- Produces: candidate Playwright Storage State plus `{origins:[{origin,sessionStorage:[{name,value}]}]}`.

- [ ] Write a command-contract test requiring the custom capture runner, storage path, session path, login URL, browser channel, and no `.cmd` wrapper.
- [ ] Run the focused test and confirm it fails against the current `codegen --save-storage` command.
- [ ] Implement the runner: launch headed Chromium, snapshot Storage State and SessionStorage every 500 ms and after navigation, redact paths from printable commands, and retain the last complete snapshot when the user closes the window.
- [ ] Run the focused test and a runner smoke test with a local page that writes SessionStorage.

### Task 3: Real Browser Validator

**Files:**
- Create: `backend/src/main/resources/playwright/auth-state-validate.cjs`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/ProcessAuthStateValidator.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/authstate/ProcessAuthStateValidatorTest.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateService.java`

**Interfaces:**
- Consumes: candidate artifacts, login URL, validation URL, optional selector, timeout.
- Produces: `AuthStateValidation` parsed from a result JSON file, never from untrusted console text.

- [ ] Write tests for success, HTTP failure, login redirect, missing selector, timeout, and SessionStorage restoration arguments.
- [ ] Run focused tests and confirm failure because the process validator does not exist.
- [ ] Materialize the runner resource, execute Node in an isolated process, restore SessionStorage with `context.addInitScript`, navigate, evaluate all three checks, and parse the result file.
- [ ] Integrate candidate publication in `AuthStateService`, including rollback-safe replacement and explicit failure messages.
- [ ] Run all auth-state backend tests.

### Task 4: Python Login Script Upload And Execution

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateScriptService.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/ProcessAuthStateScriptRunner.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateService.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/authstate/AuthStateScriptServiceTest.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/authstate/AuthStateControllerTest.java`

**Interfaces:**
- Adds: multipart `POST /api/auth-states/{id}/script` and existing capture endpoint dispatch by `captureMode`.
- Produces: stored trusted `.py` source outside static directories and candidate artifacts through `AITP_STORAGE_STATE_PATH` and `AITP_SESSION_STATE_PATH`.

- [ ] Write failing tests for extension, size, required environment-variable contract, source redaction, successful upload, timeout, and non-zero exit.
- [ ] Implement upload validation and atomic script storage without returning source or absolute paths.
- [ ] Implement isolated Python execution with clean environment, bounded logs, timeout, and process-tree termination.
- [ ] Route script-mode capture through the runner and then the same real validator used by browser capture.
- [ ] Run all auth-state controller and service tests.

### Task 5: Authenticated Codegen And Replay

**Files:**
- Create: `backend/src/main/resources/playwright/authenticated-codegen.cjs`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingSession.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/ProcessPlaywrightCodegenLauncher.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/ProcessPlaywrightReplayLauncher.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/ProcessPlaywrightCodegenLauncherTest.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/ProcessPlaywrightReplayLauncherTest.java`

**Interfaces:**
- Consumes: bound profile Storage State and optional SessionStorage companion path.
- Produces: the same Python pytest output file and visible Recorder UI as current codegen.

- [ ] Write a failing launcher test requiring the custom recorder only when a SessionStorage artifact exists; no-auth and Storage-State-only commands must remain byte-for-byte compatible.
- [ ] Implement a version-pinned `_enableRecorder` runner that restores SessionStorage before navigation and writes the normal Python pytest output.
- [ ] Add SessionStorage restoration to generated replay specs before the first page navigation.
- [ ] Run focused launcher tests and existing recording service/controller tests.

### Task 6: Vue Management UI

**Files:**
- Modify: `frontend/src/services/dataApi.js`
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/assets/main.css`
- Test: `frontend/tests/dataApi.test.js`
- Test: `frontend/tests/dataManagementContract.test.js`

**Interfaces:**
- Consumes: optional profile fields and multipart script upload API.
- Produces: capture-mode selector, `.py` file input, timeout, success selector, and one-click save/execute feedback.

- [ ] Write failing API and contract tests for multipart upload, capture mode fields, `.py` acceptance, and status labels.
- [ ] Implement the segmented capture-mode control and conditional fields without changing other data-management tabs.
- [ ] Add “仅保存” and “保存并执行验证”; preserve existing create behavior for browser mode.
- [ ] Run `npm test` and `npm run build` in `frontend`.

### Task 7: Regression And Live Verification

**Files:**
- Modify only files required by failures discovered in this task.

**Interfaces:**
- Verifies all preceding interfaces together.

- [ ] Run `mvn test` in `backend` and require zero failures.
- [ ] Run `npm test` and `npm run build` in `frontend` and require zero failures.
- [ ] Start the rebuilt backend and frontend, create a local fixture site that stores its user marker in SessionStorage, capture and validate it, then launch recording and assert the first URL is not the login route.
- [ ] Verify the real target's existing `auth_1001` is rejected as stale instead of reported as valid; recapture it through the new flow before using it.
- [ ] Confirm APIs and logs contain no uploaded script source, credentials, Cookie values, Token values, or absolute state paths.
