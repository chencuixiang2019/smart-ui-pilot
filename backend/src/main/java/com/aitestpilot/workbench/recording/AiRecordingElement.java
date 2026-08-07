package com.aitestpilot.workbench.recording;

public class AiRecordingElement {

    private String selector;
    private String role;
    private String label;
    private String confidence;

    public AiRecordingElement() {
    }

    public AiRecordingElement(String selector, String role, String label, String confidence) {
        this.selector = selector;
        this.role = role;
        this.label = label;
        this.confidence = confidence;
    }

    public String getSelector() {
        return selector;
    }

    public void setSelector(String selector) {
        this.selector = selector;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getConfidence() {
        return confidence;
    }

    public void setConfidence(String confidence) {
        this.confidence = confidence;
    }
}
