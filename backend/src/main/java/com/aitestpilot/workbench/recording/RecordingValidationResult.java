package com.aitestpilot.workbench.recording;

public class RecordingValidationResult {

    private int index;
    private String actionType;
    private String title;
    private String target;
    private String value;
    private String status;
    private String statusText;
    private String evidence;
    private String screenshotRef;
    private String duration;

    public RecordingValidationResult() {
    }

    public RecordingValidationResult(int index, String actionType, String title, String target, String value,
                                     String status, String statusText, String evidence, String screenshotRef,
                                     String duration) {
        this.index = index;
        this.actionType = actionType;
        this.title = title;
        this.target = target;
        this.value = value;
        this.status = status;
        this.statusText = statusText;
        this.evidence = evidence;
        this.screenshotRef = screenshotRef;
        this.duration = duration;
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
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

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public String getScreenshotRef() {
        return screenshotRef;
    }

    public void setScreenshotRef(String screenshotRef) {
        this.screenshotRef = screenshotRef;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }
}
