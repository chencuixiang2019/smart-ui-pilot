# Scenario Vue Flow Designer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the current hand-built scenario canvas with a Vue Flow designer that composes approved, validated recording tasks and supports complete scene CRUD, validation, run feedback, and node logs.

**Architecture:** A focused Vue component owns the designer state and converts backend graph DTOs into Vue Flow nodes and edges through a pure adapter module. Spring Boot extends the existing in-memory scenario service with recording references, graph metadata, CRUD operations, structural validation, and truthful queued execution logs.

**Tech Stack:** Vue 3.5, Vite 8, `@vue-flow/core`, `@vue-flow/controls`, `@vue-flow/minimap`, `lucide-vue-next`, Java 8, Spring Boot 2.7, JUnit 5, Node test runner.

## Global Constraints

- A recording node references one complete recording task.
- Only recordings with `scriptConfirmed=true` and `validationStatus=passed` are selectable.
- The draggable library contains recording, condition, wait, loop, script, and end nodes.
- Start is system-owned, unique, and not draggable.
- Tokens and secrets are referenced by ID or variable and never copied into graph data or logs.
- Existing uncommitted workspace changes must not be reverted.
- First-version run results remain queued execution-center work; the UI must not claim real browser replay happened.

---

### Task 1: Backend recording references and scenario contracts

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioRecordingRef.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioRunLog.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioDesignerSummary.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioDefinition.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioNode.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioEdge.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioRequest.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/scenario/ScenarioControllerTest.java`

**Interfaces:**
- Produces `ScenarioDesignerSummary.availableRecordings`.
- Produces scene configuration fields, edge handle fields, and `ScenarioDefinition.runLogs`.

- [ ] Add failing MockMvc assertions for `availableRecordings`, scene policy fields, edge handles, and run logs.
- [ ] Run `mvn -Dtest=ScenarioControllerTest test` and confirm contract failures.
- [ ] Add DTO fields with JavaBean getters and setters, preserving existing JSON fields for compatibility.
- [ ] Run `mvn -Dtest=ScenarioControllerTest test` and confirm DTO serialization passes.

### Task 2: Backend CRUD, validation, and queued run logs

**Files:**
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioService.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/scenario/ScenarioController.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingService.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/scenario/ScenarioControllerTest.java`

**Interfaces:**
- Consumes `RecordingService.getCenterSummary()` and recording session status.
- Produces `DELETE /api/scenarios/{id}`, `POST /api/scenarios/{id}/copy`, and `GET /api/scenarios/{id}/run-logs`.

- [ ] Add failing tests that only approved and validated recordings are returned.
- [ ] Add failing tests for copy, delete, recording-reference validation, and queued node logs.
- [ ] Inject `RecordingService`, map eligible recordings, and seed one eligible recording for the designer demo.
- [ ] Implement copy/delete/log endpoints and graph validation for start/end, invalid endpoints, self-links, isolated nodes, branch handles, and recording references.
- [ ] Build truthful run logs: start passes locally, executable nodes are queued, and no log says a browser replay passed.
- [ ] Run `mvn -Dtest=ScenarioControllerTest test` and confirm all scenario backend tests pass.

### Task 3: Frontend graph adapter and API

**Files:**
- Create: `frontend/src/services/scenarioGraph.js`
- Modify: `frontend/src/services/scenarioApi.js`
- Test: `frontend/tests/scenarioGraph.test.js`
- Test: `frontend/tests/scenarioApi.test.js`

**Interfaces:**
- Produces `toFlowNodes`, `toFlowEdges`, `toScenarioNodes`, `toScenarioEdges`, and `createNodeDraft`.
- Produces `copyScenario`, `deleteScenario`, and `fetchScenarioRunLogs` API functions.

- [ ] Write failing pure-function tests for coordinate, handle, data, and config round trips.
- [ ] Write failing API tests for copy, delete, and run-log endpoints.
- [ ] Implement graph conversion without mutating backend objects.
- [ ] Extend API normalization with `availableRecordings` and the new actions.
- [ ] Run `npm test -- --test-name-pattern=scenario` and confirm graph and API tests pass.

### Task 4: Vue Flow designer UI

**Files:**
- Create: `frontend/src/components/scenario/ScenarioDesigner.vue`
- Create: `frontend/src/components/scenario/ScenarioFlowNode.vue`
- Create: `frontend/src/components/scenario/ScenarioNodeLibrary.vue`
- Create: `frontend/src/components/scenario/ScenarioPropertyPanel.vue`
- Create: `frontend/src/components/scenario/ScenarioRunLog.vue`
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/assets/main.css`
- Modify: `frontend/package.json`
- Modify: `frontend/package-lock.json`
- Test: `frontend/tests/scenarioDesignerContract.test.js`

**Interfaces:**
- Consumes scenario APIs and graph adapter from Task 3.
- Emits `open-recording` to let `App.vue` navigate to recording center.

- [ ] Add dependencies for Vue Flow and Lucide icons.
- [ ] Update the contract test to require the modular designer, six palette items, recording selector, toolbar actions, run logs, and Vue Flow imports.
- [ ] Implement the node library with HTML5 drag payloads.
- [ ] Implement custom Vue Flow nodes with stable handles and status styling.
- [ ] Implement the property panel for all six node types and recording search/selection.
- [ ] Implement designer loading, tab header, toolbar, drop, connect, selection, save, validation, copy, delete, run, logs, zoom, minimap, and path-mode behavior.
- [ ] Replace the old scenario page markup in `App.vue` with the new component while retaining unrelated pages and existing user changes.
- [ ] Add responsive CSS for 1366x768 and mobile widths, with no nested page cards or overflow.
- [ ] Run `npm test -- --test-name-pattern=scenario` and `npm run build`.

### Task 5: Integrated verification

**Files:**
- Modify only files required by failures found during verification.

**Interfaces:**
- Verifies frontend `/api` proxy against Spring Boot on port 8080.

- [ ] Run the complete backend suite with `mvn test`.
- [ ] Run the complete frontend suite with `npm test`.
- [ ] Run `npm run build`.
- [ ] Start backend and frontend services.
- [ ] Open `http://127.0.0.1:5173`, enter 场景编排, and verify drag, connect, recording selection, save, validation, copy, delete, run logs, zoom, and responsive layout.
- [ ] Capture desktop and mobile screenshots and inspect for blank canvas, clipped controls, text overflow, or overlapping panels.
