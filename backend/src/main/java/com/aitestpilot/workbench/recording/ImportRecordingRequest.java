package com.aitestpilot.workbench.recording;

public class ImportRecordingRequest {

    private String appId;
    private String envId;
    private String recordingName;
    private String startUrl;
    private String browserType;
    private String sourceFileName;
    private String rawRecordingDraft;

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
}
