package com.aitestpilot.workbench.recording;

import java.util.ArrayList;
import java.util.List;

public class RecordingSession {

    private String id;
    private String recordingMode;
    private String recordingName;
    private String appId;
    private String appName;
    private String envId;
    private String envName;
    private String startUrl;
    private String browserType;
    private CapturePolicy capturePolicy;
    private String status;
    private String statusTone;
    private int stepCount;
    private int testPointCount;
    private String dslScriptId;
    private String dslDraft;
    private String sourceFileName;
    private String rawRecordingDraft;
    private String pytestCode;
    private String aiTaskId;
    private String naturalLanguageScript;
    private String naturalLanguageScriptYaml;
    private String executionMode;
    private String aiApiEndpoint;
    private String aiApiToken;
    private String authProfileId;
    private String authProfileName;
    private int authProfileVersion;
    private String authStatePath;
    private String authSessionStatePath;
    private boolean demoData;
    private boolean scriptConfirmed;
    private String scriptConfirmedAt;
    private String failureReason;
    private String browserLaunchUrl;
    private String codegenLaunchStatus;
    private String codegenLaunchCommand;
    private String codegenLaunchMessage;
    private String codegenOutputPath;
    private String recordingVideoStatus;
    private String recordingVideoPath;
    private String aiExecutionStatus;
    private String aiExecutionCommand;
    private String aiExecutionMessage;
    private String aiExecutionScriptPath;
    private String aiExecutionLogPath;
    private String replayStatus;
    private String replayCommand;
    private String replayMessage;
    private String replayScriptPath;
    private String replayStartedAt;
    private String validationStatus;
    private String validationMessage;
    private String validationLog;
    private String validationExecutedAt;
    private String validationVideoPath;
    private String validationVideoUrl;
    private RecordingValidationScreenshot validationFinalScreenshot;
    private List<RecordingValidationResult> validationResults = new ArrayList<RecordingValidationResult>();
    private String createdAt;
    private String updatedAt;
    private List<RecordingStep> steps = new ArrayList<RecordingStep>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRecordingMode() {
        return recordingMode;
    }

    public void setRecordingMode(String recordingMode) {
        this.recordingMode = recordingMode;
    }

    public String getRecordingName() {
        return recordingName;
    }

    public void setRecordingName(String recordingName) {
        this.recordingName = recordingName;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }

    public String getEnvId() {
        return envId;
    }

    public void setEnvId(String envId) {
        this.envId = envId;
    }

    public String getEnvName() {
        return envName;
    }

    public void setEnvName(String envName) {
        this.envName = envName;
    }

    public String getStartUrl() {
        return startUrl;
    }

    public void setStartUrl(String startUrl) {
        this.startUrl = startUrl;
    }

    public String getBrowserType() {
        return browserType;
    }

    public void setBrowserType(String browserType) {
        this.browserType = browserType;
    }

    public CapturePolicy getCapturePolicy() {
        return capturePolicy;
    }

    public void setCapturePolicy(CapturePolicy capturePolicy) {
        this.capturePolicy = capturePolicy;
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

    public int getStepCount() {
        return stepCount;
    }

    public void setStepCount(int stepCount) {
        this.stepCount = stepCount;
    }

    public int getTestPointCount() {
        return testPointCount;
    }

    public void setTestPointCount(int testPointCount) {
        this.testPointCount = testPointCount;
    }

    public String getDslScriptId() {
        return dslScriptId;
    }

    public void setDslScriptId(String dslScriptId) {
        this.dslScriptId = dslScriptId;
    }

    public String getDslDraft() {
        return dslDraft;
    }

    public void setDslDraft(String dslDraft) {
        this.dslDraft = dslDraft;
    }

    public String getSourceFileName() {
        return sourceFileName;
    }

    public void setSourceFileName(String sourceFileName) {
        this.sourceFileName = sourceFileName;
    }

    public String getRawRecordingDraft() {
        return rawRecordingDraft;
    }

    public void setRawRecordingDraft(String rawRecordingDraft) {
        this.rawRecordingDraft = rawRecordingDraft;
    }

    public String getPytestCode() {
        return pytestCode;
    }

    public void setPytestCode(String pytestCode) {
        this.pytestCode = pytestCode;
    }

    public String getAiTaskId() {
        return aiTaskId;
    }

    public void setAiTaskId(String aiTaskId) {
        this.aiTaskId = aiTaskId;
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

    String rawAiApiToken() {
        return aiApiToken;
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

    String rawAuthStatePath() {
        return authStatePath;
    }

    void setAuthStatePath(String authStatePath) {
        this.authStatePath = authStatePath;
    }

    String rawAuthSessionStatePath() {
        return authSessionStatePath;
    }

    void setAuthSessionStatePath(String authSessionStatePath) {
        this.authSessionStatePath = authSessionStatePath;
    }

    private String maskToken(String value) {
        return value == null || value.trim().isEmpty() ? "" : "******";
    }

    public boolean isDemoData() {
        return demoData;
    }

    public void setDemoData(boolean demoData) {
        this.demoData = demoData;
    }

    public boolean isScriptConfirmed() {
        return scriptConfirmed;
    }

    public void setScriptConfirmed(boolean scriptConfirmed) {
        this.scriptConfirmed = scriptConfirmed;
    }

    public String getScriptConfirmedAt() {
        return scriptConfirmedAt;
    }

    public void setScriptConfirmedAt(String scriptConfirmedAt) {
        this.scriptConfirmedAt = scriptConfirmedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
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

    public String getRecordingVideoStatus() {
        return recordingVideoStatus;
    }

    public void setRecordingVideoStatus(String recordingVideoStatus) {
        this.recordingVideoStatus = recordingVideoStatus;
    }

    public String getRecordingVideoPath() {
        return recordingVideoPath;
    }

    public void setRecordingVideoPath(String recordingVideoPath) {
        this.recordingVideoPath = recordingVideoPath;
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

    public String getReplayStatus() {
        return replayStatus;
    }

    public void setReplayStatus(String replayStatus) {
        this.replayStatus = replayStatus;
    }

    public String getReplayCommand() {
        return replayCommand;
    }

    public void setReplayCommand(String replayCommand) {
        this.replayCommand = replayCommand;
    }

    public String getReplayMessage() {
        return replayMessage;
    }

    public void setReplayMessage(String replayMessage) {
        this.replayMessage = replayMessage;
    }

    public String getReplayScriptPath() {
        return replayScriptPath;
    }

    public void setReplayScriptPath(String replayScriptPath) {
        this.replayScriptPath = replayScriptPath;
    }

    public String getReplayStartedAt() {
        return replayStartedAt;
    }

    public void setReplayStartedAt(String replayStartedAt) {
        this.replayStartedAt = replayStartedAt;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public String getValidationMessage() {
        return validationMessage;
    }

    public void setValidationMessage(String validationMessage) {
        this.validationMessage = validationMessage;
    }

    public String getValidationLog() {
        return validationLog;
    }

    public void setValidationLog(String validationLog) {
        this.validationLog = validationLog;
    }

    public String getValidationExecutedAt() {
        return validationExecutedAt;
    }

    public void setValidationExecutedAt(String validationExecutedAt) {
        this.validationExecutedAt = validationExecutedAt;
    }

    public String getValidationVideoPath() {
        return validationVideoPath;
    }

    public void setValidationVideoPath(String validationVideoPath) {
        this.validationVideoPath = validationVideoPath;
    }

    public String getValidationVideoUrl() {
        return validationVideoUrl;
    }

    public void setValidationVideoUrl(String validationVideoUrl) {
        this.validationVideoUrl = validationVideoUrl;
    }

    public RecordingValidationScreenshot getValidationFinalScreenshot() {
        return validationFinalScreenshot;
    }

    public void setValidationFinalScreenshot(RecordingValidationScreenshot validationFinalScreenshot) {
        this.validationFinalScreenshot = validationFinalScreenshot;
    }

    public List<RecordingValidationResult> getValidationResults() {
        return validationResults;
    }

    public void setValidationResults(List<RecordingValidationResult> validationResults) {
        this.validationResults = validationResults;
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

    public List<RecordingStep> getSteps() {
        return steps;
    }

    public void setSteps(List<RecordingStep> steps) {
        this.steps = steps;
    }
}
