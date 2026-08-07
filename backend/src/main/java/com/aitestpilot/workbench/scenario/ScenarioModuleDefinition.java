package com.aitestpilot.workbench.scenario;

public class ScenarioModuleDefinition {

    private String id;
    private String value;
    private String label;
    private String description;
    private String tone;

    public ScenarioModuleDefinition() {
    }

    public ScenarioModuleDefinition(String id, String label, String description, String tone) {
        this.id = id;
        this.value = id;
        this.label = label;
        this.description = description;
        this.tone = tone;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }
}
