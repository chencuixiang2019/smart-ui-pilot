# smart-ui-pilot

AI TestPilot Workbench prototype for generating and managing UI test assets.

This workspace contains the first workbench slice split into a Vue frontend and a Spring Boot backend.

## Structure

- `frontend`: Vue 3 + Vite workbench page.
- `backend`: Java 8 compatible Spring Boot 2.7 backend API.
- `docs/superpowers`: design and implementation notes.

## Backend

Run tests with IDEA's bundled Maven:

```powershell
& 'D:\ideaIu\IntelliJ IDEA 2024.1.7\plugins\maven\lib\maven3\bin\mvn.cmd' test
```

Start the API:

```powershell
& 'D:\ideaIu\IntelliJ IDEA 2024.1.7\plugins\maven\lib\maven3\bin\mvn.cmd' spring-boot:run
```

The workbench endpoint is `http://127.0.0.1:8080/api/workbench/summary`.

Manual recording endpoints:

- `GET /api/recordings`: recording center summary.
- `GET /api/recordings/{id}`: recording detail.
- `POST /api/recordings`: create a manual recording session.
- `POST /api/recordings/{id}/start`: start manual recording.
- `POST /api/recordings/{id}/stop`: stop recording and generate captured steps.
- `POST /api/recordings/{id}/convert-dsl`: convert captured steps into a DSL draft.

The current MVP implementation keeps recordings in memory and mocks the browser worker output. Stopping a session produces deterministic steps, key screenshot references, and DOM snapshot references.

Starting a manual recording launches `playwright codegen` from the backend. The launcher looks for Playwright in this order: `frontend/node_modules/.bin`, `PLAYWRIGHT_CLI_PATH` / `-Daitestpilot.playwright.cli`, `PATH`, then the bundled Codex runtime. For a standalone IDE run, install it with `npm install -D playwright` under `frontend` if it is not already on `PATH`.

## Frontend

Install dependencies:

```powershell
npm install
```

Run tests:

```powershell
npm test
```

Start the Vue dev server:

```powershell
npm run dev
```

Open `http://127.0.0.1:5173/`.

The recording center supports this manual flow:

1. Open `录制中心`.
2. Click `手动操作录制`.
3. Fill application, environment, recording name, start URL, browser, and capture policy.
4. Submit to create and start the recording session.
5. Click `停止` on a running row to generate steps and snapshots.
6. Click `转 DSL` to create a DSL draft ID.

## IDEA

Open `E:\AI_test` as the project root. IDEA should detect `backend/pom.xml` and `frontend/package.json`.
