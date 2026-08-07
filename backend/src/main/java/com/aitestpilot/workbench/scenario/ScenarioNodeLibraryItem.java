package com.aitestpilot.workbench.scenario;

public class ScenarioNodeLibraryItem {

    private String type;
    private String label;
    private String description;
    private String icon;
    private String defaultName;

    public ScenarioNodeLibraryItem() {
    }

    public ScenarioNodeLibraryItem(String type, String label, String description, String icon, String defaultName) {
        this.type = type;
        this.label = label;
        this.description = description;
        this.icon = icon;
        this.defaultName = defaultName;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getDefaultName() {
        return defaultName;
    }

    public void setDefaultName(String defaultName) {
        this.defaultName = defaultName;
    }
}
