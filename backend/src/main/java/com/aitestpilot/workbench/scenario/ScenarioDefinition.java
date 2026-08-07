package com.aitestpilot.workbench.scenario;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ScenarioDefinition {

    private String id;
    private String name;
    private String description;
    private String moduleId = "automation";
    private String appId;
    private String envId;
    private String authProfileId;
    private String authProfileName;
    private int authProfileVersion;
    private String authPreconditionStatus;
    private String authPreconditionMessage;
    private String owner;
    private String status;
    private String statusTone;
    private String currentVersion;
    private String createdAt;
    private String updatedAt;
    private String validationStatus;
    private String validationSummary;
    private List<String> validationErrors = new ArrayList<String>();
    private String publishStatus;
    private String runStatus;
    private String executionTaskId;
    private String executionCenterPath;
    private String lastRunEnvId;
    private String lastRunDatasetId;
    private int viewportX;
    private int viewportY;
    private double viewportZoom = 1.0d;
    private int defaultTimeoutMs = 30000;
    private String failureStrategy = "stop";
    private boolean retryOnFailure;
    private boolean debugLogging;
    private Map<String, String> initialVariables = new LinkedHashMap<String, String>();
    private boolean recordVideo = true;
    private boolean captureFinalScreenshot = true;
    private List<ScenarioNode> nodes = new ArrayList<ScenarioNode>();
    private List<ScenarioEdge> edges = new ArrayList<ScenarioEdge>();
    private List<ScenarioRunLog> runLogs = new ArrayList<ScenarioRunLog>();
    private List<ScenarioVersion> versions = new ArrayList<ScenarioVersion>();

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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getModuleId() {
        return moduleId;
    }

    public void setModuleId(String moduleId) {
        this.moduleId = moduleId;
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

    public String getAuthPreconditionStatus() {
        return authPreconditionStatus;
    }

    public void setAuthPreconditionStatus(String authPreconditionStatus) {
        this.authPreconditionStatus = authPreconditionStatus;
    }

    public String getAuthPreconditionMessage() {
        return authPreconditionMessage;
    }

    public void setAuthPreconditionMessage(String authPreconditionMessage) {
        this.authPreconditionMessage = authPreconditionMessage;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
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

    public String getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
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

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public String getValidationSummary() {
        return validationSummary;
    }

    public void setValidationSummary(String validationSummary) {
        this.validationSummary = validationSummary;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }

    public void setValidationErrors(List<String> validationErrors) {
        this.validationErrors = validationErrors;
    }

    public String getPublishStatus() {
        return publishStatus;
    }

    public void setPublishStatus(String publishStatus) {
        this.publishStatus = publishStatus;
    }

    public String getRunStatus() {
        return runStatus;
    }

    public void setRunStatus(String runStatus) {
        this.runStatus = runStatus;
    }

    public String getExecutionTaskId() {
        return executionTaskId;
    }

    public void setExecutionTaskId(String executionTaskId) {
        this.executionTaskId = executionTaskId;
    }

    public String getExecutionCenterPath() {
        return executionCenterPath;
    }

    public void setExecutionCenterPath(String executionCenterPath) {
        this.executionCenterPath = executionCenterPath;
    }

    public String getLastRunEnvId() {
        return lastRunEnvId;
    }

    public void setLastRunEnvId(String lastRunEnvId) {
        this.lastRunEnvId = lastRunEnvId;
    }

    public String getLastRunDatasetId() {
        return lastRunDatasetId;
    }

    public void setLastRunDatasetId(String lastRunDatasetId) {
        this.lastRunDatasetId = lastRunDatasetId;
    }

    public int getViewportX() {
        return viewportX;
    }

    public void setViewportX(int viewportX) {
        this.viewportX = viewportX;
    }

    public int getViewportY() {
        return viewportY;
    }

    public void setViewportY(int viewportY) {
        this.viewportY = viewportY;
    }

    public double getViewportZoom() {
        return viewportZoom;
    }

    public void setViewportZoom(double viewportZoom) {
        this.viewportZoom = viewportZoom;
    }

    public int getDefaultTimeoutMs() {
        return defaultTimeoutMs;
    }

    public void setDefaultTimeoutMs(int defaultTimeoutMs) {
        this.defaultTimeoutMs = defaultTimeoutMs;
    }

    public String getFailureStrategy() {
        return failureStrategy;
    }

    public void setFailureStrategy(String failureStrategy) {
        this.failureStrategy = failureStrategy;
    }

    public boolean isRetryOnFailure() {
        return retryOnFailure;
    }

    public void setRetryOnFailure(boolean retryOnFailure) {
        this.retryOnFailure = retryOnFailure;
    }

    public boolean isDebugLogging() {
        return debugLogging;
    }

    public void setDebugLogging(boolean debugLogging) {
        this.debugLogging = debugLogging;
    }

    public Map<String, String> getInitialVariables() {
        return initialVariables;
    }

    public void setInitialVariables(Map<String, String> initialVariables) {
        this.initialVariables = initialVariables;
    }

    public boolean isRecordVideo() {
        return recordVideo;
    }

    public void setRecordVideo(boolean recordVideo) {
        this.recordVideo = recordVideo;
    }

    public boolean isCaptureFinalScreenshot() {
        return captureFinalScreenshot;
    }

    public void setCaptureFinalScreenshot(boolean captureFinalScreenshot) {
        this.captureFinalScreenshot = captureFinalScreenshot;
    }

    public List<ScenarioNode> getNodes() {
        return nodes;
    }

    public void setNodes(List<ScenarioNode> nodes) {
        this.nodes = nodes;
    }

    public List<ScenarioEdge> getEdges() {
        return edges;
    }

    public void setEdges(List<ScenarioEdge> edges) {
        this.edges = edges;
    }

    public List<ScenarioRunLog> getRunLogs() {
        return runLogs;
    }

    public void setRunLogs(List<ScenarioRunLog> runLogs) {
        this.runLogs = runLogs;
    }

    public List<ScenarioVersion> getVersions() {
        return versions;
    }

    public void setVersions(List<ScenarioVersion> versions) {
        this.versions = versions;
    }
}
