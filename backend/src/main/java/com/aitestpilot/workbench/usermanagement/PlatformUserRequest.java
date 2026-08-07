package com.aitestpilot.workbench.usermanagement;

import java.util.ArrayList;
import java.util.List;

public class PlatformUserRequest {
    private String name;
    private String username;
    private String email;
    private String phone;
    private String password;
    private String roleId;
    private String scopeType;
    private List<String> applicationIds = new ArrayList<String>();
    private String status;
    private boolean mustChangePassword;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRoleId() { return roleId; }
    public void setRoleId(String roleId) { this.roleId = roleId; }
    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }
    public List<String> getApplicationIds() { return applicationIds; }
    public void setApplicationIds(List<String> applicationIds) {
        this.applicationIds = applicationIds == null ? new ArrayList<String>() : new ArrayList<String>(applicationIds);
    }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
}
