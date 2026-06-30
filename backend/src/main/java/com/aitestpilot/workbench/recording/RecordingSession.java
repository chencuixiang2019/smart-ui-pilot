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
    private String rawRecordingDraft;
    private String pytestCode;
    private String failureReason;
    private String browserLaunchUrl;
    private String codegenLaunchStatus;
    private String codegenLaunchCommand;
    private String codegenLaunchMessage;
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
