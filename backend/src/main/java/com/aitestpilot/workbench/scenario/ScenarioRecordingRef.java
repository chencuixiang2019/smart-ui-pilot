package com.aitestpilot.workbench.scenario;

public class ScenarioRecordingRef {

    private String id;
    private String name;
    private String recordingMode;
    private String appId;
    private String appName;
    private String envId;
    private String envName;
    private String status;
    private String version;
    private int stepCount;
    private boolean scriptConfirmed;
    private String validationStatus;
    private String updatedAt;

    public ScenarioRecordingRef() {
    }

    public ScenarioRecordingRef(String id, String name, String recordingMode, String appId, String appName,
                                String envId, String envName,
                                String status, String version, int stepCount, boolean scriptConfirmed,
                                String validationStatus, String updatedAt) {
        this.id = id;
        this.name = name;
        this.recordingMode = recordingMode;
        this.appId = appId;
        this.appName = appName;
        this.envId = envId;
        this.envName = envName;
        this.status = status;
        this.version = version;
        this.stepCount = stepCount;
        this.scriptConfirmed = scriptConfirmed;
        this.validationStatus = validationStatus;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRecordingMode() {
        return recordingMode;
    }

    public void setRecordingMode(String recordingMode) {
        this.recordingMode = recordingMode;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public int getStepCount() {
        return stepCount;
    }

    public void setStepCount(int stepCount) {
        this.stepCount = stepCount;
    }

    public boolean isScriptConfirmed() {
        return scriptConfirmed;
    }

    public void setScriptConfirmed(boolean scriptConfirmed) {
        this.scriptConfirmed = scriptConfirmed;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
