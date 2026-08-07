package com.aitestpilot.workbench.execution;

public class ExecutionStep {

    private String id;
    private int stepNo;
    private String name;
    private String action;
    private String status;
    private String statusTone;
    private String duration;
    private String screenshot;
    private String domSnapshot;
    private String errorMessage;

    public ExecutionStep() {
    }

    public ExecutionStep(String id, int stepNo, String name, String action, String status, String statusTone,
                         String duration, String screenshot, String domSnapshot, String errorMessage) {
        this.id = id;
        this.stepNo = stepNo;
        this.name = name;
        this.action = action;
        this.status = status;
        this.statusTone = statusTone;
        this.duration = duration;
        this.screenshot = screenshot;
        this.domSnapshot = domSnapshot;
        this.errorMessage = errorMessage;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getStepNo() {
        return stepNo;
    }

    public void setStepNo(int stepNo) {
        this.stepNo = stepNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusTone() {
        return statusTone;
    }

    public void setStatusTone(String statusTone) {
        this.statusTone = statusTone;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getScreenshot() {
        return screenshot;
    }

    public void setScreenshot(String screenshot) {
        this.screenshot = screenshot;
    }

    public String getDomSnapshot() {
        return domSnapshot;
    }

    public void setDomSnapshot(String domSnapshot) {
        this.domSnapshot = domSnapshot;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
