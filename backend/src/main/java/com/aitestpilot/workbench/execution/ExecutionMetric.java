package com.aitestpilot.workbench.execution;

public class ExecutionMetric {

    private String label;
    private String value;
    private String detail;
    private String tone;

    public ExecutionMetric() {
    }

    public ExecutionMetric(String label, String value, String detail, String tone) {
        this.label = label;
        this.value = value;
        this.detail = detail;
        this.tone = tone;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }
}
