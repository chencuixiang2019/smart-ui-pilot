package com.aitestpilot.workbench.execution;

public class ExecutionOption {

    private String value;
    private String label;

    public ExecutionOption() {
    }

    public ExecutionOption(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }
}
