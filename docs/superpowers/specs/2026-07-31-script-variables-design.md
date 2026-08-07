# Script Variables Design

## Goal

Add a script-variable workspace under Data Management so test engineers can keep environment-specific input outside recorded Playwright source while preserving all existing recording, DSL, scenario, and execution behavior.

## Approved Experience

- Add the `脚本变量` tab to Data Management.
- Provide `变量管理`, `环境绑定`, and `执行预检` views.
- Filter by recording script, environment, status, and keyword.
- Add, edit, and delete variables through a right-side drawer.
- Associate each variable with a recording ID and script version.
- Support string, number, boolean, and secret types.
- Support fixed value, environment variable, account pool, dataset, and runtime-input sources.
- Mask sensitive values in all API responses and UI views.
- Open the associated recording detail from the variable context banner.

## Variable Contract

- Variable keys match `^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$` and are unique per recording.
- Recorded scripts reference values as `${login.username}`.
- The original recording draft is never rewritten when variables are resolved.
- Resolution creates an execution-only script snapshot immediately before Playwright replay.
- Existing recordings without variables execute exactly as before.

## Resolution Order

For the selected recording and environment, resolve each binding from its configured source. Runtime values supplied by the execution request are used only for `runtime` bindings. Required unresolved values block execution; optional unresolved values remain empty. Sensitive values are masked in preflight output and are never written to application logs.

## Isolation

The backend implementation lives in `scriptvariable`. `RecordingService` only consumes a resolved script snapshot for replay. Data Management and recording APIs retain their existing contracts, and the frontend uses a dedicated API client and component.

## Verification

- Backend tests cover key validation, CRUD, source resolution, masking, required-value preflight, and script substitution.
- Frontend tests cover API contracts and component controls.
- Existing backend and frontend test suites run after the focused tests.
