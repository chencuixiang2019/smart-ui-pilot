package com.aitestpilot.workbench.scenario;

import java.util.List;
import java.util.Map;

public class ScenarioRequest {

    private String name;
    private String description;
    private String moduleId;
    private String appId;
    private String envId;
    private String authProfileId;
    private int viewportX;
    private int viewportY;
    private double viewportZoom = 1.0d;
    private int defaultTimeoutMs = 30000;
    private String failureStrategy;
    private boolean retryOnFailure;
    private boolean debugLogging;
    private Map<String, String> initialVariables;
    private boolean recordVideo = true;
    private boolean captureFinalScreenshot = true;
    private List<ScenarioNode> nodes;
    private List<ScenarioEdge> edges;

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
}
