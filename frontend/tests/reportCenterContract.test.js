import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');

test('report center page exposes overview trend quality export and failure drilldown workflows', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /activePage === 'report'/);
  assert.match(source, /const reportCenter = ref/);
  assert.match(source, /const activeReportTab = ref/);
  assert.match(source, /const reportBusy = ref/);
  assert.match(source, /const reportError = ref/);
  assert.match(source, /const reportMessage = ref/);
  assert.match(source, /const reportFilters = ref/);
  assert.match(source, /const reportTrends = ref/);
  assert.match(source, /const reportFailures = ref/);
  assert.match(source, /const reportExportResult = ref/);
  assert.match(source, /async function loadReportCenter/);
  assert.match(source, /function switchReportTab/);
  assert.match(source, /async function refreshReportCenter/);
  assert.match(source, /async function exportSelectedReport/);
  assert.match(source, /async function openFailureExecutionTask/);
  assert.match(source, /fetchReportOverview/);
  assert.match(source, /fetchReportTrends/);
  assert.match(source, /fetchReportFailures/);
  assert.match(source, /exportReport/);
  assert.match(source, /class="report-center-page"/);
  assert.match(source, /class="report-tabs"/);
  assert.match(source, /class="report-filter-bar"/);
  assert.match(source, /class="report-kpi-grid"/);
  assert.match(source, /class="report-result-distribution"/);
  assert.match(source, /class="report-trend-chart"/);
  assert.match(source, /class="report-failure-top5"/);
  assert.match(source, /class="report-environment-distribution"/);
  assert.match(source, /class="report-quality-board"/);
  assert.match(source, /class="report-export-actions"/);
  assert.match(source, /@click="refreshReportCenter"/);
  assert.match(source, /@click="exportSelectedReport\('daily'\)"/);
  assert.match(source, /@click="exportSelectedReport\('pdf'\)"/);
  assert.match(source, /@click="exportSelectedReport\('excel'\)"/);
  assert.match(source, /@click="openFailureExecutionTask/);
});

test('report center guards every export command', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const canExportReport = computed\(\(\) => hasPermission\('action\.report\.export'\)\)/);
  assert.match(source, /if \(!canExportReport\.value\) return denyUnauthorizedAction\(\);/);
  assert.match(source, /reportBusy \|\| !canExportReport/);
});
