package com.aitestpilot.workbench.scriptvariable;

import java.util.ArrayList;
import java.util.List;

public class ScriptVariable {

    private String id;
    private String scriptId;
    private String scriptName;
    private String scriptVersion;
    private String key;
    private String displayName;
    private String variableType;
    private boolean required;
    private boolean sensitive;
    private String status;
    private String statusTone;
    private String updatedAt;
    private List<ScriptVariableBinding> bindings = new ArrayList<ScriptVariableBinding>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getScriptId() { return scriptId; }
    public void setScriptId(String scriptId) { this.scriptId = scriptId; }
    public String getScriptName() { return scriptName; }
    public void setScriptName(String scriptName) { this.scriptName = scriptName; }
    public String getScriptVersion() { return scriptVersion; }
    public void setScriptVersion(String scriptVersion) { this.scriptVersion = scriptVersion; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getVariableType() { return variableType; }
    public void setVariableType(String variableType) { this.variableType = variableType; }
    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
    public boolean isSensitive() { return sensitive; }
    public void setSensitive(boolean sensitive) { this.sensitive = sensitive; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusTone() { return statusTone; }
    public void setStatusTone(String statusTone) { this.statusTone = statusTone; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    public List<ScriptVariableBinding> getBindings() { return bindings; }
    public void setBindings(List<ScriptVariableBinding> bindings) { this.bindings = bindings; }
}
