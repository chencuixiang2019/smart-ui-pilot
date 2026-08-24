package com.aitestpilot.workbench.report;

import com.aitestpilot.workbench.execution.ExecutionService;
import com.aitestpilot.workbench.execution.ExecutionStep;
import com.aitestpilot.workbench.execution.ExecutionTask;
import com.aitestpilot.workbench.scenario.ScenarioDefinition;
import com.aitestpilot.workbench.scenario.ScenarioRunLog;
import com.aitestpilot.workbench.scenario.ScenarioService;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final ExecutionService executionService;
    private final ScenarioService scenarioService;
    private int exportSequence = 1000;

    public ReportService(ExecutionService executionService, ScenarioService scenarioService) {
        this.executionService = executionService;
        this.scenarioService = scenarioService;
    }

    public ReportOverview overview(String dateRange, String appId, String envId, String scenarioId, String status) {
        return overview(dateRange, appId, envId, scenarioId, status, null);
    }

    public ReportOverview overview(String dateRange, String appId, String envId, String scenarioId, String status,
                                   List<String> applicationIds) {
        List<ScenarioReportCase> cases = filterScenarioCases(appId, envId, scenarioId, status, applicationIds);
        ReportAggregate aggregate = aggregate(cases);
        return new ReportOverview(
                tabs(),
                metrics(aggregate),
                resultDistribution(aggregate),
                environmentDistribution(cases),
                failureItems(cases),
                qualityScenarios(cases),
                filterOptions(),
                dateRangeLabel(dateRange),
                percentage(aggregate.passedTasks, aggregate.totalTasks),
                aggregate.totalTasks,
                aggregate.totalTasks
        );
    }

    public ReportTrendSummary trends(String dateRange, String appId, String envId, String scenarioId, String status) {
        return trends(dateRange, appId, envId, scenarioId, status, null);
    }

    public ReportTrendSummary trends(String dateRange, String appId, String envId, String scenarioId, String status,
                                     List<String> applicationIds) {
        List<ScenarioReportCase> cases = filterScenarioCases(appId, envId, scenarioId, status, applicationIds);
        ReportAggregate aggregate = aggregate(cases);
        List<ReportTrendPoint> points = new ArrayList<ReportTrendPoint>();
        String[] dates = trendDates();
        int maxTotal = 0;
        for (int i = 0; i < dates.length; i++) {
            int total = i == dates.length - 1 ? aggregate.totalTasks : 0;
            int passed = i == dates.length - 1 ? aggregate.passedTasks : 0;
            int failed = i == dates.length - 1 ? aggregate.failedTasks : 0;
            maxTotal = Math.max(maxTotal, total);
            points.add(new ReportTrendPoint(dates[i], total, passed, failed, percentage(passed, total)));
        }
        return new ReportTrendSummary(points,
                "报告中心已按场景编排真实场景聚合，当前筛选命中 " + aggregate.totalTasks + " 个场景。",
                maxTotal,
                percentage(aggregate.passedTasks, aggregate.totalTasks));
    }

    public ReportFailureSummary failures(String dateRange, String appId, String envId, String scenarioId, String status) {
        return failures(dateRange, appId, envId, scenarioId, status, null);
    }

    public ReportFailureSummary failures(String dateRange, String appId, String envId, String scenarioId,
                                          String status, List<String> applicationIds) {
        List<ScenarioReportCase> cases = filterScenarioCases(appId, envId, scenarioId, status, applicationIds);
        List<ReportFailureItem> items = failureItems(cases);
        return new ReportFailureSummary(items, items.size(), items.isEmpty() ? "" : items.get(0).failureTypeLabel);
    }

    public ReportListSummary listReports(String appId, String envId, String scenarioId, String status,
                                         List<String> applicationIds) {
        List<ReportListItem> items = new ArrayList<ReportListItem>();
        List<ScenarioReportCase> cases = filterScenarioCases(appId, envId, scenarioId, status, applicationIds);
        for (ScenarioReportCase reportCase : cases) {
            if (!hasGeneratedReport(reportCase.task)) continue;
            items.add(reportListItem(reportCase));
        }
        return new ReportListSummary(items, filterOptions(), countReportItems(items));
    }

    public AllureReportDetail detail(String reportId) {
        ReportSource source = findReportSource(reportId);
        if (source == null || source.task == null) {
            throw new IllegalArgumentException("Report not found: " + reportId);
        }
        ScenarioDefinition scenario = source.scenario;
        ExecutionTask task = source.task;
        List<AllureReportDetail.AllureSuiteGroup> groups = new ArrayList<AllureReportDetail.AllureSuiteGroup>();
        List<AllureReportDetail.AllureTestCase> allCases = new ArrayList<AllureReportDetail.AllureTestCase>();
        List<ExecutionStep> steps = task.getSteps() == null ? new ArrayList<ExecutionStep>() : task.getSteps();
        for (ExecutionStep step : steps) {
            AllureReportDetail.AllureTestCase testCase = testCase(task, scenario, step);
            allCases.add(testCase);
            List<AllureReportDetail.AllureTestCase> groupCases = new ArrayList<AllureReportDetail.AllureTestCase>();
            groupCases.add(testCase);
            groups.add(new AllureReportDetail.AllureSuiteGroup(
                    "folder_" + defaultText(step.getId(), String.valueOf(step.getStepNo())),
                    defaultText(step.getName(), "测试步骤 " + step.getStepNo()),
                    "folder",
                    defaultText(step.getAction(), "执行脚本节点"),
                    countAllureCases(groupCases),
                    groupCases
            ));
        }
        ReportStatusCounts counts = countAllureCases(allCases);
        List<AllureReportDetail.AllureSuite> suites = new ArrayList<AllureReportDetail.AllureSuite>();
        suites.add(new AllureReportDetail.AllureSuite(
                "suite_" + defaultText(scenarioId(scenario, task), task.getId()),
                scenarioName(scenario, task),
                scenarioContent(scenario, task),
                counts,
                groups
        ));
        String screenshot = defaultText(task.getScreenshot(), lastStepScreenshot(steps));
        String videoUrl = defaultText(task.getVideoUrl(), artifactUrl(task.getVideoPath()));
        return new AllureReportDetail(
                defaultText(task.getReportId(), reportId),
                task.getId(),
                scenarioId(scenario, task),
                scenarioName(scenario, task),
                scenarioContent(scenario, task),
                appId(scenario, task),
                defaultText(task.getAppName(), applicationLabel(appId(scenario, task))),
                envId(scenario, task),
                defaultText(task.getEnvironmentName(), environmentLabel(envId(scenario, task))),
                defaultText(task.getExecutor(), "-"),
                defaultText(task.getStatus(), "pending"),
                reportStatusLabel(task.getStatus()),
                reportStatusTone(task.getStatus()),
                defaultText(task.getStartTime(), "-"),
                defaultText(task.getEndTime(), "-"),
                defaultText(task.getDuration(), "-"),
                defaultText(task.getPassRate(), "-"),
                screenshot,
                artifactUrl(screenshot),
                videoUrl,
                counts,
                suites,
                taskAttachments(task, screenshot, videoUrl)
        );
    }

    public synchronized ReportExportResult export(ReportExportRequest request) {
        String format = request == null || isBlank(request.format) ? "pdf" : request.format.trim();
        String id = "export_" + format + "_" + (++exportSequence);
        String suffix = "excel".equals(format) ? "xlsx" : ("image".equals(format) ? "png" : format);
        return new ReportExportResult(
                id,
                format,
                "ready",
                "AI_TestPilot_Report_" + id + "." + suffix,
                "/api/reports/download/" + id,
                "报告已基于场景编排真实场景和执行产物生成，可下载或发送给项目干系人。",
                now()
        );
    }

    private List<ScenarioReportCase> filterScenarioCases(String appId, String envId, String scenarioId, String status,
                                                         List<String> applicationIds) {
        List<ScenarioReportCase> result = new ArrayList<ScenarioReportCase>();
        List<ExecutionTask> tasks = executionService.tasks();
        for (ScenarioDefinition scenario : scenarioService.summary().getScenarios()) {
            ExecutionTask task = matchScenarioTask(scenario, tasks);
            ScenarioReportCase reportCase = new ScenarioReportCase(scenario, task);
            if (!matchesApp(scenario.getAppId(), appId, applicationIds)) continue;
            if (!matchesValue(reportCase.envId(), envId)) continue;
            if (!matchesValue(scenario.getId(), scenarioId)) continue;
            if (!matchesStatus(reportCase.status(), status)) continue;
            result.add(reportCase);
        }
        return result;
    }

    private ReportListItem reportListItem(ScenarioReportCase reportCase) {
        ExecutionTask task = reportCase.task;
        ScenarioDefinition scenario = reportCase.scenario;
        String status = defaultText(task.getStatus(), reportCase.status());
        return new ReportListItem(
                defaultText(task.getReportId(), ""),
                defaultText(task.getId(), ""),
                scenarioId(scenario, task),
                scenarioName(scenario, task),
                scenarioContent(scenario, task),
                appId(scenario, task),
                defaultText(task.getAppName(), applicationLabel(appId(scenario, task))),
                envId(scenario, task),
                reportCase.envLabel(),
                defaultText(task.getExecutor(), defaultText(scenario.getOwner(), "-")),
                status,
                reportStatusLabel(status),
                reportStatusTone(status),
                defaultText(task.getStartTime(), "-"),
                defaultText(task.getEndTime(), "-"),
                defaultText(task.getDuration(), "-"),
                "查看报告"
        );
    }

    private boolean hasGeneratedReport(ExecutionTask task) {
        if (task == null || isBlank(task.getReportId())) return false;
        return "success".equals(task.getStatus()) || "failed".equals(task.getStatus());
    }

    private ReportStatusCounts countReportItems(List<ReportListItem> items) {
        int passed = 0;
        int failed = 0;
        int broken = 0;
        int skipped = 0;
        for (ReportListItem item : items) {
            String tone = reportStatusTone(item == null ? "" : item.status);
            if ("passed".equals(tone)) passed++;
            else if ("failed".equals(tone)) failed++;
            else if ("broken".equals(tone)) broken++;
            else skipped++;
        }
        return new ReportStatusCounts(items == null ? 0 : items.size(), passed, failed, broken, skipped);
    }

    private ReportSource findReportSource(String reportId) {
        if (isBlank(reportId)) return null;
        List<ExecutionTask> tasks = executionService.tasks();
        for (ScenarioDefinition scenario : scenarioService.summary().getScenarios()) {
            ExecutionTask task = matchScenarioTask(scenario, tasks);
            if (task != null && reportMatches(task, reportId)) {
                return new ReportSource(scenario, task);
            }
        }
        for (ExecutionTask task : tasks) {
            if (reportMatches(task, reportId)) {
                return new ReportSource(findScenarioForTask(task), task);
            }
        }
        return null;
    }

    private boolean reportMatches(ExecutionTask task, String reportId) {
        if (task == null) return false;
        return reportId.equals(task.getReportId()) || reportId.equals(task.getId());
    }

    private ScenarioDefinition findScenarioForTask(ExecutionTask task) {
        if (task == null) return null;
        for (ScenarioDefinition scenario : scenarioService.summary().getScenarios()) {
            if (defaultText(task.getScenarioId(), "").equals(scenario.getId())
                    || defaultText(task.getId(), "").equals(scenario.getExecutionTaskId())) {
                return scenario;
            }
        }
        return null;
    }

    private AllureReportDetail.AllureTestCase testCase(ExecutionTask task, ScenarioDefinition scenario,
                                                       ExecutionStep step) {
        String tone = allureTone(step.getStatus());
        String screenshot = defaultText(step.getScreenshot(), task.getScreenshot());
        List<AllureReportDetail.AllureStep> steps = new ArrayList<AllureReportDetail.AllureStep>();
        steps.add(new AllureReportDetail.AllureStep(
                defaultText(step.getId(), "step_" + step.getStepNo()),
                step.getStepNo(),
                defaultText(step.getName(), "测试步骤 " + step.getStepNo()),
                defaultText(step.getAction(), ""),
                defaultText(step.getStatus(), "pending"),
                allureStatusText(step.getStatus()),
                tone,
                defaultText(step.getDuration(), "-"),
                screenshot,
                artifactUrl(screenshot),
                defaultText(step.getErrorMessage(), "")
        ));
        return new AllureReportDetail.AllureTestCase(
                defaultText(step.getId(), "step_" + step.getStepNo()),
                defaultText(step.getName(), "测试步骤 " + step.getStepNo()),
                scenarioName(scenario, task) + "#" + defaultText(step.getName(), "测试步骤 " + step.getStepNo()),
                defaultText(step.getStatus(), "pending"),
                allureStatusText(step.getStatus()),
                tone,
                defaultText(step.getDuration(), "-"),
                stepReason(step),
                steps,
                caseAttachments(task, step, screenshot),
                caseParameters(task, scenario, step)
        );
    }

    private List<AllureReportDetail.AllureAttachment> caseAttachments(ExecutionTask task, ExecutionStep step,
                                                                       String screenshot) {
        List<AllureReportDetail.AllureAttachment> attachments = new ArrayList<AllureReportDetail.AllureAttachment>();
        attachments.add(new AllureReportDetail.AllureAttachment("最终截图", "image", screenshot,
                artifactUrl(screenshot), ""));
        attachments.add(new AllureReportDetail.AllureAttachment("执行日志", "text", "", "",
                logContent(task, step)));
        if (!isBlank(step.getDomSnapshot())) {
            attachments.add(new AllureReportDetail.AllureAttachment("DOM 快照", "text", step.getDomSnapshot(), "",
                    step.getDomSnapshot()));
        }
        String videoUrl = defaultText(task.getVideoUrl(), artifactUrl(task.getVideoPath()));
        if (!isBlank(videoUrl)) {
            attachments.add(new AllureReportDetail.AllureAttachment("执行视频", "video", task.getVideoPath(),
                    videoUrl, ""));
        }
        return attachments;
    }

    private List<AllureReportDetail.AllureAttachment> taskAttachments(ExecutionTask task, String screenshot,
                                                                       String videoUrl) {
        List<AllureReportDetail.AllureAttachment> attachments = new ArrayList<AllureReportDetail.AllureAttachment>();
        attachments.add(new AllureReportDetail.AllureAttachment("最终截图", "image", screenshot,
                artifactUrl(screenshot), ""));
        attachments.add(new AllureReportDetail.AllureAttachment("执行日志", "text", "", "",
                logContent(task, null)));
        if (!isBlank(videoUrl)) {
            attachments.add(new AllureReportDetail.AllureAttachment("执行视频", "video", task.getVideoPath(),
                    videoUrl, ""));
        }
        return attachments;
    }

    private List<AllureReportDetail.AllureParameter> caseParameters(ExecutionTask task, ScenarioDefinition scenario,
                                                                    ExecutionStep step) {
        return Arrays.asList(
                new AllureReportDetail.AllureParameter("scenario", scenarioName(scenario, task)),
                new AllureReportDetail.AllureParameter("environment", defaultText(task.getEnvironmentName(), envId(scenario, task))),
                new AllureReportDetail.AllureParameter("executionTask", defaultText(task.getId(), "-")),
                new AllureReportDetail.AllureParameter("stepNo", String.valueOf(step.getStepNo()))
        );
    }

    private ReportStatusCounts countAllureCases(List<AllureReportDetail.AllureTestCase> cases) {
        int passed = 0;
        int failed = 0;
        int broken = 0;
        int skipped = 0;
        for (AllureReportDetail.AllureTestCase testCase : cases) {
            if ("passed".equals(testCase.tone)) passed++;
            else if ("failed".equals(testCase.tone)) failed++;
            else if ("broken".equals(testCase.tone)) broken++;
            else skipped++;
        }
        return new ReportStatusCounts(cases == null ? 0 : cases.size(), passed, failed, broken, skipped);
    }

    private String stepReason(ExecutionStep step) {
        if (step == null) return "";
        if (!isBlank(step.getErrorMessage())) return step.getErrorMessage();
        if ("passed".equals(step.getStatus()) || "success".equals(step.getStatus())) return "步骤通过";
        if ("running".equals(step.getStatus())) return "执行中";
        if ("pending".equals(step.getStatus())) return "未执行";
        return defaultText(step.getAction(), "");
    }

    private String logContent(ExecutionTask task, ExecutionStep step) {
        StringBuilder builder = new StringBuilder();
        if (step != null) {
            builder.append("[").append(defaultText(step.getStatus(), "pending")).append("] ")
                    .append(defaultText(step.getName(), "测试步骤")).append(" - ")
                    .append(defaultText(step.getAction(), ""))
                    .append("\n");
            if (!isBlank(step.getErrorMessage())) {
                builder.append(step.getErrorMessage()).append("\n");
            }
        }
        if (task != null && task.getLogs() != null) {
            for (com.aitestpilot.workbench.execution.ExecutionLog log : task.getLogs()) {
                builder.append(defaultText(log.getTimestamp(), "--:--:--")).append(" ")
                        .append(defaultText(log.getLevel(), "info")).append(" ")
                        .append(defaultText(log.getMessage(), "")).append("\n");
            }
        }
        return builder.toString().trim();
    }

    private String lastStepScreenshot(List<ExecutionStep> steps) {
        if (steps == null) return "";
        for (int i = steps.size() - 1; i >= 0; i--) {
            String screenshot = steps.get(i) == null ? "" : steps.get(i).getScreenshot();
            if (!isBlank(screenshot)) return screenshot;
        }
        return "";
    }

    private ExecutionTask matchScenarioTask(ScenarioDefinition scenario, List<ExecutionTask> tasks) {
        if (scenario == null || tasks == null) return null;
        String executionTaskId = scenario.getExecutionTaskId();
        if (!isBlank(executionTaskId)) {
            for (ExecutionTask task : tasks) {
                if (executionTaskId.equals(task.getId())) {
                    return task;
                }
            }
        }

        ExecutionTask best = null;
        int bestScore = -1;
        for (ExecutionTask task : tasks) {
            if (!scenario.getId().equals(task.getScenarioId())) continue;
            if (!isBlank(task.getAppId()) && !isSameApplication(task.getAppId(), scenario.getAppId())) continue;
            int score = scenarioTaskScore(task);
            if (score > bestScore) {
                best = task;
                bestScore = score;
            }
        }
        return best;
    }

    private int scenarioTaskScore(ExecutionTask task) {
        int score = 0;
        if ("success".equals(task.getStatus()) || "failed".equals(task.getStatus())) score += 100;
        if (!isBlank(task.getReportId())) score += 40;
        if ("running".equals(task.getStatus())) score += 30;
        if ("history".equals(task.getTaskType()) || "immediate".equals(task.getTaskType())) score += 10;
        if (!isBlank(task.getEndTime())) score += 5;
        return score;
    }

    private boolean isSameApplication(String taskAppId, String scenarioAppId) {
        if (defaultText(taskAppId, "").equals(defaultText(scenarioAppId, ""))) return true;
        return ("app_shop".equals(taskAppId) && "app_001".equals(scenarioAppId))
                || ("app_001".equals(taskAppId) && "app_shop".equals(scenarioAppId));
    }

    private boolean matchesApp(String value, String appId, List<String> applicationIds) {
        if (applicationIds != null && !applicationIds.contains(value)) return false;
        return matchesValue(value, appId);
    }

    private boolean matchesValue(String value, String filter) {
        return isBlank(filter) || "all".equalsIgnoreCase(filter.trim()) || filter.trim().equals(value);
    }

    private boolean matchesStatus(String value, String filter) {
        if (isBlank(filter) || "all".equalsIgnoreCase(filter.trim())) return true;
        if ("review".equalsIgnoreCase(filter.trim())) {
            return "running".equals(value) || "pending".equals(value);
        }
        return filter.trim().equals(value);
    }

    private ReportAggregate aggregate(List<ScenarioReportCase> cases) {
        ReportAggregate aggregate = new ReportAggregate();
        aggregate.totalTasks = cases.size();
        for (ScenarioReportCase reportCase : cases) {
            String status = reportCase.status();
            if ("success".equals(status)) {
                aggregate.passedTasks++;
            } else if ("failed".equals(status)) {
                aggregate.failedTasks++;
            } else {
                aggregate.pendingTasks++;
            }
        }
        return aggregate;
    }

    private List<ReportMetric> metrics(ReportAggregate aggregate) {
        return Arrays.asList(
                new ReportMetric("场景用例", String.valueOf(aggregate.totalTasks), "来源：场景编排真实场景", "blue"),
                new ReportMetric("已执行", String.valueOf(aggregate.passedTasks + aggregate.failedTasks), "已有执行产物的场景", "cyan"),
                new ReportMetric("通过场景", String.valueOf(aggregate.passedTasks), "场景运行状态 success", "green"),
                new ReportMetric("失败场景", String.valueOf(aggregate.failedTasks), "场景运行状态 failed", "red"),
                new ReportMetric("通过率", formatPercentage(percentage(aggregate.passedTasks, aggregate.totalTasks)),
                        "按当前筛选的场景用例计算", "orange")
        );
    }

    private List<ReportDistributionItem> resultDistribution(ReportAggregate aggregate) {
        return Arrays.asList(
                new ReportDistributionItem("通过", aggregate.passedTasks,
                        percentage(aggregate.passedTasks, aggregate.totalTasks), "#16a34a"),
                new ReportDistributionItem("失败", aggregate.failedTasks,
                        percentage(aggregate.failedTasks, aggregate.totalTasks), "#ef4444"),
                new ReportDistributionItem("未完成", aggregate.pendingTasks,
                        percentage(aggregate.pendingTasks, aggregate.totalTasks), "#f97316")
        );
    }

    private List<ReportDistributionItem> environmentDistribution(List<ScenarioReportCase> cases) {
        Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
        for (ScenarioReportCase reportCase : cases) {
            String label = reportCase.envLabel();
            counts.put(label, counts.containsKey(label) ? counts.get(label) + 1 : 1);
        }
        int total = cases.size();
        List<ReportDistributionItem> result = new ArrayList<ReportDistributionItem>();
        String[] colors = {"#2563eb", "#f97316", "#16a34a", "#7c3aed", "#0891b2"};
        int index = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            result.add(new ReportDistributionItem(entry.getKey(), entry.getValue(),
                    percentage(entry.getValue(), total), colors[index % colors.length]));
            index++;
        }
        while (result.size() < 3) {
            result.add(new ReportDistributionItem(result.size() == 0 ? "test" : result.size() == 1 ? "staging" : "prod",
                    0, 0, colors[result.size()]));
        }
        return result;
    }

    private List<ReportFailureItem> failureItems(List<ScenarioReportCase> cases) {
        List<ReportFailureItem> result = new ArrayList<ReportFailureItem>();
        int failedTotal = 0;
        for (ScenarioReportCase reportCase : cases) {
            if ("failed".equals(reportCase.status())) failedTotal++;
        }
        for (ScenarioReportCase reportCase : cases) {
            if (!"failed".equals(reportCase.status())) continue;
            String reason = reportCase.failureReason();
            result.add(new ReportFailureItem(
                    "fail_" + reportCase.scenario.getId(),
                    reportCase.scenario.getName(),
                    "scenario_failed",
                    failureTypeLabel(reason),
                    1,
                    failedTotal == 0 ? 0 : Math.max(1, (int) Math.round(100.0 / failedTotal)),
                    reportCase.scenario.getName(),
                    reportCase.envLabel(),
                    reportCase.executionTaskId(),
                    reason,
                    "bad"
            ));
        }
        return result;
    }

    private List<ReportQualityScenario> qualityScenarios(List<ScenarioReportCase> cases) {
        List<ReportQualityScenario> result = new ArrayList<ReportQualityScenario>();
        for (ScenarioReportCase reportCase : cases) {
            String status = reportCase.status();
            int passRate = reportCase.passRate();
            int failedCount = "failed".equals(status) ? 1 : 0;
            result.add(new ReportQualityScenario(
                    reportCase.scenario.getId(),
                    reportCase.scenario.getName(),
                    reportCase.healthScore(passRate),
                    passRate,
                    failedCount,
                    defaultText(reportCase.scenario.getOwner(), "-"),
                    qualityStatus(status),
                    qualityTone(status),
                    reportCase.lastRunTime(),
                    reportCase.executionTaskId(),
                    reportCase.reportId()
            ));
        }
        return result;
    }

    private String failedStepError(ExecutionTask task) {
        if (task == null || task.getSteps() == null) return "";
        for (ExecutionStep step : task.getSteps()) {
            if ("failed".equals(step.getStatus())) {
                return defaultText(step.getErrorMessage(), step.getName());
            }
        }
        return "";
    }

    private String scenarioRunLogError(ScenarioDefinition scenario) {
        if (scenario == null || scenario.getRunLogs() == null) return "";
        List<ScenarioRunLog> logs = scenario.getRunLogs();
        for (int i = logs.size() - 1; i >= 0; i--) {
            ScenarioRunLog log = logs.get(i);
            if (log != null && "failed".equals(log.getStatus())) {
                return defaultText(log.getMessage(), log.getNodeName());
            }
        }
        return "";
    }

    private String failureTypeLabel(String reason) {
        if (reason != null && (reason.contains("断言") || reason.toLowerCase().contains("assert"))) {
            return "断言失败";
        }
        if (reason != null && (reason.contains("超时") || reason.toLowerCase().contains("timeout"))) {
            return "等待超时";
        }
        if (reason != null && (reason.contains("元素") || reason.toLowerCase().contains("selector"))) {
            return "元素定位失败";
        }
        if (reason != null && reason.contains("登录态")) {
            return "登录态前置失败";
        }
        return "场景执行失败";
    }

    private String normalizeScenarioStatus(ScenarioDefinition scenario, ExecutionTask task) {
        String runStatus = scenario == null ? "" : scenario.getRunStatus();
        if ("success".equals(runStatus)) return "success";
        if ("failed".equals(runStatus) || "precondition_failed".equals(runStatus)) return "failed";
        if ("running".equals(runStatus)) return "running";
        if ("pending".equals(runStatus) || "queued".equals(runStatus)) return "pending";
        if (task != null && !isBlank(task.getStatus())) {
            if ("success".equals(task.getStatus())) return "success";
            if ("failed".equals(task.getStatus())) return "failed";
            if ("running".equals(task.getStatus())) return "running";
        }
        return "pending";
    }

    private String scenarioId(ScenarioDefinition scenario, ExecutionTask task) {
        if (scenario != null && !isBlank(scenario.getId())) return scenario.getId();
        return task == null ? "" : defaultText(task.getScenarioId(), "");
    }

    private String scenarioName(ScenarioDefinition scenario, ExecutionTask task) {
        if (scenario != null && !isBlank(scenario.getName())) return scenario.getName();
        if (task != null && !isBlank(task.getScenarioName())) return task.getScenarioName();
        return task == null ? "-" : defaultText(task.getName(), "-");
    }

    private String scenarioContent(ScenarioDefinition scenario, ExecutionTask task) {
        String taskName = task == null ? "" : defaultText(task.getName(), "");
        String description = scenario == null ? "" : defaultText(scenario.getDescription(), "");
        if (!isBlank(taskName) && !isBlank(description) && !taskName.equals(description)) {
            return taskName + " / " + description;
        }
        return defaultText(taskName, defaultText(description, "-"));
    }

    private String appId(ScenarioDefinition scenario, ExecutionTask task) {
        if (scenario != null && !isBlank(scenario.getAppId())) return scenario.getAppId();
        return task == null ? "" : defaultText(task.getAppId(), "");
    }

    private String envId(ScenarioDefinition scenario, ExecutionTask task) {
        if (task != null && !isBlank(task.getEnvId())) return task.getEnvId();
        if (scenario != null && !isBlank(scenario.getLastRunEnvId())) return scenario.getLastRunEnvId();
        return scenario == null ? "" : defaultText(scenario.getEnvId(), "");
    }

    private String reportStatusLabel(String status) {
        if ("success".equals(status) || "passed".equals(status)) return "通过";
        if ("failed".equals(status)) return "失败";
        if ("running".equals(status)) return "执行中";
        if ("canceled".equals(status)) return "已取消";
        return "待执行";
    }

    private String reportStatusTone(String status) {
        if ("success".equals(status) || "passed".equals(status)) return "passed";
        if ("failed".equals(status)) return "failed";
        if ("running".equals(status)) return "skipped";
        return "skipped";
    }

    private String allureTone(String status) {
        if ("passed".equals(status) || "success".equals(status)) return "passed";
        if ("failed".equals(status)) return "failed";
        if ("broken".equals(status)) return "broken";
        return "skipped";
    }

    private String allureStatusText(String status) {
        String tone = allureTone(status);
        if ("passed".equals(tone)) return "Passed";
        if ("failed".equals(tone)) return "Failed";
        if ("broken".equals(tone)) return "Broken";
        return "Skipped";
    }

    private String artifactUrl(String ref) {
        String value = defaultText(ref, "");
        if (isBlank(value)) return "";
        String lower = value.toLowerCase(java.util.Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("data:")) return value;
        if (value.startsWith("/")) return value;
        if (lower.startsWith("screenshots/") || lower.startsWith("videos/")) return "/artifacts/" + value;
        return "";
    }

    private String qualityStatus(String status) {
        if ("success".equals(status)) return "通过";
        if ("failed".equals(status)) return "失败";
        if ("running".equals(status)) return "运行中";
        if ("pending".equals(status)) return "未执行";
        return status;
    }

    private String qualityTone(String status) {
        if ("success".equals(status)) return "ok";
        if ("failed".equals(status)) return "bad";
        if ("running".equals(status)) return "run";
        if ("pending".equals(status)) return "warn";
        return "gray";
    }

    private ReportFilterOptions filterOptions() {
        List<ReportOption> appOptions = new ArrayList<ReportOption>();
        List<ReportOption> envOptions = new ArrayList<ReportOption>();
        List<ReportOption> scenarioOptions = new ArrayList<ReportOption>();
        envOptions.add(new ReportOption("all", "全部环境"));
        scenarioOptions.add(new ReportOption("all", "全部场景"));
        Map<String, String> apps = new LinkedHashMap<String, String>();
        Map<String, String> envs = new LinkedHashMap<String, String>();
        Map<String, String> scenarios = new LinkedHashMap<String, String>();
        for (ScenarioDefinition scenario : scenarioService.summary().getScenarios()) {
            apps.put(scenario.getAppId(), applicationLabel(scenario.getAppId()));
            envs.put(defaultText(scenario.getLastRunEnvId(), scenario.getEnvId()),
                    environmentLabel(defaultText(scenario.getLastRunEnvId(), scenario.getEnvId())));
            scenarios.put(scenario.getId(), scenario.getName());
        }
        appendOptions(appOptions, apps);
        appOptions.add(new ReportOption("all", "全部应用"));
        appendOptions(envOptions, envs);
        appendOptions(scenarioOptions, scenarios);
        return new ReportFilterOptions(
                Arrays.asList(new ReportOption("last7days", "近 7 天"), new ReportOption("last30days", "近 30 天"), new ReportOption("today", "今天")),
                appOptions,
                envOptions,
                scenarioOptions,
                Arrays.asList(new ReportOption("all", "全部状态"), new ReportOption("success", "通过"), new ReportOption("failed", "失败"), new ReportOption("review", "未完成"))
        );
    }

    private void appendOptions(List<ReportOption> target, Map<String, String> source) {
        for (Map.Entry<String, String> entry : source.entrySet()) {
            if (!isBlank(entry.getKey())) {
                target.add(new ReportOption(entry.getKey(), entry.getValue()));
            }
        }
    }

    private List<ReportTab> tabs() {
        return Arrays.asList(
                new ReportTab("overview", "测试总览", "查看场景编排真实场景、通过率和失败分布"),
                new ReportTab("trend", "趋势分析", "按场景执行结果查看任务量、通过率和失败数"),
                new ReportTab("quality", "质量看板", "查看每个真实场景的执行健康度")
        );
    }

    private String[] trendDates() {
        return new String[]{"D-6", "D-5", "D-4", "D-3", "D-2", "D-1", "Today"};
    }

    private String dateRangeLabel(String dateRange) {
        if ("today".equals(dateRange)) return "今天";
        if ("last30days".equals(dateRange)) return "近 30 天";
        return "近 7 天";
    }

    private int parsePercent(String value) {
        if (isBlank(value) || "-".equals(value.trim())) return 0;
        try {
            return (int) Math.round(Double.parseDouble(value.replace("%", "").trim()));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private double percentage(int part, int total) {
        if (total <= 0) return 0;
        return Math.round(part * 10000.0 / total) / 100.0;
    }

    private String formatPercentage(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f%%", value);
    }

    private String applicationLabel(String value) {
        if ("app_001".equals(value)) return "电商系统";
        if ("app_member".equals(value)) return "会员系统";
        if ("app_admin".equals(value)) return "后台系统";
        return defaultText(value, "-");
    }

    private String environmentLabel(String value) {
        if ("env_test".equals(value)) return "test";
        if ("env_staging".equals(value)) return "staging";
        if ("env_prod".equals(value)) return "prod";
        return defaultText(value, "-");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    private class ScenarioReportCase {
        private final ScenarioDefinition scenario;
        private final ExecutionTask task;

        private ScenarioReportCase(ScenarioDefinition scenario, ExecutionTask task) {
            this.scenario = scenario;
            this.task = task;
        }

        private String status() {
            return normalizeScenarioStatus(scenario, task);
        }

        private String envId() {
            if (task != null && !isBlank(task.getEnvId())) return task.getEnvId();
            return defaultText(scenario.getLastRunEnvId(), scenario.getEnvId());
        }

        private String envLabel() {
            if (task != null && !isBlank(task.getEnvironmentName())) return task.getEnvironmentName();
            return environmentLabel(envId());
        }

        private String executionTaskId() {
            return task == null ? "" : defaultText(task.getId(), "");
        }

        private String reportId() {
            return task == null ? "" : defaultText(task.getReportId(), "");
        }

        private String lastRunTime() {
            if (task != null) {
                return defaultText(task.getEndTime(), task.getStartTime());
            }
            return "未执行";
        }

        private String failureReason() {
            if (task != null) {
                String reason = defaultText(task.getFailureReason(), failedStepError(task));
                if (!isBlank(reason)) return reason;
            }
            String authError = defaultText(scenario.getAuthPreconditionMessage(), scenarioRunLogError(scenario));
            return defaultText(authError, defaultText(scenario.getValidationSummary(), "场景执行失败"));
        }

        private int passRate() {
            String status = status();
            if ("success".equals(status)) return 100;
            if (task != null) return parsePercent(task.getPassRate());
            return 0;
        }

        private int healthScore(int passRate) {
            String status = status();
            if ("success".equals(status)) return 100;
            if ("failed".equals(status)) return Math.max(1, Math.min(99, passRate));
            if (task != null) return Math.max(0, Math.min(100, task.getProgress()));
            return 0;
        }
    }

    private static class ReportAggregate {
        private int totalTasks;
        private int passedTasks;
        private int failedTasks;
        private int pendingTasks;
    }

    private static class ReportSource {
        private final ScenarioDefinition scenario;
        private final ExecutionTask task;

        private ReportSource(ScenarioDefinition scenario, ExecutionTask task) {
            this.scenario = scenario;
            this.task = task;
        }
    }
}
