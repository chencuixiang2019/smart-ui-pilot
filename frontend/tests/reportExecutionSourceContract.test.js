import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');
const reportServicePath = resolve(currentDir, '../../backend/src/main/java/com/aitestpilot/workbench/report/ReportService.java');
const reportControllerPath = resolve(currentDir, '../../backend/src/main/java/com/aitestpilot/workbench/report/ReportController.java');
const reportDetailPath = resolve(currentDir, '../../backend/src/main/java/com/aitestpilot/workbench/report/AllureReportDetail.java');

test('backend report center is aggregated from real scenario designer cases', async () => {
  const source = await readFile(reportServicePath, 'utf8');

  assert.match(source, /import com\.aitestpilot\.workbench\.execution\.ExecutionService;/);
  assert.match(source, /import com\.aitestpilot\.workbench\.execution\.ExecutionTask;/);
  assert.match(source, /import com\.aitestpilot\.workbench\.scenario\.ScenarioDefinition;/);
  assert.match(source, /import com\.aitestpilot\.workbench\.scenario\.ScenarioService;/);
  assert.match(source, /private final ExecutionService executionService;/);
  assert.match(source, /private final ScenarioService scenarioService;/);
  assert.match(source, /public ReportService\(ExecutionService executionService, ScenarioService scenarioService\)/);
  assert.match(source, /scenarioService\.summary\(\)\.getScenarios\(\)/);
  assert.match(source, /executionService\.tasks\(\)/);
  assert.match(source, /filterScenarioCases/);
  assert.match(source, /matchScenarioTask/);
  assert.match(source, /scenario\.getId\(\)/);
  assert.match(source, /scenario\.getName\(\)/);
  assert.match(source, /scenario\.getRunStatus\(\)/);
  assert.match(source, /scenario\.getExecutionTaskId\(\)/);
  assert.match(source, /new ReportFailureItem/);
  assert.match(source, /new ReportQualityScenario/);
  assert.match(source, /public ReportListSummary listReports/);
  assert.match(source, /public AllureReportDetail detail/);
  assert.match(source, /hasGeneratedReport/);
  assert.match(source, /new AllureReportDetail\.AllureSuiteGroup/);
  assert.doesNotMatch(source, /defaultText\(task\.getScenarioName\(\), task\.getName\(\)\)/);
  assert.match(source, /apps\.put\(scenario\.getAppId\(\), applicationLabel\(scenario\.getAppId\(\)\)\)/);
  assert.match(source, /appOptions\.add\(new ReportOption\("all", "全部应用"\)\)/);
});

test('backend exposes report list and allure detail endpoints', async () => {
  const source = await readFile(reportControllerPath, 'utf8');

  assert.match(source, /@GetMapping\(value = "\/list"/);
  assert.match(source, /ReportListSummary/);
  assert.match(source, /@GetMapping\(value = "\/\{reportId\}"/);
  assert.match(source, /AllureReportDetail/);
});

test('frontend report Test Cases tree renders from selected report detail suites', async () => {
  const source = await readFile(appVuePath, 'utf8');

  const [, rowsBlock = ''] = source.match(/const allureTestCaseRows = computed\(\(\) => \{([\s\S]*?)\n\}\);/) || [];

  assert.match(rowsBlock, /selectedReportDetail\.value/);
  assert.match(rowsBlock, /detail\.suites/);
  assert.match(rowsBlock, /normalizeAllureTestCase/);
  assert.doesNotMatch(rowsBlock, /reportQualityScenarios\.value\.map/);
  assert.doesNotMatch(rowsBlock, /reportFailureItems\.value\.map/);
  assert.doesNotMatch(rowsBlock, /failureRows/);
  assert.match(source, /fetchReportList/);
  assert.match(source, /fetchReportDetail/);
  assert.match(source, /appId: 'app_001'/);
});

test('allure report detail model exposes suites folders cases steps and attachments', async () => {
  const source = await readFile(reportDetailPath, 'utf8');

  assert.match(source, /public List<AllureSuite> suites;/);
  assert.match(source, /public List<AllureSuiteGroup> groups;/);
  assert.match(source, /public List<AllureTestCase> cases;/);
  assert.match(source, /public List<AllureStep> steps;/);
  assert.match(source, /public List<AllureAttachment> attachments;/);
});
