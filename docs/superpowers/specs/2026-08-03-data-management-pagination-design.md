# Data Management Pagination Design

## Goal

Simplify the Data Management page by removing the summary metric cards and adding consistent client-side pagination to every tab that renders collection data.

## Scope

- Remove the `dataCenter.metrics` card grid from the Data Management page.
- Add pagination to these list tabs:
  - Test applications
  - Execution environments
  - Authentication states
  - Test accounts
  - Environment variables
  - Script variables
  - Datasets
  - Mock data
- Keep AI data generation as a form workflow without pagination.
- Do not change backend endpoints or response contracts.

## Pagination Behavior

- Default page size: 10 rows.
- Page-size options: 10, 20, and 50 rows.
- Show the current visible range and total filtered count.
- Provide previous, numbered-page, and next controls using the existing recording-list pagination style.
- Reset to page 1 when:
  - The active data tab changes.
  - Search text changes.
  - Status filtering changes.
  - Page size changes.
- Clamp the current page after create, update, delete, or refresh reduces the available page count.
- Empty filtered results continue to use each tab's existing empty state.

## Architecture

- Add a small reusable pagination helper in the frontend service layer for deterministic slicing and page metadata.
- `App.vue` owns shared pagination state for the standard Data Management tabs and renders one pagination footer below each tab's existing content.
- `ScriptVariablesWorkspace.vue` owns its local page state because its filters and API loading are encapsulated in that component.
- Existing search, status filtering, CRUD actions, sensitive-value handling, and tab content remain unchanged.

## Responsive Design

- Reuse the existing `.pagination-bar`, `.pagination-meta`, and `.pagination-controls` styles.
- Allow controls to wrap on narrow screens without overlapping table content.
- Keep page-size selection alongside range metadata instead of adding another toolbar row.

## Testing

- Unit-test page slicing, page clamping, and page-size behavior.
- Contract-test removal of the metric grid and pagination wiring across all list tabs.
- Contract-test script-variable pagination independently.
- Run the full frontend test suite and Vite production build.
- Browser-smoke-test the Data Management page, multiple tabs, filters, and console output.

## Non-Goals

- Server-side pagination.
- Pagination for AI data generation.
- Backend API changes.
- Redesigning existing tables, cards, drawers, or CRUD workflows.
