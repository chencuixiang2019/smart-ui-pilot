package com.aitestpilot.workbench.settings;

public class AiProviderConfig {

    private String apiEndpoint;
    private String apiToken;
    private String modelName;
    private int timeoutSeconds;
    private boolean visionEnabled;

    public AiProviderConfig() {
    }

    public AiProviderConfig(String apiEndpoint, String apiToken, String modelName,
                            int timeoutSeconds, boolean visionEnabled) {
        this.apiEndpoint = apiEndpoint;
        this.apiToken = apiToken;
        this.modelName = modelName;
        this.timeoutSeconds = timeoutSeconds;
        this.visionEnabled = visionEnabled;
    }

    public String getApiEndpoint() {
        return apiEndpoint;
    }

    public void setApiEndpoint(String apiEndpoint) {
        this.apiEndpoint = apiEndpoint;
    }

    public String getApiToken() {
        return maskToken(apiToken);
    }

    public boolean isTokenConfigured() {
        return apiToken != null && !apiToken.trim().isEmpty();
    }

    public void setApiToken(String apiToken) {
        this.apiToken = apiToken;
    }

    public String rawApiToken() {
        return apiToken;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public boolean isVisionEnabled() {
        return visionEnabled;
    }

    public void setVisionEnabled(boolean visionEnabled) {
        this.visionEnabled = visionEnabled;
    }

    public static String maskToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return "";
        }
        return "******";
    }
}
