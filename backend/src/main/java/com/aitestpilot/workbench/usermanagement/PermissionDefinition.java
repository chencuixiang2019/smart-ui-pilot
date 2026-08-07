package com.aitestpilot.workbench.usermanagement;

public class PermissionDefinition {
    private String key;
    private String name;
    private String group;
    private String description;

    public PermissionDefinition() {}

    public PermissionDefinition(String key, String name, String group, String description) {
        this.key = key;
        this.name = name;
        this.group = group;
        this.description = description;
    }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getGroup() { return group; }
    public void setGroup(String group) { this.group = group; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
