package com.aitestpilot.workbench.report;

public class ReportListItem {
    public String reportId;
    public String executionTaskId;
    public String scenarioId;
    public String scenarioName;
    public String scenarioContent;
    public String appId;
    public String appName;
    public String envId;
    public String environmentName;
    public String executor;
    public String status;
    public String statusLabel;
    public String statusTone;
    public String startTime;
    public String endTime;
    public String duration;
    public String operationLabel;

    public ReportListItem() {
    }

    public ReportListItem(String reportId, String executionTaskId, String scenarioId, String scenarioName,
                          String scenarioContent, String appId, String appName, String envId,
                          String environmentName, String executor, String status, String statusLabel,
                          String statusTone, String startTime, String endTime, String duration,
                          String operationLabel) {
        this.reportId = reportId;
        this.executionTaskId = executionTaskId;
        this.scenarioId = scenarioId;
        this.scenarioName = scenarioName;
        this.scenarioContent = scenarioContent;
        this.appId = appId;
        this.appName = appName;
        this.envId = envId;
        this.environmentName = environmentName;
        this.executor = executor;
        this.status = status;
        this.statusLabel = statusLabel;
        this.statusTone = statusTone;
        this.startTime = startTime;
        this.endTime = endTime;
        this.duration = duration;
        this.operationLabel = operationLabel;
    }
}
