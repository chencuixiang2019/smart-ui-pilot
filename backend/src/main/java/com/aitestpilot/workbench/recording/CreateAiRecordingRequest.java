package com.aitestpilot.workbench.recording;

import java.util.ArrayList;
import java.util.List;

public class CreateAiRecordingRequest {

    private String appId;
    private String envId;
    private String authProfileId;
    private String businessGoal;
    private String startUrl;
    private String naturalLanguageScript;
    private String naturalLanguageScriptYaml;
    private String executionMode;
    private String aiApiEndpoint;
    private String aiApiToken;
    private List<String> allowScope = new ArrayList<String>();
    private List<String> deniedActions = new ArrayList<String>();
    private String accountStrategy;
    private String outputFormat;
    private Integer minConfidence;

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

    public String getBusinessGoal() {
        return businessGoal;
    }

    public void setBusinessGoal(String businessGoal) {
        this.businessGoal = businessGoal;
    }

    public String getStartUrl() {
        return startUrl;
    }

    public void setStartUrl(String startUrl) {
        this.startUrl = startUrl;
    }

    public String getNaturalLanguageScript() {
        return naturalLanguageScript;
    }

    public void setNaturalLanguageScript(String naturalLanguageScript) {
        this.naturalLanguageScript = naturalLanguageScript;
    }

    public String getNaturalLanguageScriptYaml() {
        return naturalLanguageScriptYaml;
    }

    public void setNaturalLanguageScriptYaml(String naturalLanguageScriptYaml) {
        this.naturalLanguageScriptYaml = naturalLanguageScriptYaml;
    }

    public String getExecutionMode() {
        return executionMode;
    }

    public void setExecutionMode(String executionMode) {
        this.executionMode = executionMode;
    }

    public String getAiApiEndpoint() {
        return aiApiEndpoint;
    }

    public void setAiApiEndpoint(String aiApiEndpoint) {
        this.aiApiEndpoint = aiApiEndpoint;
    }

    public String getAiApiToken() {
        return aiApiToken;
    }

    public void setAiApiToken(String aiApiToken) {
        this.aiApiToken = aiApiToken;
    }

    public List<String> getAllowScope() {
        return allowScope;
    }

    public void setAllowScope(List<String> allowScope) {
        this.allowScope = allowScope;
    }

    public List<String> getDeniedActions() {
        return deniedActions;
    }

    public void setDeniedActions(List<String> deniedActions) {
        this.deniedActions = deniedActions;
    }

    public String getAccountStrategy() {
        return accountStrategy;
    }

    public void setAccountStrategy(String accountStrategy) {
        this.accountStrategy = accountStrategy;
    }

    public String getOutputFormat() {
        return outputFormat;
    }

    public void setOutputFormat(String outputFormat) {
        this.outputFormat = outputFormat;
    }

    public Integer getMinConfidence() {
        return minConfidence;
    }

    public void setMinConfidence(Integer minConfidence) {
        this.minConfidence = minConfidence;
    }
}
