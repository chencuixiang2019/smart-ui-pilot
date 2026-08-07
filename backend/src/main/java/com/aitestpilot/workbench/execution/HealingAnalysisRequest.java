package com.aitestpilot.workbench.execution;

public class HealingAnalysisRequest {

    private String executionTaskId;
    private String failedStepId;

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
}
