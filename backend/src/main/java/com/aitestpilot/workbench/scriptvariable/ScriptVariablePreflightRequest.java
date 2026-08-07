package com.aitestpilot.workbench.scriptvariable;

import java.util.LinkedHashMap;
import java.util.Map;

public class ScriptVariablePreflightRequest {

    private String scriptId;
    private String environmentId;
    private Map<String, String> runtimeValues = new LinkedHashMap<String, String>();

    public String getScriptId() { return scriptId; }
    public void setScriptId(String scriptId) { this.scriptId = scriptId; }
    public String getEnvironmentId() { return environmentId; }
    public void setEnvironmentId(String environmentId) { this.environmentId = environmentId; }
    public Map<String, String> getRuntimeValues() { return runtimeValues; }
    public void setRuntimeValues(Map<String, String> runtimeValues) { this.runtimeValues = runtimeValues; }
}
