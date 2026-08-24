import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');

test('report center page exposes execution report list and detail workflows', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /activePage === 'report'/);
  assert.match(source, /const reportCenter = ref/);
  assert.match(source, /const reportBusy = ref/);
  assert.match(source, /const reportError = ref/);
  assert.match(source, /const reportMessage = ref/);
  assert.match(source, /const reportFilters = ref/);
  assert.match(source, /const reportList = ref/);
  assert.match(source, /const selectedReportDetail = ref/);
  assert.match(source, /const reportViewMode = ref\('list'\)/);
  assert.match(source, /const reportExportResult = ref/);
  assert.match(source, /async function loadReportCenter/);
  assert.match(source, /async function openReportDetail/);
  assert.match(source, /function backToReportList/);
  assert.match(source, /async function refreshReportCenter/);
  assert.match(source, /async function exportSelectedReport/);
  assert.match(source, /fetchReportList/);
  assert.match(source, /fetchReportDetail/);
  assert.match(source, /fetchReportOverview/);
  assert.match(source, /fetchReportTrends/);
  assert.match(source, /fetchReportFailures/);
  assert.match(source, /exportReport/);
  assert.match(source, /class="report-center-page"/);
  assert.match(source, /class="panel report-shell report-list-shell"/);
  assert.match(source, /class="report-filter-bar"/);
  assert.match(source, /class="report-list-table"/);
  assert.match(source, /场景名称/);
  assert.match(source, /执行中心场景内容/);
  assert.match(source, /操作栏/);
  assert.match(source, /openReportDetail\(row\)/);
  assert.match(source, /class="report-export-actions"/);
  assert.match(source, /@click="refreshReportCenter"/);
  assert.match(source, /@click="exportSelectedReport\('daily'\)"/);
  assert.match(source, /@click="exportSelectedReport\('pdf'\)"/);
  assert.match(source, /@click="exportSelectedReport\('excel'\)"/);
});

test('report center guards every export command', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const canExportReport = computed\(\(\) => hasPermission\('action\.report\.export'\)\)/);
  assert.match(source, /if \(!canExportReport\.value\) return denyUnauthorizedAction\(\);/);
  assert.match(source, /reportBusy \|\| !canExportReport/);
});

test('report center renders an Allure-style report experience', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /allure-report-page/);
  assert.match(source, /class="allure-report-header"/);
  assert.match(source, /class="allure-status-strip"/);
  assert.match(source, /:class="\['allure-status-card', card\.tone\]"/);
  assert.match(source, /allureStatusCards/);
  assert.match(source, /allureBrokenCount/);
  assert.match(source, /allureSkippedCount/);
  assert.match(source, /allure-testcase-table/);
  assert.match(source, /allureTestCaseRows/);
  assert.match(source, /selectedReportDetail\.value/);
  assert.match(source, /normalizeAllureTestCase/);
  assert.match(source, /openReportExecutionTask\(row\)/);
});

test('report center renders an Allure test suite tree with selected case detail', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /const allureSuiteTree = computed/);
  assert.match(source, /const selectedAllureSuiteCase = computed/);
  assert.match(source, /function selectAllureSuiteCase/);
  assert.match(source, /class="allure-suite-view"/);
  assert.match(source, /class="allure-suite-tree"/);
  assert.match(source, /class="allure-suite-case"/);
  assert.match(source, /class="allure-suite-detail"/);
  assert.match(source, /class="allure-suite-tabs"/);
  assert.match(source, /Suites/);
  assert.match(source, /Overview/);
  assert.match(source, /History/);
  assert.match(source, /Retries/);
  assert.match(source, /Execution/);
  assert.match(source, /Test body/);
  assert.match(source, /Attachments/);
});

test('report suite case row keeps execution drilldown as a separate click target', async () => {
  const source = await readFile(appVuePath, 'utf8');
  const [, suiteCaseTag = ''] = source.match(/<(\w+)[^>]*\n\s*v-for="row in group\.cases"[\s\S]*?class="allure-suite-case"/) || [];

  assert.equal(suiteCaseTag, 'div');
  assert.match(source, /role="button"/);
  assert.match(source, /tabindex="0"/);
  assert.match(source, /@keyup\.enter="selectAllureSuiteCase\(row\)"/);
});
