package com.aitestpilot.workbench.recording;

import java.util.ArrayList;
import java.util.List;

public class ScriptAssistantResponse {

    private String status;
    private String patchedScript;
    private String diffText;
    private List<String> riskTips = new ArrayList<String>();
    private String apiEndpoint;
    private String apiToken;
    private String modelName;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPatchedScript() {
        return patchedScript;
    }

    public void setPatchedScript(String patchedScript) {
        this.patchedScript = patchedScript;
    }

    public String getDiffText() {
        return diffText;
    }

    public void setDiffText(String diffText) {
        this.diffText = diffText;
    }

    public List<String> getRiskTips() {
        return riskTips;
    }

    public void setRiskTips(List<String> riskTips) {
        this.riskTips = riskTips == null ? new ArrayList<String>() : riskTips;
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
