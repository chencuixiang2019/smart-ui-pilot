package com.aitestpilot.workbench.recording;

import java.util.ArrayList;
import java.util.List;

public class AiRecordingTask {

    private String aiTaskId;
    private String recordingId;
    private String appId;
    private String envId;
    private String businessGoal;
    private String startUrl;
    private String authProfileId;
    private String authProfileName;
    private int authProfileVersion;
    private String naturalLanguageScript;
    private String naturalLanguageScriptYaml;
    private String executionMode;
    private String aiApiEndpoint;
    private String aiApiToken;
    private String browserLaunchUrl;
    private String codegenLaunchStatus;
    private String codegenLaunchCommand;
    private String codegenLaunchMessage;
    private String codegenOutputPath;
    private String aiExecutionStatus;
    private String aiExecutionCommand;
    private String aiExecutionMessage;
    private String aiExecutionScriptPath;
    private String aiExecutionLogPath;
    private List<String> allowScope = new ArrayList<String>();
    private List<String> deniedActions = new ArrayList<String>();
    private String accountStrategy;
    private String outputFormat;
    private int minConfidence;
    private String status;
    private int elementCount;
    private int testPointCount;
    private String reviewStatus;
    private String dslScriptId;
    private String dryRunStatus;
    private String scriptReviewStatus;
    private String publishStatus;
    private String formatType;
    private String createdAt;
    private String updatedAt;
    private List<AiRecordingElement> elements = new ArrayList<AiRecordingElement>();

    public String getAiTaskId() {
        return aiTaskId;
    }

    public void setAiTaskId(String aiTaskId) {
        this.aiTaskId = aiTaskId;
    }

    public String getRecordingId() {
        return recordingId;
    }

    public void setRecordingId(String recordingId) {
        this.recordingId = recordingId;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getEnvId() {
        return envId;
    }

    public void setEnvId(String envId) {
        this.envId = envId;
    }

    public String getBusinessGoal() {
        return businessGoal;
    }

    public void setBusinessGoal(String businessGoal) {
        this.businessGoal = businessGoal;
    }

    public String getStartUrl() {
        return startUrl;
    }

    public void setStartUrl(String startUrl) {
        this.startUrl = startUrl;
    }

    public String getAuthProfileId() {
        return authProfileId;
    }

    public void setAuthProfileId(String authProfileId) {
        this.authProfileId = authProfileId;
    }

    public String getAuthProfileName() {
        return authProfileName;
    }

    public void setAuthProfileName(String authProfileName) {
        this.authProfileName = authProfileName;
    }

    public int getAuthProfileVersion() {
        return authProfileVersion;
    }

    public void setAuthProfileVersion(int authProfileVersion) {
        this.authProfileVersion = authProfileVersion;
    }

    public String getNaturalLanguageScript() {
        return naturalLanguageScript;
    }

    public void setNaturalLanguageScript(String naturalLanguageScript) {
        this.naturalLanguageScript = naturalLanguageScript;
    }

    public String getNaturalLanguageScriptYaml() {
        return naturalLanguageScriptYaml;
    }

    public void setNaturalLanguageScriptYaml(String naturalLanguageScriptYaml) {
        this.naturalLanguageScriptYaml = naturalLanguageScriptYaml;
    }

    public String getExecutionMode() {
        return executionMode;
    }

    public void setExecutionMode(String executionMode) {
        this.executionMode = executionMode;
    }

    public String getAiApiEndpoint() {
        return aiApiEndpoint;
    }

    public void setAiApiEndpoint(String aiApiEndpoint) {
        this.aiApiEndpoint = aiApiEndpoint;
    }

    public String getAiApiToken() {
        return maskToken(aiApiToken);
    }

    public void setAiApiToken(String aiApiToken) {
        this.aiApiToken = aiApiToken;
    }

    public String getBrowserLaunchUrl() {
        return browserLaunchUrl;
    }

    public void setBrowserLaunchUrl(String browserLaunchUrl) {
        this.browserLaunchUrl = browserLaunchUrl;
    }

    public String getCodegenLaunchStatus() {
        return codegenLaunchStatus;
    }

    public void setCodegenLaunchStatus(String codegenLaunchStatus) {
        this.codegenLaunchStatus = codegenLaunchStatus;
    }

    public String getCodegenLaunchCommand() {
        return codegenLaunchCommand;
    }

    public void setCodegenLaunchCommand(String codegenLaunchCommand) {
        this.codegenLaunchCommand = codegenLaunchCommand;
    }

    public String getCodegenLaunchMessage() {
        return codegenLaunchMessage;
    }

    public void setCodegenLaunchMessage(String codegenLaunchMessage) {
        this.codegenLaunchMessage = codegenLaunchMessage;
    }

    public String getCodegenOutputPath() {
        return codegenOutputPath;
    }

    public void setCodegenOutputPath(String codegenOutputPath) {
        this.codegenOutputPath = codegenOutputPath;
    }

    public String getAiExecutionStatus() {
        return aiExecutionStatus;
    }

    public void setAiExecutionStatus(String aiExecutionStatus) {
        this.aiExecutionStatus = aiExecutionStatus;
    }

    public String getAiExecutionCommand() {
        return aiExecutionCommand;
    }

    public void setAiExecutionCommand(String aiExecutionCommand) {
        this.aiExecutionCommand = aiExecutionCommand;
    }

    public String getAiExecutionMessage() {
        return aiExecutionMessage;
    }

    public void setAiExecutionMessage(String aiExecutionMessage) {
        this.aiExecutionMessage = aiExecutionMessage;
    }

    public String getAiExecutionScriptPath() {
        return aiExecutionScriptPath;
    }

    public void setAiExecutionScriptPath(String aiExecutionScriptPath) {
        this.aiExecutionScriptPath = aiExecutionScriptPath;
    }

    public String getAiExecutionLogPath() {
        return aiExecutionLogPath;
    }

    public void setAiExecutionLogPath(String aiExecutionLogPath) {
        this.aiExecutionLogPath = aiExecutionLogPath;
    }

    private String maskToken(String value) {
        return value == null || value.trim().isEmpty() ? "" : "******";
    }

    public List<String> getAllowScope() {
        return allowScope;
    }

    public void setAllowScope(List<String> allowScope) {
        this.allowScope = allowScope;
    }

    public List<String> getDeniedActions() {
        return deniedActions;
    }

    public void setDeniedActions(List<String> deniedActions) {
        this.deniedActions = deniedActions;
    }

    public String getAccountStrategy() {
        return accountStrategy;
    }

    public void setAccountStrategy(String accountStrategy) {
        this.accountStrategy = accountStrategy;
    }

    public String getOutputFormat() {
        return outputFormat;
    }

    public void setOutputFormat(String outputFormat) {
        this.outputFormat = outputFormat;
    }

    public int getMinConfidence() {
        return minConfidence;
    }

    public void setMinConfidence(int minConfidence) {
        this.minConfidence = minConfidence;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getElementCount() {
        return elementCount;
    }

    public void setElementCount(int elementCount) {
        this.elementCount = elementCount;
    }

    public int getTestPointCount() {
        return testPointCount;
    }

    public void setTestPointCount(int testPointCount) {
        this.testPointCount = testPointCount;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getDslScriptId() {
        return dslScriptId;
    }

    public void setDslScriptId(String dslScriptId) {
        this.dslScriptId = dslScriptId;
    }

    public String getDryRunStatus() {
        return dryRunStatus;
    }

    public void setDryRunStatus(String dryRunStatus) {
        this.dryRunStatus = dryRunStatus;
    }

    public String getScriptReviewStatus() {
        return scriptReviewStatus;
    }

    public void setScriptReviewStatus(String scriptReviewStatus) {
        this.scriptReviewStatus = scriptReviewStatus;
    }

    public String getPublishStatus() {
        return publishStatus;
    }

    public void setPublishStatus(String publishStatus) {
        this.publishStatus = publishStatus;
    }

    public String getFormatType() {
        return formatType;
    }

    public void setFormatType(String formatType) {
        this.formatType = formatType;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<AiRecordingElement> getElements() {
        return elements;
    }

    public void setElements(List<AiRecordingElement> elements) {
        this.elements = elements;
    }
}
