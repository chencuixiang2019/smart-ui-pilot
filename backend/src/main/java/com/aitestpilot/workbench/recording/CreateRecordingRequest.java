package com.aitestpilot.workbench.recording;

public class CreateRecordingRequest {

    private String recordingMode;
    private String appId;
    private String envId;
    private String recordingName;
    private String startUrl;
    private String browserType;
    private CapturePolicy capturePolicy;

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

    public String getEnvId() {
        return envId;
    }

    public void setEnvId(String envId) {
        this.envId = envId;
    }

    public String getRecordingName() {
        return recordingName;
    }

    public void setRecordingName(String recordingName) {
        this.recordingName = recordingName;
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
}
