package com.aitestpilot.workbench.settings;

public class AiProviderConfigRequest {

    private String apiEndpoint;
    private String apiToken;
    private String modelName;
    private Integer timeoutSeconds;
    private Boolean visionEnabled;

    public String getApiEndpoint() {
        return apiEndpoint;
    }

    public void setApiEndpoint(String apiEndpoint) {
        this.apiEndpoint = apiEndpoint;
    }

    public String getApiToken() {
        return apiToken;
    }

    public void setApiToken(String apiToken) {
        this.apiToken = apiToken;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public Boolean getVisionEnabled() {
        return visionEnabled;
    }

    public void setVisionEnabled(Boolean visionEnabled) {
        this.visionEnabled = visionEnabled;
    }
}
