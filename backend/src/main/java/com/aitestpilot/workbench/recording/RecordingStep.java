package com.aitestpilot.workbench.recording;

public class RecordingStep {

    private int stepIndex;
    private String actionType;
    private String title;
    private String target;
    private String value;
    private String status;
    private String screenshotRef;
    private String domSnapshotRef;

    public RecordingStep() {
    }

    public RecordingStep(int stepIndex, String actionType, String title, String target, String value, String status,
                         String screenshotRef, String domSnapshotRef) {
        this.stepIndex = stepIndex;
        this.actionType = actionType;
        this.title = title;
        this.target = target;
        this.value = value;
        this.status = status;
        this.screenshotRef = screenshotRef;
        this.domSnapshotRef = domSnapshotRef;
    }

    public int getStepIndex() {
        return stepIndex;
    }

    public void setStepIndex(int stepIndex) {
        this.stepIndex = stepIndex;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getScreenshotRef() {
        return screenshotRef;
    }

    public void setScreenshotRef(String screenshotRef) {
        this.screenshotRef = screenshotRef;
    }

    public String getDomSnapshotRef() {
        return domSnapshotRef;
    }

    public void setDomSnapshotRef(String domSnapshotRef) {
        this.domSnapshotRef = domSnapshotRef;
    }
}
