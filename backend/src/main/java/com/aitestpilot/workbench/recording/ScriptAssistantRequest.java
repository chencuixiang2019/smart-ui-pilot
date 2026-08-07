package com.aitestpilot.workbench.recording;

public class ScriptAssistantRequest {

    private String instruction;
    private String originalScript;
    private String patchedScript;
    private Boolean useSystemConfig;
    private String apiEndpoint;
    private String apiToken;
    private String modelName;

    public String getInstruction() {
        return instruction;
    }

    public void setInstruction(String instruction) {
        this.instruction = instruction;
    }

    public String getOriginalScript() {
        return originalScript;
    }

    public void setOriginalScript(String originalScript) {
        this.originalScript = originalScript;
    }

    public String getPatchedScript() {
        return patchedScript;
    }

    public void setPatchedScript(String patchedScript) {
        this.patchedScript = patchedScript;
    }

    public Boolean getUseSystemConfig() {
        return useSystemConfig;
    }

    public void setUseSystemConfig(Boolean useSystemConfig) {
        this.useSystemConfig = useSystemConfig;
    }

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
}
