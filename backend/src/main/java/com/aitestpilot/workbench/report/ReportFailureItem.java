package com.aitestpilot.workbench.report;

public class ReportFailureItem {
    public String id;
    public String name;
    public String failureType;
    public String failureTypeLabel;
    public int count;
    public int percentage;
    public String scenarioName;
    public String envName;
    public String executionTaskId;
    public String impact;
    public String statusTone;

    public ReportFailureItem() {
    }

    public ReportFailureItem(String id, String name, String failureType, String failureTypeLabel, int count,
                             int percentage, String scenarioName, String envName, String executionTaskId,
                             String impact, String statusTone) {
        this.id = id;
        this.name = name;
        this.failureType = failureType;
        this.failureTypeLabel = failureTypeLabel;
        this.count = count;
        this.percentage = percentage;
        this.scenarioName = scenarioName;
        this.envName = envName;
        this.executionTaskId = executionTaskId;
        this.impact = impact;
        this.statusTone = statusTone;
    }
}
