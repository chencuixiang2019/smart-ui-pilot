package com.aitestpilot.workbench.usermanagement;

import java.util.ArrayList;
import java.util.List;

public class UserRole {
    private String id;
    private String name;
    private String description;
    private boolean preset;
    private List<String> permissionKeys = new ArrayList<String>();
    private String dataScope;
    private String createdAt;
    private String updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isPreset() { return preset; }
    public void setPreset(boolean preset) { this.preset = preset; }
    public List<String> getPermissionKeys() { return permissionKeys; }
    public void setPermissionKeys(List<String> permissionKeys) {
        this.permissionKeys = permissionKeys == null ? new ArrayList<String>() : new ArrayList<String>(permissionKeys);
    }
    public String getDataScope() { return dataScope; }
    public void setDataScope(String dataScope) { this.dataScope = dataScope; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
