package com.aitestpilot.workbench.execution;

import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExecutionService {

    private final Map<String, ExecutionTask> tasks = new LinkedHashMap<String, ExecutionTask>();
    private int sequence = 100;
    private int healingSequence = 100;

    public ExecutionService() {
        seed();
    }

    public synchronized ExecutionCenterSummary summary() {
        List<ExecutionTask> list = tasks();
        return new ExecutionCenterSummary(
                tabs(),
                metrics(),
                list,
                tasks.containsKey("exec_login_regression") ? copyTask(tasks.get("exec_login_regression")) : (list.isEmpty() ? null : list.get(0)),
                appOptions(),
                environmentOptions(),
                scenarioOptions(),
                executorOptions()
        );
    }

    public synchronized List<ExecutionTask> tasks() {
        List<ExecutionTask> result = new ArrayList<ExecutionTask>();
        for (ExecutionTask task : tasks.values()) {
            result.add(copyTask(task));
        }
        return result;
    }

    public synchronized ExecutionTask get(String id) {
        return copyTask(task(id));
    }

    public synchronized List<ExecutionLog> logs(String id) {
        return new ArrayList<ExecutionLog>(task(id).getLogs());
    }

    public synchronized ExecutionTask completeScenarioRun(String id, String status, List<ExecutionStep> steps,
                                                          List<ExecutionLog> logs, String screenshot,
                                                          String videoPath, String failureReason) {
        ExecutionTask task = task(id);
        List<ExecutionStep> safeSteps = steps == null ? new ArrayList<ExecutionStep>() : new ArrayList<ExecutionStep>(steps);
        List<ExecutionLog> safeLogs = logs == null ? new ArrayList<ExecutionLog>() : new ArrayList<ExecutionLog>(logs);
        applyStatus(task, "failed".equals(status) ? "failed" : "success", "failed".equals(status) ? progressFromSteps(safeSteps) : 100);
        task.setEndTime(now());
        task.setDuration("0m " + Math.max(1, safeSteps.size()) + "s");
        task.setCurrentStepIndex(safeSteps.size());
        task.setTotalSteps(safeSteps.size());
        task.setCurrentStepName(safeSteps.isEmpty() ? "场景执行完成" : safeSteps.get(safeSteps.size() - 1).getName());
        task.setPassRate(passRate(safeSteps));
        task.setFailureReason(defaultText(failureReason, ""));
        task.setScreenshot(defaultText(screenshot, task.getScreenshot()));
        task.setVideoPath(defaultText(videoPath, task.getVideoPath()));
        task.setVideoUrl(isBlank(task.getVideoPath()) ? "" : "/artifacts/" + task.getVideoPath());
        task.setReportId("report_" + id);
        task.setSteps(safeSteps);
        task.setLogs(safeLogs);
        return copyTask(task);
    }

    public synchronized ExecutionTask create(ExecutionTaskRequest request) {
        validateCreateRequest(request);
        String id = "exec_" + (++sequence);
        ExecutionTask task = baseTask(id, request.getName(), defaultText(request.getTaskType(), "immediate"),
                defaultText(request.getAppId(), "app_shop"), defaultText(request.getScenarioId(), "scn_login_smoke"),
                defaultText(request.getEnvId(), "env_test"), defaultText(request.getDatasetId(), "dataset_login"),
                defaultText(request.getExecutor(), "QA Lead"), defaultText(request.getBrowser(), "chromium"));
        task.setRetryCount(request.getRetryCount());
        task.setNotifyOnFailure(request.isNotifyOnFailure());
        task.setScheduleCron(defaultText(request.getScheduleCron(), ""));
        applyStatus(task, "pending", 0);
        task.setStartTime(now());
        task.setCurrentStepIndex(0);
        task.setCurrentStepName("等待 Worker 接收任务");
        task.setSteps(defaultSteps(false));
        task.setLogs(Arrays.asList(new ExecutionLog(clock(), "info", "执行任务已创建，等待 Worker 接收。")));
        tasks.put(id, task);
        return copyTask(task);
    }

    public synchronized ExecutionActionResult cancel(String id, ExecutionActionRequest request) {
        ExecutionTask task = task(id);
        applyStatus(task, "canceled", task.getProgress());
        task.setEndTime(now());
        task.setCurrentStepName("用户取消任务");
        task.setLogs(new ArrayList<ExecutionLog>(task.getLogs()));
        task.getLogs().add(new ExecutionLog(clock(), "warn", "任务已取消：" + defaultText(request == null ? null : request.getReason(), "人工取消")));
        return new ExecutionActionResult(id, task.getStatus(), task.getStatusLabel(), "执行任务已取消。", task.getProgress());
    }

    public synchronized ExecutionTask rerun(String id, ExecutionActionRequest request) {
        ExecutionTask source = task(id);
        String newId = "exec_" + (++sequence);
        ExecutionTask rerun = copyTask(source);
        rerun.setId(newId);
        rerun.setName(source.getName() + " - 重跑");
        rerun.setEnvId(defaultText(request == null ? null : request.getEnvId(), source.getEnvId()));
        rerun.setEnvironmentName(labelOf(environmentOptions(), rerun.getEnvId()));
        rerun.setExecutor(defaultText(request == null ? null : request.getExecutor(), source.getExecutor()));
        applyStatus(rerun, "running", 5);
        rerun.setStartTime(now());
        rerun.setEndTime("");
        rerun.setDuration("0m 10s");
        rerun.setCurrentStepIndex(1);
        rerun.setCurrentStepName("打开起始页面");
        rerun.setFailureReason("");
        rerun.setSteps(defaultSteps(false));
        rerun.setLogs(new ArrayList<ExecutionLog>());
        rerun.getLogs().add(new ExecutionLog(clock(), "info", "重跑任务已创建。"));
        rerun.getLogs().add(new ExecutionLog(clock(), "info", "Worker 已接收任务，开始回放场景。"));
        tasks.put(newId, rerun);
        return copyTask(rerun);
    }

    public synchronized HealingAnalysisResult analyze(HealingAnalysisRequest request) {
        String taskId = defaultText(request == null ? null : request.getExecutionTaskId(), "exec_search_goods");
        ExecutionTask task = task(taskId);
        String failedStepId = defaultText(request == null ? null : request.getFailedStepId(), failedStepId(task));
        return new HealingAnalysisResult(
                "heal_" + (++healingSequence),
                taskId,
                failedStepId,
                "analyzed",
                "搜索结果断言失败：页面返回空列表，疑似 selector 或测试数据失效。",
                task.getScreenshot(),
                Arrays.asList(
                        "重新采集搜索结果列表 selector，并更新 DSL 断言节点。",
                        "切换到稳定测试数据集 dataset_search_core 后重跑。",
                        "保留失败截图与 DOM 快照，进入 AI 自愈页面生成修复版本。"
                )
        );
    }

    private void seed() {
        ExecutionTask login = baseTask("exec_login_regression", "登录回归测试", "immediate", "app_shop",
                "scn_login_smoke", "env_test", "dataset_login", "张三", "chromium");
        applyStatus(login, "running", 42);
        login.setStartTime("10:30");
        login.setDuration("2m 36s");
        login.setCurrentStepIndex(8);
        login.setTotalSteps(18);
        login.setCurrentStepName("输入用户名 admin");
        login.setPassRate("-");
        login.setScreenshot("login-page");
        login.setSteps(defaultSteps(false));
        login.setLogs(Arrays.asList(
                new ExecutionLog("10:30:15", "info", "开始执行任务 登录回归测试"),
                new ExecutionLog("10:30:16", "info", "打开页面 https://test.shop.com/login"),
                new ExecutionLog("10:30:18", "info", "输入用户名 admin"),
                new ExecutionLog("10:30:19", "info", "等待密码输入框可见")
        ));
        tasks.put(login.getId(), login);

        ExecutionTask order = baseTask("exec_order_checkout", "下单流程测试", "history", "app_shop",
                "scn_order_checkout", "env_test", "dataset_order", "李四", "chromium");
        applyStatus(order, "success", 100);
        order.setStartTime("10:10");
        order.setEndTime("10:18");
        order.setDuration("8m 02s");
        order.setCurrentStepIndex(24);
        order.setTotalSteps(24);
        order.setCurrentStepName("生成报告");
        order.setPassRate("100%");
        order.setReportId("report_order_checkout");
        order.setScreenshot("order-success");
        order.setSteps(defaultSteps(false));
        order.setLogs(Arrays.asList(
                new ExecutionLog("10:10:00", "info", "开始执行任务 下单流程测试"),
                new ExecutionLog("10:18:02", "info", "全部步骤通过，报告已生成。")
        ));
        tasks.put(order.getId(), order);

        ExecutionTask search = baseTask("exec_search_goods", "搜索商品测试", "immediate", "app_shop",
                "scn_search_goods", "env_test", "dataset_search", "王五", "chromium");
        applyStatus(search, "failed", 68);
        search.setStartTime("10:05");
        search.setEndTime("10:09");
        search.setDuration("4m 18s");
        search.setCurrentStepIndex(11);
        search.setTotalSteps(16);
        search.setCurrentStepName("断言搜索结果列表");
        search.setPassRate("68%");
        search.setFailureReason("搜索结果断言失败：.sku-list 未出现");
        search.setScreenshot("search-failure");
        search.setSteps(defaultSteps(true));
        search.setLogs(Arrays.asList(
                new ExecutionLog("10:05:00", "info", "开始执行任务 搜索商品测试"),
                new ExecutionLog("10:08:55", "info", "输入搜索关键词 iPhone"),
                new ExecutionLog("10:09:18", "error", "搜索结果断言失败，已保存截图和 DOM 快照。")
        ));
        tasks.put(search.getId(), search);

        ExecutionTask daily = baseTask("exec_daily_regression", "核心链路每日回归", "scheduled", "app_shop",
                "scn_order_checkout", "env_test", "dataset_regression", "QA Bot", "chromium");
        applyStatus(daily, "pending", 0);
        daily.setScheduleCron("0 0 9 * * ?");
        daily.setStartTime("明日 09:00");
        daily.setCurrentStepIndex(0);
        daily.setTotalSteps(24);
        daily.setCurrentStepName("等待调度触发");
        daily.setPassRate("-");
        daily.setScreenshot("schedule-waiting");
        daily.setSteps(defaultSteps(false));
        daily.setLogs(Arrays.asList(new ExecutionLog("09:00:00", "info", "定时任务已排队，等待触发。")));
        tasks.put(daily.getId(), daily);
    }

    private ExecutionTask baseTask(String id, String name, String taskType, String appId, String scenarioId,
                                   String envId, String datasetId, String executor, String browser) {
        ExecutionTask task = new ExecutionTask();
        task.setId(id);
        task.setName(name);
        task.setTaskType(taskType);
        task.setAppId(appId);
        task.setAppName(labelOf(appOptions(), appId));
        task.setScenarioId(scenarioId);
        task.setScenarioName(labelOf(scenarioOptions(), scenarioId));
        task.setEnvId(envId);
        task.setEnvironmentName(labelOf(environmentOptions(), envId));
        task.setDatasetId(datasetId);
        task.setExecutor(executor);
        task.setBrowser(browser);
        task.setRetryCount(1);
        task.setNotifyOnFailure(true);
        task.setScheduleCron("");
        task.setEndTime("");
        task.setReportId("");
        task.setFailureReason("");
        task.setTotalSteps(18);
        return task;
    }

    private List<ExecutionStep> defaultSteps(boolean failed) {
        return Arrays.asList(
                new ExecutionStep("step_open", 1, "打开页面", "page.goto(startUrl)", "passed", "ok", "1.2s", "login-page", "dom_open", ""),
                new ExecutionStep("step_account", 2, "输入用户名", "locator('#username').fill(account.username)", "passed", "ok", "0.5s", "login-user", "dom_account", ""),
                new ExecutionStep("step_password", 3, "输入密码", "locator('#password').fill(account.password)", "passed", "ok", "0.4s", "login-password", "dom_password", ""),
                new ExecutionStep("step_submit", 4, "点击登录", "locator('#loginBtn').click()", failed ? "passed" : "running", failed ? "ok" : "run", "1.0s", "login-submit", "dom_submit", ""),
                new ExecutionStep("step_search_assert", 5, "断言搜索结果", "expect(locator('.sku-list')).toBeVisible()", failed ? "failed" : "pending", failed ? "bad" : "gray", failed ? "30.0s" : "-", "search-failure", "dom_failure", failed ? "搜索结果断言失败：.sku-list 未出现" : "")
        );
    }

    private List<ExecutionTab> tabs() {
        return Arrays.asList(
                new ExecutionTab("immediate", "即时任务", "手动创建并立即进入 Worker 队列的任务"),
                new ExecutionTab("scheduled", "定时任务", "按 Cron 或固定时间触发的回归任务"),
                new ExecutionTab("history", "执行历史", "近 30 天已完成、失败或取消的任务")
        );
    }

    private List<ExecutionMetric> metrics() {
        int running = 0;
        int done = 0;
        int failed = 0;
        for (ExecutionTask task : tasks.values()) {
            if ("running".equals(task.getStatus())) {
                running++;
            }
            if ("success".equals(task.getStatus())) {
                done++;
            }
            if ("failed".equals(task.getStatus())) {
                failed++;
            }
        }
        int completed = done + failed;
        String passRate = completed == 0 ? "0%" : Math.round(done * 1000.0 / completed) / 10.0 + "%";
        return Arrays.asList(
                new ExecutionMetric("运行中", String.valueOf(running), "平均耗时 6m 12s", "blue"),
                new ExecutionMetric("已完成", String.valueOf(done), "今日完成任务", "green"),
                new ExecutionMetric("失败", String.valueOf(failed), "待处理失败入口", "red"),
                new ExecutionMetric("通过率", passRate, "按今日完成任务计算", "cyan")
        );
    }

    private List<ExecutionOption> appOptions() {
        return Arrays.asList(
                new ExecutionOption("app_shop", "电商系统"),
                new ExecutionOption("app_member", "会员系统"),
                new ExecutionOption("app_admin", "后台系统")
        );
    }

    private List<ExecutionOption> environmentOptions() {
        return Arrays.asList(
                new ExecutionOption("env_test", "test"),
                new ExecutionOption("env_staging", "staging"),
                new ExecutionOption("env_prod", "prod")
        );
    }

    private List<ExecutionOption> scenarioOptions() {
        return Arrays.asList(
                new ExecutionOption("scn_login_smoke", "用户登录场景"),
                new ExecutionOption("scn_order_checkout", "下单场景"),
                new ExecutionOption("scn_search_goods", "搜索场景"),
                new ExecutionOption("scn_member_profile", "会员资料场景")
        );
    }

    private List<ExecutionOption> executorOptions() {
        return Arrays.asList(
                new ExecutionOption("张三", "张三"),
                new ExecutionOption("李四", "李四"),
                new ExecutionOption("王五", "王五"),
                new ExecutionOption("赵六", "赵六"),
                new ExecutionOption("QA Bot", "QA Bot")
        );
    }

    private void applyStatus(ExecutionTask task, String status, int progress) {
        task.setStatus(status);
        task.setStatusLabel(statusLabel(status));
        task.setStatusTone(statusTone(status));
        task.setProgress(progress);
    }

    private String statusLabel(String status) {
        if ("pending".equals(status)) {
            return "待执行";
        }
        if ("running".equals(status)) {
            return "运行中";
        }
        if ("success".equals(status)) {
            return "已完成";
        }
        if ("failed".equals(status)) {
            return "失败";
        }
        if ("canceled".equals(status)) {
            return "已取消";
        }
        return status;
    }

    private String statusTone(String status) {
        if ("running".equals(status)) {
            return "run";
        }
        if ("success".equals(status)) {
            return "ok";
        }
        if ("failed".equals(status)) {
            return "bad";
        }
        if ("pending".equals(status)) {
            return "warn";
        }
        if ("canceled".equals(status)) {
            return "gray";
        }
        return "gray";
    }

    private ExecutionTask task(String id) {
        ExecutionTask task = tasks.get(id);
        if (task == null) {
            throw new IllegalArgumentException("Execution task not found: " + id);
        }
        return task;
    }

    private ExecutionTask copyTask(ExecutionTask source) {
        ExecutionTask copy = new ExecutionTask();
        copy.setId(source.getId());
        copy.setName(source.getName());
        copy.setTaskType(source.getTaskType());
        copy.setAppId(source.getAppId());
        copy.setAppName(source.getAppName());
        copy.setScenarioId(source.getScenarioId());
        copy.setScenarioName(source.getScenarioName());
        copy.setEnvId(source.getEnvId());
        copy.setEnvironmentName(source.getEnvironmentName());
        copy.setDatasetId(source.getDatasetId());
        copy.setExecutor(source.getExecutor());
        copy.setBrowser(source.getBrowser());
        copy.setRetryCount(source.getRetryCount());
        copy.setNotifyOnFailure(source.isNotifyOnFailure());
        copy.setScheduleCron(source.getScheduleCron());
        copy.setStatus(source.getStatus());
        copy.setStatusLabel(source.getStatusLabel());
        copy.setStatusTone(source.getStatusTone());
        copy.setStartTime(source.getStartTime());
        copy.setEndTime(source.getEndTime());
        copy.setDuration(source.getDuration());
        copy.setProgress(source.getProgress());
        copy.setCurrentStepIndex(source.getCurrentStepIndex());
        copy.setTotalSteps(source.getTotalSteps());
        copy.setCurrentStepName(source.getCurrentStepName());
        copy.setPassRate(source.getPassRate());
        copy.setReportId(source.getReportId());
        copy.setFailureReason(source.getFailureReason());
        copy.setScreenshot(source.getScreenshot());
        copy.setVideoPath(source.getVideoPath());
        copy.setVideoUrl(source.getVideoUrl());
        copy.setSteps(new ArrayList<ExecutionStep>(source.getSteps()));
        copy.setLogs(new ArrayList<ExecutionLog>(source.getLogs()));
        return copy;
    }

    private void validateCreateRequest(ExecutionTaskRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("execution task request is required");
        }
        if (isBlank(request.getName())) {
            throw new IllegalArgumentException("name is required");
        }
    }

    private String failedStepId(ExecutionTask task) {
        for (ExecutionStep step : task.getSteps()) {
            if ("failed".equals(step.getStatus())) {
                return step.getId();
            }
        }
        return task.getSteps().isEmpty() ? "" : task.getSteps().get(task.getSteps().size() - 1).getId();
    }

    private int progressFromSteps(List<ExecutionStep> steps) {
        if (steps == null || steps.isEmpty()) {
            return 0;
        }
        int completed = 0;
        for (ExecutionStep step : steps) {
            if (step != null && !"pending".equals(step.getStatus()) && !"queued".equals(step.getStatus())) {
                completed++;
            }
        }
        return Math.max(1, Math.min(100, Math.round(completed * 100.0f / steps.size())));
    }

    private String passRate(List<ExecutionStep> steps) {
        if (steps == null || steps.isEmpty()) {
            return "-";
        }
        int passed = 0;
        for (ExecutionStep step : steps) {
            if (step != null && "passed".equals(step.getStatus())) {
                passed++;
            }
        }
        return Math.round(passed * 1000.0 / steps.size()) / 10.0 + "%";
    }

    private String labelOf(List<ExecutionOption> options, String value) {
        for (ExecutionOption option : options) {
            if (option.getValue().equals(value)) {
                return option.getLabel();
            }
        }
        return value;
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

    private String clock() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date());
    }
}
