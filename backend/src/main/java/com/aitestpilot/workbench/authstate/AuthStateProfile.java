package com.aitestpilot.workbench.authstate;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class AuthStateProfile {

    private String id;
    private String name;
    private String appId;
    private String appName;
    private String envId;
    private String envName;
    private String role;
    private String loginUrl;
    private String validateUrl;
    private String captureMode;
    private String scriptFileName;
    private String successSelector;
    private int timeoutSeconds;
    private String status;
    private String statusTone;
    private int version;
    private boolean stateAvailable;
    private String captureMessage;
    private String createdAt;
    private String updatedAt;
    private String lastValidatedAt;
    @JsonIgnore
    private String statePath;
    @JsonIgnore
    private String sessionStatePath;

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

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getLoginUrl() {
        return loginUrl;
    }

    public void setLoginUrl(String loginUrl) {
        this.loginUrl = loginUrl;
    }

    public String getValidateUrl() {
        return validateUrl;
    }

    public void setValidateUrl(String validateUrl) {
        this.validateUrl = validateUrl;
    }

    public String getCaptureMode() {
        return captureMode;
    }

    public void setCaptureMode(String captureMode) {
        this.captureMode = captureMode;
    }

    public String getScriptFileName() {
        return scriptFileName;
    }

    public void setScriptFileName(String scriptFileName) {
        this.scriptFileName = scriptFileName;
    }

    public String getSuccessSelector() {
        return successSelector;
    }

    public void setSuccessSelector(String successSelector) {
        this.successSelector = successSelector;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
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

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public boolean isStateAvailable() {
        return stateAvailable;
    }

    public void setStateAvailable(boolean stateAvailable) {
        this.stateAvailable = stateAvailable;
    }

    public String getCaptureMessage() {
        return captureMessage;
    }

    public void setCaptureMessage(String captureMessage) {
        this.captureMessage = captureMessage;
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

    public String getLastValidatedAt() {
        return lastValidatedAt;
    }

    public void setLastValidatedAt(String lastValidatedAt) {
        this.lastValidatedAt = lastValidatedAt;
    }

    public String getStatePath() {
        return statePath;
    }

    public void setStatePath(String statePath) {
        this.statePath = statePath;
    }

    public String getSessionStatePath() {
        return sessionStatePath;
    }

    public void setSessionStatePath(String sessionStatePath) {
        this.sessionStatePath = sessionStatePath;
    }
}
