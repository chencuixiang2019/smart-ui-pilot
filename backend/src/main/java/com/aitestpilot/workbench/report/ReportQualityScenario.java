package com.aitestpilot.workbench.report;

public class ReportQualityScenario {
    public String id;
    public String name;
    public int healthScore;
    public double passRate;
    public int failedCount;
    public String owner;
    public String status;
    public String statusTone;
    public String lastRunTime;
    public String executionTaskId;
    public String reportId;

    public ReportQualityScenario() {
    }

    public ReportQualityScenario(String id, String name, int healthScore, double passRate, int failedCount,
                                 String owner, String status, String statusTone, String lastRunTime) {
        this(id, name, healthScore, passRate, failedCount, owner, status, statusTone, lastRunTime, "");
    }

    public ReportQualityScenario(String id, String name, int healthScore, double passRate, int failedCount,
                                 String owner, String status, String statusTone, String lastRunTime,
                                 String executionTaskId) {
        this(id, name, healthScore, passRate, failedCount, owner, status, statusTone, lastRunTime,
                executionTaskId, "");
    }

    public ReportQualityScenario(String id, String name, int healthScore, int passRate, int failedCount,
                                 String owner, String status, String statusTone, String lastRunTime,
                                 String executionTaskId, String reportId) {
        this(id, name, healthScore, (double) passRate, failedCount, owner, status, statusTone, lastRunTime,
                executionTaskId, reportId);
    }

    public ReportQualityScenario(String id, String name, int healthScore, double passRate, int failedCount,
                                 String owner, String status, String statusTone, String lastRunTime,
                                 String executionTaskId, String reportId) {
        this.id = id;
        this.name = name;
        this.healthScore = healthScore;
        this.passRate = passRate;
        this.failedCount = failedCount;
        this.owner = owner;
        this.status = status;
        this.statusTone = statusTone;
        this.lastRunTime = lastRunTime;
        this.executionTaskId = executionTaskId;
        this.reportId = reportId;
    }
}
