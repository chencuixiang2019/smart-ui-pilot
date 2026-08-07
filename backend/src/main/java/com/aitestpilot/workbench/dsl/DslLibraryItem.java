package com.aitestpilot.workbench.dsl;

public class DslLibraryItem {

    private String action;
    private String label;
    private String snippet;

    public DslLibraryItem() {
    }

    public DslLibraryItem(String action, String label, String snippet) {
        this.action = action;
        this.label = label;
        this.snippet = snippet;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }
}
