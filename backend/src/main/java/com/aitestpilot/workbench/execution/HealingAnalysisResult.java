package com.aitestpilot.workbench.execution;

import java.util.List;

public class HealingAnalysisResult {

    private String healingRecordId;
    private String executionTaskId;
    private String failedStepId;
    private String status;
    private String failureSummary;
    private String screenshot;
    private List<String> suggestions;

    public HealingAnalysisResult() {
    }

    public HealingAnalysisResult(String healingRecordId, String executionTaskId, String failedStepId, String status,
                                 String failureSummary, String screenshot, List<String> suggestions) {
        this.healingRecordId = healingRecordId;
        this.executionTaskId = executionTaskId;
        this.failedStepId = failedStepId;
        this.status = status;
        this.failureSummary = failureSummary;
        this.screenshot = screenshot;
        this.suggestions = suggestions;
    }

    public String getHealingRecordId() {
        return healingRecordId;
    }

    public void setHealingRecordId(String healingRecordId) {
        this.healingRecordId = healingRecordId;
    }

    public String getExecutionTaskId() {
        return executionTaskId;
    }

    public void setExecutionTaskId(String executionTaskId) {
        this.executionTaskId = executionTaskId;
    }

    public String getFailedStepId() {
        return failedStepId;
    }

    public void setFailedStepId(String failedStepId) {
        this.failedStepId = failedStepId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getFailureSummary() {
        return failureSummary;
    }

    public void setFailureSummary(String failureSummary) {
        this.failureSummary = failureSummary;
    }

    public String getScreenshot() {
        return screenshot;
    }

    public void setScreenshot(String screenshot) {
        this.screenshot = screenshot;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(List<String> suggestions) {
        this.suggestions = suggestions;
    }
}
