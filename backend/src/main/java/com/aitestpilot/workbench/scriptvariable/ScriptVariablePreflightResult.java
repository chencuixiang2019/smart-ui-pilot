package com.aitestpilot.workbench.scriptvariable;

import java.util.ArrayList;
import java.util.List;

public class ScriptVariablePreflightResult {

    private String scriptId;
    private String environmentId;
    private boolean executable;
    private int totalCount;
    private int resolvedCount;
    private int missingCount;
    private String checkedAt;
    private List<ScriptVariablePreflightItem> items = new ArrayList<ScriptVariablePreflightItem>();

    public String getScriptId() { return scriptId; }
    public void setScriptId(String scriptId) { this.scriptId = scriptId; }
    public String getEnvironmentId() { return environmentId; }
    public void setEnvironmentId(String environmentId) { this.environmentId = environmentId; }
    public boolean isExecutable() { return executable; }
    public void setExecutable(boolean executable) { this.executable = executable; }
    public int getTotalCount() { return totalCount; }
    public void setTotalCount(int totalCount) { this.totalCount = totalCount; }
    public int getResolvedCount() { return resolvedCount; }
    public void setResolvedCount(int resolvedCount) { this.resolvedCount = resolvedCount; }
    public int getMissingCount() { return missingCount; }
    public void setMissingCount(int missingCount) { this.missingCount = missingCount; }
    public String getCheckedAt() { return checkedAt; }
    public void setCheckedAt(String checkedAt) { this.checkedAt = checkedAt; }
    public List<ScriptVariablePreflightItem> getItems() { return items; }
    public void setItems(List<ScriptVariablePreflightItem> items) { this.items = items; }
}
