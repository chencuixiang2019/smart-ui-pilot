# Manual Recording Design

## Goal

Implement the "录制中心 - 手动操作录制" flow from `E:/AI_test_poilet/AI_TestPilot_Product_Prototype.html`, aligned with section 3.1 of `E:/AI_test_poilet/AI_TestPilot_Detailed_Design.md`.

## Scope

This slice covers the manual recording path in the MVP loop: enter recording center, create a manual recording session, start recording, capture representative steps with key screenshot and DOM snapshot references, stop recording, and convert the recording into a DSL draft. AI recording remains visible as a future module but is not expanded in this slice.

## Source Requirements

The prototype requires a recording center with metric cards, a recording table, a manual recording modal, a recent playback panel, and a step list. The detailed design requires these manual endpoints: `POST /api/recordings`, `POST /api/recordings/{id}/start`, `POST /api/recordings/{id}/stop`, and `POST /api/recordings/{id}/convert-dsl`.

The MVP main loop requires manual recording to feed DSL generation: `用户真实操作页面 -> 采集步骤、关键截图、DOM 快照 -> 生成 DSL 草稿 -> DSL 设计器校验与维护`.

## Architecture

The backend adds a `recording` package with an in-memory `RecordingService`, request/response objects, and a `RecordingController`. It models `RecordingSession` and `RecordingStep` in Java 8 compatible POJOs. A mock worker path generates deterministic steps at stop time so the UI can show realistic playback without requiring a real browser automation worker.

The frontend adds `recordingApi.js` for request orchestration and fallback seed data. `App.vue` renders the recording center when `activePage === "recording"` and supports a modal-driven manual recording workflow. The modal performs create plus start; row actions perform stop and convert-to-DSL.

## State Flow

`draft -> recording -> script_review -> converted`.

Invalid transitions are rejected by the backend. The first implementation keeps sessions in memory and resets on backend restart.

## Data Contract

`GET /api/recordings` returns a recording center summary with:

- `metrics`: total, manual count, AI count, converted count, failed count.
- `recordings`: recording rows for the table.
- `selectedRecording`: recent playback target.

`POST /api/recordings` accepts:

- `recordingMode`
- `appId`
- `envId`
- `recordingName`
- `startUrl`
- `browserType`
- `capturePolicy`

`POST /api/recordings/{id}/stop` returns the same session with captured steps. Each step includes action type, target, value, status, screenshot reference, and DOM snapshot reference.

`POST /api/recordings/{id}/convert-dsl` returns a converted session with `dslScriptId` and `dslDraft`.

## Testing

Backend tests cover create, start, stop, convert, list, and invalid transitions. Frontend tests cover API unwrapping, create-and-start orchestration, stop-and-convert orchestration, and fallback center data.
