package com.aitestpilot.workbench.scenario;

public class ScenarioDslScriptRef {

    private String id;
    private String name;
    private String status;
    private String currentVersion;
    private int stepCount;

    public ScenarioDslScriptRef() {
    }

    public ScenarioDslScriptRef(String id, String name, String status, String currentVersion, int stepCount) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.currentVersion = currentVersion;
        this.stepCount = stepCount;
    }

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public int getStepCount() {
        return stepCount;
    }

    public void setStepCount(int stepCount) {
        this.stepCount = stepCount;
    }
}
