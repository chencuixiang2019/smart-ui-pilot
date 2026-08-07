package com.aitestpilot.workbench.healing;

import java.util.List;

public class HealingRecord {

    private String id;
    private String healingRecordId;
    private String executionTaskId;
    private String failedStepId;
    private String taskName;
    private String scenarioName;
    private String envName;
    private String failureTime;
    private String failureType;
    private String failureTypeLabel;
    private String failureSummary;
    private String status;
    private String statusTone;
    private String aiReason;
    private int confidence;
    private String impactScope;
    private String oldSelector;
    private String recommendedSelector;
    private String screenshot;
    private String domDiff;
    private List<HealingSuggestion> suggestions;
    private String verifyStatus;
    private String verifyStatusTone;
    private String verifyExecutionTaskId;
    private String createdDslVersion;
    private String appliedSuggestionId;
    private String historySummary;
    private String updatedAt;

    public HealingRecord() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
        this.healingRecordId = id;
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

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }

    public String getScenarioName() {
        return scenarioName;
    }

    public void setScenarioName(String scenarioName) {
        this.scenarioName = scenarioName;
    }

    public String getEnvName() {
        return envName;
    }

    public void setEnvName(String envName) {
        this.envName = envName;
    }

    public String getFailureTime() {
        return failureTime;
    }

    public void setFailureTime(String failureTime) {
        this.failureTime = failureTime;
    }

    public String getFailureType() {
        return failureType;
    }

    public void setFailureType(String failureType) {
        this.failureType = failureType;
    }

    public String getFailureTypeLabel() {
        return failureTypeLabel;
    }

    public void setFailureTypeLabel(String failureTypeLabel) {
        this.failureTypeLabel = failureTypeLabel;
    }

    public String getFailureSummary() {
        return failureSummary;
    }

    public void setFailureSummary(String failureSummary) {
        this.failureSummary = failureSummary;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusTone() {
        return statusTone;
    }

    public void setStatusTone(String statusTone) {
        this.statusTone = statusTone;
    }

    public String getAiReason() {
        return aiReason;
    }

    public void setAiReason(String aiReason) {
        this.aiReason = aiReason;
    }

    public int getConfidence() {
        return confidence;
    }

    public void setConfidence(int confidence) {
        this.confidence = confidence;
    }

    public String getImpactScope() {
        return impactScope;
    }

    public void setImpactScope(String impactScope) {
        this.impactScope = impactScope;
    }

    public String getOldSelector() {
        return oldSelector;
    }

    public void setOldSelector(String oldSelector) {
        this.oldSelector = oldSelector;
    }

    public String getRecommendedSelector() {
        return recommendedSelector;
    }

    public void setRecommendedSelector(String recommendedSelector) {
        this.recommendedSelector = recommendedSelector;
    }

    public String getScreenshot() {
        return screenshot;
    }

    public void setScreenshot(String screenshot) {
        this.screenshot = screenshot;
    }

    public String getDomDiff() {
        return domDiff;
    }

    public void setDomDiff(String domDiff) {
        this.domDiff = domDiff;
    }

    public List<HealingSuggestion> getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(List<HealingSuggestion> suggestions) {
        this.suggestions = suggestions;
    }

    public String getVerifyStatus() {
        return verifyStatus;
    }

    public void setVerifyStatus(String verifyStatus) {
        this.verifyStatus = verifyStatus;
    }

    public String getVerifyStatusTone() {
        return verifyStatusTone;
    }

    public void setVerifyStatusTone(String verifyStatusTone) {
        this.verifyStatusTone = verifyStatusTone;
    }

    public String getVerifyExecutionTaskId() {
        return verifyExecutionTaskId;
    }

    public void setVerifyExecutionTaskId(String verifyExecutionTaskId) {
        this.verifyExecutionTaskId = verifyExecutionTaskId;
    }

    public String getCreatedDslVersion() {
        return createdDslVersion;
    }

    public void setCreatedDslVersion(String createdDslVersion) {
        this.createdDslVersion = createdDslVersion;
    }

    public String getAppliedSuggestionId() {
        return appliedSuggestionId;
    }

    public void setAppliedSuggestionId(String appliedSuggestionId) {
        this.appliedSuggestionId = appliedSuggestionId;
    }

    public String getHistorySummary() {
        return historySummary;
    }

    public void setHistorySummary(String historySummary) {
        this.historySummary = historySummary;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
