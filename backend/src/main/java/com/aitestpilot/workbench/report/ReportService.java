package com.aitestpilot.workbench.report;

import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private int exportSequence = 1000;

    public ReportOverview overview(String dateRange, String appId, String envId, String scenarioId, String status) {
        return new ReportOverview(
                tabs(),
                metrics(),
                resultDistribution(),
                environmentDistribution(),
                failureTop5(),
                qualityScenarios(),
                filterOptions(),
                dateRangeLabel(dateRange),
                87.28,
                35,
                456
        );
    }

    public ReportOverview overview(String dateRange, String appId, String envId, String scenarioId, String status,
                                   List<String> applicationIds) {
        if (applicationIds == null) return overview(dateRange, appId, envId, scenarioId, status);
        ReportAggregate aggregate = aggregate(applicationIds);
        ReportOverview base = overview(dateRange, appId, envId, scenarioId, status);
        return new ReportOverview(
                base.tabs,
                scopedMetrics(base.metrics, aggregate),
                scopedResultDistribution(base.resultDistribution, aggregate),
                scopedEnvironmentDistribution(base.environmentDistribution, aggregate),
                scopedFailures(base.failureTop5, applicationIds),
                scopedQualityScenarios(base.qualityScenarios, applicationIds),
                base.filterOptions,
                base.dateRangeLabel,
                percentage(aggregate.passedCases, aggregate.totalCases),
                aggregate.totalTasks,
                aggregate.totalCases
        );
    }

    public ReportTrendSummary trends(String dateRange, String appId, String envId, String scenarioId, String status) {
        List<ReportTrendPoint> points = Arrays.asList(
                new ReportTrendPoint("06-12", 58, 49, 9, 84.2),
                new ReportTrendPoint("06-13", 61, 53, 8, 86.9),
                new ReportTrendPoint("06-14", 72, 65, 7, 90.3),
                new ReportTrendPoint("06-15", 80, 72, 8, 90.0),
                new ReportTrendPoint("06-16", 66, 57, 9, 86.4),
                new ReportTrendPoint("06-17", 55, 47, 8, 85.5),
                new ReportTrendPoint("06-18", 64, 55, 9, 85.9)
        );
        return new ReportTrendSummary(points, "近 7 天执行任务 456 条，通过率 87.28%。", 80, 85.9);
    }

    public ReportTrendSummary trends(String dateRange, String appId, String envId, String scenarioId, String status,
                                     List<String> applicationIds) {
        if (applicationIds == null) return trends(dateRange, appId, envId, scenarioId, status);
        ReportAggregate aggregate = aggregate(applicationIds);
        List<ReportTrendPoint> scopedPoints = new ArrayList<ReportTrendPoint>();
        String[] dates = {"06-12", "06-13", "06-14", "06-15", "06-16", "06-17", "06-18"};
        int maxTotal = 0;
        for (int i = 0; i < dates.length; i++) {
            int total = aggregate.trendTotals[i];
            int passed = aggregate.trendPassed[i];
            maxTotal = Math.max(maxTotal, total);
            scopedPoints.add(new ReportTrendPoint(dates[i], total, passed, Math.max(0, total - passed),
                    percentage(passed, total)));
        }
        double latestPassRate = scopedPoints.isEmpty() ? 0 : scopedPoints.get(scopedPoints.size() - 1).passRate;
        return new ReportTrendSummary(scopedPoints,
                "最近 7 天执行任务已按当前应用范围聚合。", maxTotal, latestPassRate);
    }

    public ReportFailureSummary failures(String dateRange, String appId, String envId, String scenarioId, String status) {
        return new ReportFailureSummary(failureTop5(), 58, "元素定位失败");
    }

    public ReportFailureSummary failures(String dateRange, String appId, String envId, String scenarioId,
                                          String status, List<String> applicationIds) {
        if (applicationIds == null) return failures(dateRange, appId, envId, scenarioId, status);
        ReportFailureSummary base = failures(dateRange, appId, envId, scenarioId, status);
        List<ReportFailureItem> items = scopedFailures(base.items, applicationIds);
        return new ReportFailureSummary(items, aggregate(applicationIds).failedCases,
                items.isEmpty() ? "" : items.get(0).failureTypeLabel);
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
                "报告已生成，可下载或发送给项目干系人。",
                now()
        );
    }

    private List<ReportTab> tabs() {
        return Arrays.asList(
                new ReportTab("overview", "测试总览", "查看任务、用例和通过率 KPI"),
                new ReportTab("trend", "趋势分析", "按日期查看任务量、通过率和失败数"),
                new ReportTab("quality", "质量看板", "查看核心业务场景健康度")
        );
    }

    private List<ReportMetric> metrics() {
        return Arrays.asList(
                new ReportMetric("执行任务", "35", "即时 28 / 定时 7", "blue"),
                new ReportMetric("用例数", "456", "覆盖 16 个场景", "cyan"),
                new ReportMetric("通过用例", "398", "通过率稳定", "green"),
                new ReportMetric("失败用例", "58", "元素定位 18 条", "red"),
                new ReportMetric("通过率", "87.28%", "较上周 +1.6%", "orange")
        );
    }

    private List<ReportDistributionItem> resultDistribution() {
        return Arrays.asList(
                new ReportDistributionItem("通过", 398, 87.28, "#16a34a"),
                new ReportDistributionItem("失败", 58, 12.72, "#ef4444"),
                new ReportDistributionItem("待复核", 18, 3.95, "#f97316")
        );
    }

    private List<ReportDistributionItem> environmentDistribution() {
        return Arrays.asList(
                new ReportDistributionItem("test", 28, 80.0, "#2563eb"),
                new ReportDistributionItem("prod", 5, 14.0, "#f97316"),
                new ReportDistributionItem("dev", 2, 6.0, "#16a34a")
        );
    }

    private List<ReportFailureItem> failureTop5() {
        return Arrays.asList(
                new ReportFailureItem("fail_username", "输入用户名", "selector_missing", "元素定位失败", 18, 90,
                        "用户登录场景", "test", "exec_login_regression", "影响登录回归和会员资料场景", "bad"),
                new ReportFailureItem("fail_member_edit", "会员资料编辑", "assertion_changed", "断言变更", 15, 75,
                        "会员资料场景", "staging", "exec_member_profile", "影响 3 条共享断言", "warn"),
                new ReportFailureItem("fail_search_goods", "搜索商品", "data_invalid", "测试数据失效", 8, 40,
                        "搜索场景", "test", "exec_search_goods", "搜索关键字无返回", "warn"),
                new ReportFailureItem("fail_cart", "添加购物车", "wait_timeout", "等待超时", 7, 35,
                        "下单场景", "test", "exec_order_checkout", "购物车按钮异步加载", "warn"),
                new ReportFailureItem("fail_payment", "支付流程", "network_error", "接口异常", 5, 25,
                        "支付确认场景", "prod", "exec_payment_confirm", "支付确认接口偶发 502", "bad")
        );
    }

    private List<ReportQualityScenario> qualityScenarios() {
        return Arrays.asList(
                new ReportQualityScenario("scn_login", "用户登录场景", 91, 92.6, 18, "张三", "健康", "ok", "今天 10:30"),
                new ReportQualityScenario("scn_order", "下单场景", 88, 89.4, 12, "李四", "稳定", "ok", "今天 10:18"),
                new ReportQualityScenario("scn_search", "搜索场景", 72, 81.1, 8, "王五", "需关注", "warn", "今天 10:09"),
                new ReportQualityScenario("scn_payment", "支付确认场景", 64, 76.3, 5, "QA Bot", "高风险", "bad", "昨天 18:22")
        );
    }

    private ReportFilterOptions filterOptions() {
        return new ReportFilterOptions(
                Arrays.asList(new ReportOption("last7days", "近 7 天"), new ReportOption("last30days", "近 30 天"), new ReportOption("today", "今天")),
                Arrays.asList(new ReportOption("app_shop", "电商系统"), new ReportOption("app_member", "会员系统"), new ReportOption("all", "全部应用")),
                Arrays.asList(new ReportOption("all", "全部环境"), new ReportOption("env_test", "test"), new ReportOption("env_staging", "staging"), new ReportOption("env_prod", "prod")),
                Arrays.asList(new ReportOption("all", "全部场景"), new ReportOption("scn_login", "用户登录场景"), new ReportOption("scn_order", "下单场景"), new ReportOption("scn_search", "搜索场景")),
                Arrays.asList(new ReportOption("all", "全部状态"), new ReportOption("success", "通过"), new ReportOption("failed", "失败"), new ReportOption("review", "待复核"))
        );
    }

    private String dateRangeLabel(String dateRange) {
        if ("today".equals(dateRange)) {
            return "今天";
        }
        if ("last30days".equals(dateRange)) {
            return "近 30 天";
        }
        return "2026-06-12 至 2026-06-18";
    }

    private List<ReportMetric> scopedMetrics(List<ReportMetric> base, ReportAggregate aggregate) {
        return Arrays.asList(
                metricWithValue(base.get(0), String.valueOf(aggregate.totalTasks)),
                metricWithValue(base.get(1), String.valueOf(aggregate.totalCases)),
                metricWithValue(base.get(2), String.valueOf(aggregate.passedCases)),
                metricWithValue(base.get(3), String.valueOf(aggregate.failedCases)),
                metricWithValue(base.get(4), formatPercentage(percentage(aggregate.passedCases, aggregate.totalCases)))
        );
    }

    private ReportMetric metricWithValue(ReportMetric source, String value) {
        return new ReportMetric(source.label, value, "\u5f53\u524d\u5e94\u7528\u8303\u56f4", source.tone);
    }

    private List<ReportDistributionItem> scopedResultDistribution(List<ReportDistributionItem> base,
                                                                   ReportAggregate aggregate) {
        return Arrays.asList(
                new ReportDistributionItem(base.get(0).label, aggregate.passedCases,
                        percentage(aggregate.passedCases, aggregate.totalCases), base.get(0).color),
                new ReportDistributionItem(base.get(1).label, aggregate.failedCases,
                        percentage(aggregate.failedCases, aggregate.totalCases), base.get(1).color),
                new ReportDistributionItem(base.get(2).label, aggregate.pendingReview,
                        percentage(aggregate.pendingReview, aggregate.totalCases), base.get(2).color)
        );
    }

    private List<ReportDistributionItem> scopedEnvironmentDistribution(List<ReportDistributionItem> base,
                                                                        ReportAggregate aggregate) {
        int total = aggregate.testTasks + aggregate.prodTasks + aggregate.devTasks;
        return Arrays.asList(
                new ReportDistributionItem(base.get(0).label, aggregate.testTasks,
                        percentage(aggregate.testTasks, total), base.get(0).color),
                new ReportDistributionItem(base.get(1).label, aggregate.prodTasks,
                        percentage(aggregate.prodTasks, total), base.get(1).color),
                new ReportDistributionItem(base.get(2).label, aggregate.devTasks,
                        percentage(aggregate.devTasks, total), base.get(2).color)
        );
    }

    private List<ReportFailureItem> scopedFailures(List<ReportFailureItem> all, List<String> applicationIds) {
        Map<String, String> ownership = new LinkedHashMap<String, String>();
        ownership.put("fail_username", "app_001");
        ownership.put("fail_member_edit", "app_member");
        ownership.put("fail_search_goods", "app_shop");
        ownership.put("fail_cart", "app_shop");
        ownership.put("fail_payment", "app_admin");
        List<ReportFailureItem> result = new ArrayList<ReportFailureItem>();
        for (ReportFailureItem item : all) {
            if (applicationIds.contains(ownership.get(item.id))) result.add(item);
        }
        return result;
    }

    private List<ReportQualityScenario> scopedQualityScenarios(List<ReportQualityScenario> all,
                                                                List<String> applicationIds) {
        Map<String, String> ownership = new LinkedHashMap<String, String>();
        ownership.put("scn_login", "app_001");
        ownership.put("scn_order", "app_shop");
        ownership.put("scn_search", "app_member");
        ownership.put("scn_payment", "app_admin");
        List<ReportQualityScenario> result = new ArrayList<ReportQualityScenario>();
        for (ReportQualityScenario scenario : all) {
            if (applicationIds.contains(ownership.get(scenario.id))) result.add(scenario);
        }
        return result;
    }

    private ReportAggregate aggregate(List<String> applicationIds) {
        ReportAggregate result = new ReportAggregate();
        Map<String, ReportFacts> facts = reportFacts();
        for (String applicationId : applicationIds == null ? Collections.<String>emptyList() : applicationIds) {
            ReportFacts item = facts.get(applicationId);
            if (item != null) result.add(item);
        }
        return result;
    }

    private Map<String, ReportFacts> reportFacts() {
        Map<String, ReportFacts> facts = new LinkedHashMap<String, ReportFacts>();
        facts.put("app_001", new ReportFacts(8, 100, 90, 10, 2, 7, 1, 0,
                new int[]{10, 11, 13, 14, 12, 10, 11}, new int[]{9, 10, 12, 13, 11, 9, 10}));
        facts.put("app_member", new ReportFacts(8, 116, 103, 13, 7, 6, 1, 1,
                new int[]{14, 15, 18, 20, 16, 14, 16}, new int[]{12, 13, 16, 18, 14, 12, 14}));
        facts.put("app_admin", new ReportFacts(7, 80, 60, 20, 4, 5, 1, 1,
                new int[]{12, 12, 14, 16, 13, 11, 13}, new int[]{9, 9, 11, 12, 10, 8, 10}));
        facts.put("app_shop", new ReportFacts(12, 160, 145, 15, 5, 10, 2, 0,
                new int[]{22, 23, 27, 30, 25, 20, 24}, new int[]{19, 21, 26, 29, 22, 18, 21}));
        return facts;
    }

    private double percentage(int part, int total) {
        if (total <= 0) return 0;
        return Math.round(part * 10000.0 / total) / 100.0;
    }

    private String formatPercentage(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f%%", value);
    }

    private static class ReportFacts {
        private final int totalTasks;
        private final int totalCases;
        private final int passedCases;
        private final int failedCases;
        private final int pendingReview;
        private final int testTasks;
        private final int prodTasks;
        private final int devTasks;
        private final int[] trendTotals;
        private final int[] trendPassed;

        private ReportFacts(int totalTasks, int totalCases, int passedCases, int failedCases, int pendingReview,
                            int testTasks, int prodTasks, int devTasks, int[] trendTotals, int[] trendPassed) {
            this.totalTasks = totalTasks;
            this.totalCases = totalCases;
            this.passedCases = passedCases;
            this.failedCases = failedCases;
            this.pendingReview = pendingReview;
            this.testTasks = testTasks;
            this.prodTasks = prodTasks;
            this.devTasks = devTasks;
            this.trendTotals = trendTotals;
            this.trendPassed = trendPassed;
        }
    }

    private static class ReportAggregate {
        private int totalTasks;
        private int totalCases;
        private int passedCases;
        private int failedCases;
        private int pendingReview;
        private int testTasks;
        private int prodTasks;
        private int devTasks;
        private final int[] trendTotals = new int[7];
        private final int[] trendPassed = new int[7];

        private void add(ReportFacts facts) {
            totalTasks += facts.totalTasks;
            totalCases += facts.totalCases;
            passedCases += facts.passedCases;
            failedCases += facts.failedCases;
            pendingReview += facts.pendingReview;
            testTasks += facts.testTasks;
            prodTasks += facts.prodTasks;
            devTasks += facts.devTasks;
            for (int i = 0; i < trendTotals.length; i++) {
                trendTotals[i] += facts.trendTotals[i];
                trendPassed[i] += facts.trendPassed[i];
            }
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }
}
