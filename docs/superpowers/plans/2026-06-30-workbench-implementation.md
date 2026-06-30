# Workbench Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a Vue workbench page backed by a Spring Boot workbench summary API.

**Architecture:** The frontend renders a dashboard shell and consumes a small summary contract. The backend returns seeded in-memory workbench data through a stable REST endpoint.

**Tech Stack:** Vue 3, Vite, Node built-in test runner, Java 8, Spring Boot 2.7.18, Maven, JUnit 5, MockMvc.

## Global Constraints

- Keep all new files under `E:/AI_test`.
- Use `frontend` and `backend` as top-level directories.
- Backend must be Java 8 compatible.
- Implement the workbench page only; other modules are navigation placeholders.
- Do not require a database for this first slice.

---

### Task 1: Backend Workbench API

**Files:**
- Create: `backend/pom.xml`
- Create: `backend/src/test/java/com/aitestpilot/workbench/workbench/WorkbenchServiceTest.java`
- Create: `backend/src/test/java/com/aitestpilot/workbench/workbench/WorkbenchControllerTest.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/AiTestPilotWorkbenchApplication.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/common/ApiResponse.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/workbench/WorkbenchSummary.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/workbench/WorkbenchService.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/workbench/WorkbenchController.java`
- Create: `backend/src/main/resources/application.yml`

**Interfaces:**
- Produces: `WorkbenchService#getSummary(): WorkbenchSummary`
- Produces: `GET /api/workbench/summary` returning `ApiResponse<WorkbenchSummary>`

- [ ] **Step 1: Write failing backend tests**

Create tests asserting that the service returns five metrics, seven process steps, and four execution tasks, and that the controller wraps the response with `success=true`.

- [ ] **Step 2: Run backend tests and verify red**

Run: `D:/ideaIu/IntelliJ IDEA 2024.1.7/plugins/maven/lib/maven3/bin/mvn.cmd test` from `backend`.

Expected: FAIL because `WorkbenchService`, `WorkbenchSummary`, and the controller do not exist yet.

- [ ] **Step 3: Implement backend**

Add the Spring Boot application class, response wrapper, summary DTOs, service seed data, controller, and port configuration.

- [ ] **Step 4: Run backend tests and verify green**

Run: `D:/ideaIu/IntelliJ IDEA 2024.1.7/plugins/maven/lib/maven3/bin/mvn.cmd test` from `backend`.

Expected: PASS.

### Task 2: Frontend Workbench App

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/index.html`
- Create: `frontend/tests/workbenchApi.test.js`
- Create: `frontend/src/services/workbenchApi.js`
- Create: `frontend/src/main.js`
- Create: `frontend/src/App.vue`
- Create: `frontend/src/assets/main.css`
- Create: `frontend/vite.config.js`

**Interfaces:**
- Consumes: `GET /api/workbench/summary`
- Produces: `fetchWorkbenchSummary(fetcher?)` returning normalized workbench data.

- [ ] **Step 1: Write failing frontend tests**

Create tests for successful API unwrapping and local fallback when the API request fails.

- [ ] **Step 2: Run frontend tests and verify red**

Run: `npm test` from `frontend`.

Expected: FAIL because `src/services/workbenchApi.js` does not exist yet.

- [ ] **Step 3: Implement frontend data service and Vue app**

Add the API service, Vue entrypoint, dashboard component, Vite config, and CSS based on the prototype.

- [ ] **Step 4: Run frontend tests and verify green**

Run: `npm test` from `frontend`.

Expected: PASS.

- [ ] **Step 5: Install dependencies and build**

Run: `npm install` from `frontend`, then `npm run build`.

Expected: PASS if network/dependency installation is available.

### Task 3: IDE Import And Verification

**Files:**
- Create: `README.md`

**Interfaces:**
- Produces: IDEA-openable `E:/AI_test` workspace.

- [ ] **Step 1: Add README run instructions**

Document frontend and backend commands, including IDEA bundled Maven.

- [ ] **Step 2: Open workspace in IDEA**

Run: `D:/ideaIu/IntelliJ IDEA 2024.1.7/bin/idea64.exe E:/AI_test`.

Expected: IDEA opens the root workspace and detects `backend/pom.xml` plus `frontend/package.json`.

- [ ] **Step 3: Final verification**

Run the available backend/frontend tests and report any environment-limited checks.
