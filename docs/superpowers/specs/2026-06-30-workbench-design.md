# AI TestPilot Workbench Design

## Goal

Build the AI TestPilot workbench page from `E:/AI_test_poilet/AI_TestPilot_Product_Prototype.html` as a first usable slice in `E:/AI_test`, split into a Vue frontend and a Java Spring Boot backend.

## Scope

The first slice implements the workbench dashboard only. It includes the sidebar shell, top bar, process flow, metric cards, today's execution queue, and quality risk charts. Other product modules are visible as navigation items but render a focused placeholder until they are implemented.

## Architecture

The frontend is a Vue 3 + Vite single page app under `frontend`. It fetches workbench summary data from `/api/workbench/summary`, renders the dashboard, and falls back to seeded local data when the backend is not running so the UI remains inspectable.

The backend is a Java 8 compatible Spring Boot 2.7 Maven project under `backend`. It exposes a JSON API with seeded in-memory data for the workbench. The API shape is intentionally small and stable so later database or service-backed implementations can replace the in-memory service without changing the frontend.

## Data Contract

`GET /api/workbench/summary` returns:

- `navItems`: sidebar entries with key, label, count, icon, and availability.
- `processFlow`: seven workbench process steps from recording to report.
- `metrics`: the five top-level workbench metrics.
- `executionQueue`: today's task rows with status, environment, start time, and target action.
- `qualityRisk`: result distribution and failure top five data for the donut and bars.

Responses are wrapped as `{ success, message, data }`.

## Error Handling

The frontend treats API failure as a recoverable state and shows seeded data with a lightweight notice. Backend errors use the same response wrapper and HTTP status defaults from Spring MVC.

## Testing

Backend tests cover the service seed data and controller response contract. Frontend tests cover API normalization and fallback behavior using Node's built-in test runner so the core data logic can be verified even before installing Vue/Vite dependencies.

## Environment Notes

The local machine has Java 8 and IDEA's bundled Maven at `D:/ideaIu/IntelliJ IDEA 2024.1.7/plugins/maven/lib/maven3/bin/mvn.cmd`. System `mvn` and `gradle` are not on PATH. The backend therefore targets Spring Boot 2.7.x rather than Spring Boot 3.x.
