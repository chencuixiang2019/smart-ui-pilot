package com.aitestpilot.workbench.report;

import java.util.List;

public class ReportOverview {
    public List<ReportTab> tabs;
    public List<ReportMetric> metrics;
    public List<ReportDistributionItem> resultDistribution;
    public List<ReportDistributionItem> environmentDistribution;
    public List<ReportFailureItem> failureTop5;
    public List<ReportQualityScenario> qualityScenarios;
    public ReportFilterOptions filterOptions;
    public String dateRangeLabel;
    public double passRate;
    public int totalTasks;
    public int totalCases;

    public ReportOverview() {
    }

    public ReportOverview(List<ReportTab> tabs, List<ReportMetric> metrics,
                          List<ReportDistributionItem> resultDistribution,
                          List<ReportDistributionItem> environmentDistribution,
                          List<ReportFailureItem> failureTop5,
                          List<ReportQualityScenario> qualityScenarios,
                          ReportFilterOptions filterOptions, String dateRangeLabel,
                          double passRate, int totalTasks, int totalCases) {
        this.tabs = tabs;
        this.metrics = metrics;
        this.resultDistribution = resultDistribution;
        this.environmentDistribution = environmentDistribution;
        this.failureTop5 = failureTop5;
        this.qualityScenarios = qualityScenarios;
        this.filterOptions = filterOptions;
        this.dateRangeLabel = dateRangeLabel;
        this.passRate = passRate;
        this.totalTasks = totalTasks;
        this.totalCases = totalCases;
    }
}
