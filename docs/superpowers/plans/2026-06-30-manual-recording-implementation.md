# Manual Recording Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement the manual recording center flow from session creation through DSL draft conversion.

**Architecture:** Add an in-memory Spring Boot `recording` module for manual recording lifecycle APIs. Add a Vue recording center page backed by a frontend API service that orchestrates create/start/stop/convert.

**Tech Stack:** Vue 3, Vite 8, Node built-in test runner, Java 8, Spring Boot 2.7.18, Maven, JUnit 5, MockMvc.

## Global Constraints

- Keep all new files under `E:/AI_test`.
- Preserve the existing `frontend` and `backend` directories.
- Backend must remain Java 8 compatible.
- Implement manual recording only; AI recording stays as a visible future entry.
- Do not require a database or real Playwright Worker for this slice.
- Only save key screenshot and DOM snapshot references, not full video.

---

### Task 1: Backend Manual Recording API

**Files:**
- Create: `backend/src/test/java/com/aitestpilot/workbench/recording/RecordingServiceTest.java`
- Create: `backend/src/test/java/com/aitestpilot/workbench/recording/RecordingControllerTest.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/recording/CreateRecordingRequest.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/recording/CapturePolicy.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingSession.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingStep.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingCenterSummary.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingService.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingController.java`

**Interfaces:**
- Produces: `RecordingService#createManual(CreateRecordingRequest): RecordingSession`
- Produces: `RecordingService#start(String): RecordingSession`
- Produces: `RecordingService#stop(String): RecordingSession`
- Produces: `RecordingService#convertDsl(String): RecordingSession`
- Produces: `GET /api/recordings`
- Produces: `GET /api/recordings/{id}`
- Produces: `POST /api/recordings`
- Produces: `POST /api/recordings/{id}/start`
- Produces: `POST /api/recordings/{id}/stop`
- Produces: `POST /api/recordings/{id}/convert-dsl`

- [ ] **Step 1: Write failing backend tests**

The service test asserts `draft -> recording -> script_review -> converted`, five generated steps, screenshot references, DOM snapshot references, and a generated DSL script ID.

- [ ] **Step 2: Run backend tests and verify red**

Run: `D:/ideaIu/IntelliJ IDEA 2024.1.7/plugins/maven/lib/maven3/bin/mvn.cmd test` from `backend`.

Expected: FAIL because recording classes do not exist.

- [ ] **Step 3: Implement backend recording module**

Add the request/response POJOs, seeded list, in-memory lifecycle service, deterministic mock steps, and REST controller.

- [ ] **Step 4: Run backend tests and verify green**

Run: `D:/ideaIu/IntelliJ IDEA 2024.1.7/plugins/maven/lib/maven3/bin/mvn.cmd test` from `backend`.

Expected: PASS.

### Task 2: Frontend Recording API Service

**Files:**
- Create: `frontend/tests/recordingApi.test.js`
- Create: `frontend/src/services/recordingApi.js`

**Interfaces:**
- Produces: `fetchRecordingCenter(fetcher?): Promise<RecordingCenterSummary>`
- Produces: `createAndStartManualRecording(input, fetcher?): Promise<RecordingSession>`
- Produces: `stopRecording(id, fetcher?): Promise<RecordingSession>`
- Produces: `convertRecordingToDsl(id, fetcher?): Promise<RecordingSession>`

- [ ] **Step 1: Write failing frontend tests**

Tests assert API unwrapping, fallback data, create/start orchestration, and stop/convert orchestration.

- [ ] **Step 2: Run frontend tests and verify red**

Run: `npm test` from `frontend`.

Expected: FAIL because `src/services/recordingApi.js` does not exist.

- [ ] **Step 3: Implement frontend recording API service**

Add fallback data, response unwrapping, JSON POST helper, create/start orchestration, stop action, and convert action.

- [ ] **Step 4: Run frontend tests and verify green**

Run: `npm test` from `frontend`.

Expected: PASS.

### Task 3: Vue Recording Center UI

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/assets/main.css`
- Modify: `README.md`

**Interfaces:**
- Consumes: `recordingApi.js`
- Produces: visible recording center page and manual recording workflow.

- [ ] **Step 1: Render recording center from API data**

Replace the recording placeholder with metrics, table, playback panel, and step list.

- [ ] **Step 2: Add manual recording modal workflow**

Add modal form fields from the prototype and detailed design. Submit calls create plus start and refreshes the table.

- [ ] **Step 3: Add stop and convert row actions**

Stop transitions a running session to `script_review` and populates playback steps. Convert transitions to `converted` and exposes a DSL script ID.

- [ ] **Step 4: Verify build**

Run: `npm run build`.

Expected: PASS.

### Task 4: End-To-End Self Test

**Files:**
- Modify: `README.md`

**Interfaces:**
- Produces: verified localhost flow.

- [ ] **Step 1: Restart backend and frontend servers**

Restart the existing processes on ports 8080 and 5173.

- [ ] **Step 2: Probe API flow**

Call create, start, stop, and convert with `Invoke-RestMethod`.

- [ ] **Step 3: Probe frontend**

Call `http://127.0.0.1:5173/` and confirm the app shell loads.
