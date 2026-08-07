package com.aitestpilot.workbench.recording;

public class RecordingValidationScreenshot {

    private String title;
    private String target;
    private String ref;
    private String status;
    private String capturedAt;
    private String dataUrl;

    public RecordingValidationScreenshot() {
    }

    public RecordingValidationScreenshot(String title, String target, String ref, String status,
                                         String capturedAt, String dataUrl) {
        this.title = title;
        this.target = target;
        this.ref = ref;
        this.status = status;
        this.capturedAt = capturedAt;
        this.dataUrl = dataUrl;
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

    public String getRef() {
        return ref;
    }

    public void setRef(String ref) {
        this.ref = ref;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCapturedAt() {
        return capturedAt;
    }

    public void setCapturedAt(String capturedAt) {
        this.capturedAt = capturedAt;
    }

    public String getDataUrl() {
        return dataUrl;
    }

    public void setDataUrl(String dataUrl) {
        this.dataUrl = dataUrl;
    }
}
