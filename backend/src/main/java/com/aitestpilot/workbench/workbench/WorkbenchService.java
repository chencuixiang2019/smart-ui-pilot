package com.aitestpilot.workbench.workbench;

import com.aitestpilot.workbench.execution.ExecutionService;
import com.aitestpilot.workbench.execution.ExecutionTask;
import com.aitestpilot.workbench.recording.RecordingService;
import com.aitestpilot.workbench.recording.RecordingSession;
import com.aitestpilot.workbench.scenario.ScenarioDefinition;
import com.aitestpilot.workbench.scenario.ScenarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class WorkbenchService {

    private RecordingService recordingService;
    private ScenarioService scenarioService;
    private ExecutionService executionService;

    public WorkbenchService() {
    }

    @Autowired
    public WorkbenchService(RecordingService recordingService, ScenarioService scenarioService,
                            ExecutionService executionService) {
        this.recordingService = recordingService;
        this.scenarioService = scenarioService;
        this.executionService = executionService;
    }

    public WorkbenchSummary getSummary() {
        return new WorkbenchSummary(
                navItems(),
                processFlow(),
                metrics(),
                executionQueue(),
                qualityRisk()
        );
    }

    public WorkbenchSummary getSummary(List<String> applicationIds) {
        Set<String> allowed = new HashSet<String>(applicationIds);
        List<RecordingSession> recordings = new ArrayList<RecordingSession>();
        for (RecordingSession recording : recordingService.getCenterSummary().getRecordings()) {
            if (allowed.contains(recording.getAppId())) recordings.add(recording);
        }
        List<ScenarioDefinition> scenarios = new ArrayList<ScenarioDefinition>();
        for (ScenarioDefinition scenario : scenarioService.summary().getScenarios()) {
            if (allowed.contains(scenario.getAppId())) scenarios.add(scenario);
        }
        List<ExecutionTask> executions = new ArrayList<ExecutionTask>();
        for (ExecutionTask execution : executionService.tasks()) {
            if (allowed.contains(execution.getAppId())) executions.add(execution);
        }

        List<WorkbenchSummary.NavItem> scopedNavItems = navItems();
        for (WorkbenchSummary.NavItem item : scopedNavItems) {
            item.setCount(0);
        }
        updateNavCount(scopedNavItems, "recording", recordings.size());
        updateNavCount(scopedNavItems, "dsl", countValidDsl(recordings));
        updateNavCount(scopedNavItems, "scenario", scenarios.size());
        updateNavCount(scopedNavItems, "execution", executions.size());
        updateNavCount(scopedNavItems, "healing", countFailedExecutions(executions));
        return new WorkbenchSummary(
                scopedNavItems,
                processFlow(),
                scopedMetrics(recordings, scenarios, executions),
                scopedExecutionQueue(executions),
                scopedQualityRisk(executions)
        );
    }

    private void updateNavCount(List<WorkbenchSummary.NavItem> items, String key, int count) {
        for (WorkbenchSummary.NavItem item : items) {
            if (key.equals(item.getKey())) item.setCount(count);
        }
    }

    private List<WorkbenchSummary.Metric> scopedMetrics(List<RecordingSession> recordings,
                                                         List<ScenarioDefinition> scenarios,
                                                         List<ExecutionTask> executions) {
        int aiRecordings = 0;
        for (RecordingSession recording : recordings) {
            if ("ai".equals(recording.getRecordingMode())) aiRecordings++;
        }
        int validDsl = countValidDsl(recordings);
        int failed = countFailedExecutions(executions);
        int passed = 0;
        for (ExecutionTask execution : executions) {
            if (isPassed(execution)) passed++;
        }
        int completed = passed + failed;
        double passRate = completed == 0 ? 0 : Math.round(passed * 10000.0 / completed) / 100.0;
        List<WorkbenchSummary.Metric> base = metrics();
        return Arrays.asList(
                new WorkbenchSummary.Metric(base.get(0).getLabel(), String.valueOf(recordings.size()),
                        "\u542b " + aiRecordings + " \u6761 AI \u5f55\u5236", base.get(0).getTone()),
                new WorkbenchSummary.Metric(base.get(1).getLabel(), String.valueOf(validDsl),
                        "\u5f53\u524d\u5e94\u7528\u8303\u56f4", base.get(1).getTone()),
                new WorkbenchSummary.Metric(base.get(2).getLabel(), String.valueOf(scenarios.size()),
                        "\u5f53\u524d\u5e94\u7528\u8303\u56f4", base.get(2).getTone()),
                new WorkbenchSummary.Metric(base.get(3).getLabel(), String.valueOf(failed),
                        "\u5f53\u524d\u5e94\u7528\u8303\u56f4", base.get(3).getTone()),
                new WorkbenchSummary.Metric(base.get(4).getLabel(),
                        String.format(java.util.Locale.ROOT, "%.2f%%", passRate),
                        "\u5f53\u524d\u5e94\u7528\u8303\u56f4", base.get(4).getTone())
        );
    }

    private int countValidDsl(List<RecordingSession> recordings) {
        int count = 0;
        for (RecordingSession recording : recordings) {
            if ("converted".equals(recording.getStatus()) || !isBlank(recording.getDslScriptId())) count++;
        }
        return count;
    }

    private int countFailedExecutions(List<ExecutionTask> executions) {
        int count = 0;
        for (ExecutionTask execution : executions) {
            if (isFailed(execution)) count++;
        }
        return count;
    }

    private List<WorkbenchSummary.ExecutionTask> scopedExecutionQueue(List<ExecutionTask> executions) {
        List<WorkbenchSummary.ExecutionTask> result = new ArrayList<WorkbenchSummary.ExecutionTask>();
        for (ExecutionTask execution : executions) {
            result.add(new WorkbenchSummary.ExecutionTask(
                    execution.getAppId(), execution.getName(), execution.getScenarioName(),
                    execution.getEnvironmentName(), execution.getStatusLabel(), execution.getStatusTone(),
                    execution.getStartTime(), "\u67e5\u770b", "execution"));
        }
        return result;
    }

    private WorkbenchSummary.QualityRisk scopedQualityRisk(List<ExecutionTask> executions) {
        int passed = 0;
        int failed = 0;
        int pending = 0;
        for (ExecutionTask execution : executions) {
            if (isPassed(execution)) passed++;
            else if (isFailed(execution)) failed++;
            else pending++;
        }
        int completed = passed + failed;
        double passRate = completed == 0 ? 0 : Math.round(passed * 10000.0 / completed) / 100.0;
        WorkbenchSummary.QualityRisk base = qualityRisk();
        return new WorkbenchSummary.QualityRisk(
                Arrays.asList(
                        new WorkbenchSummary.DistributionItem(base.getResultDistribution().get(0).getLabel(), passed,
                                base.getResultDistribution().get(0).getColor()),
                        new WorkbenchSummary.DistributionItem(base.getResultDistribution().get(1).getLabel(), failed,
                                base.getResultDistribution().get(1).getColor()),
                        new WorkbenchSummary.DistributionItem(base.getResultDistribution().get(2).getLabel(), pending,
                                base.getResultDistribution().get(2).getColor())
                ),
                new ArrayList<WorkbenchSummary.FailureItem>(),
                passRate,
                0
        );
    }

    private boolean isPassed(ExecutionTask execution) {
        return "completed".equals(execution.getStatus()) || "passed".equals(execution.getStatus())
                || "success".equals(execution.getStatus());
    }

    private boolean isFailed(ExecutionTask execution) {
        return "failed".equals(execution.getStatus());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private java.util.List<WorkbenchSummary.NavItem> navItems() {
        return Arrays.asList(
                new WorkbenchSummary.NavItem("dashboard", "工作台", "⌂", 8, true),
                new WorkbenchSummary.NavItem("recording", "录制中心", "●", 89, false),
                new WorkbenchSummary.NavItem("dsl", "DSL 设计器", "{ }", 72, true),
                new WorkbenchSummary.NavItem("scenario", "场景编排", "◇", 16, false),
                new WorkbenchSummary.NavItem("data", "数据管理", "▦", 5, true),
                new WorkbenchSummary.NavItem("assertion", "断言中心", "✓", 28, true),
                new WorkbenchSummary.NavItem("execution", "执行中心", "▶", 35, true),
                new WorkbenchSummary.NavItem("healing", "AI 自愈", "✦", 4, true),
                new WorkbenchSummary.NavItem("report", "报告中心", "▤", 12, true),
                new WorkbenchSummary.NavItem("users", "用户管理", "♙", 4, true),
                new WorkbenchSummary.NavItem("settings", "系统设置", "⚙", 3, true)
        );
    }

    private java.util.List<WorkbenchSummary.ProcessStep> processFlow() {
        return Arrays.asList(
                new WorkbenchSummary.ProcessStep("recording", "录制", "支持手动操作录制和 AI 录制，沉淀步骤、关键截图和 DOM 快照。", "recording"),
                new WorkbenchSummary.ProcessStep("dsl", "转 DSL", "清洗步骤并生成标准化脚本资产。", "dsl"),
                new WorkbenchSummary.ProcessStep("scenario", "编排", "组合脚本、条件、循环和并行流程。", "scenario"),
                new WorkbenchSummary.ProcessStep("data", "数据", "绑定环境变量、账号池和数据集。", "data"),
                new WorkbenchSummary.ProcessStep("execution", "执行", "发起即时、定时或回归任务。", "execution"),
                new WorkbenchSummary.ProcessStep("healing", "自愈", "分析失败原因并生成修复建议。", "healing"),
                new WorkbenchSummary.ProcessStep("report", "报告", "输出质量趋势和失败分布。", "report")
        );
    }

    private java.util.List<WorkbenchSummary.Metric> metrics() {
        return Arrays.asList(
                new WorkbenchSummary.Metric("录制资产", "89", "含 3 条 AI 录制", "blue"),
                new WorkbenchSummary.Metric("有效 DSL", "72", "校验通过率 95.4%", "green"),
                new WorkbenchSummary.Metric("场景数量", "16", "覆盖 5 个业务域", "cyan"),
                new WorkbenchSummary.Metric("失败任务", "4", "2 条待 AI 复核", "red"),
                new WorkbenchSummary.Metric("整体通过率", "87.28%", "较昨日下降 2.1%", "orange")
        );
    }

    private java.util.List<WorkbenchSummary.ExecutionTask> executionQueue() {
        return Arrays.asList(
                new WorkbenchSummary.ExecutionTask("登录回归测试", "用户登录场景", "test", "运行中", "run", "10:30", "查看", "execution"),
                new WorkbenchSummary.ExecutionTask("下单流程测试", "下单支付", "test", "已完成", "ok", "10:12", "报告", "report"),
                new WorkbenchSummary.ExecutionTask("搜索商品测试", "搜索商品", "test", "失败", "bad", "09:58", "自愈", "healing"),
                new WorkbenchSummary.ExecutionTask("会员中心测试", "会员资料", "staging", "已完成", "ok", "09:24", "复盘", "execution")
        );
    }

    private WorkbenchSummary.QualityRisk qualityRisk() {
        return new WorkbenchSummary.QualityRisk(
                Arrays.asList(
                        new WorkbenchSummary.DistributionItem("通过", 398, "#16a34a"),
                        new WorkbenchSummary.DistributionItem("失败", 58, "#ef4444"),
                        new WorkbenchSummary.DistributionItem("待复核", 18, "#f97316")
                ),
                Arrays.asList(
                        new WorkbenchSummary.FailureItem("输入用户名", 18, 90),
                        new WorkbenchSummary.FailureItem("登录按钮", 15, 75),
                        new WorkbenchSummary.FailureItem("搜索商品", 8, 40),
                        new WorkbenchSummary.FailureItem("加入购物车", 7, 35),
                        new WorkbenchSummary.FailureItem("支付流程", 5, 25)
                ),
                87.28,
                18
        );
    }
}
