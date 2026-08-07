package com.aitestpilot.workbench.usermanagement;

import java.util.ArrayList;
import java.util.List;

public class UserRoleRequest {
    private String name;
    private String description;
    private List<String> permissionKeys = new ArrayList<String>();
    private String dataScope;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getPermissionKeys() { return permissionKeys; }
    public void setPermissionKeys(List<String> permissionKeys) {
        this.permissionKeys = permissionKeys == null ? new ArrayList<String>() : new ArrayList<String>(permissionKeys);
    }
    public String getDataScope() { return dataScope; }
    public void setDataScope(String dataScope) { this.dataScope = dataScope; }
}
