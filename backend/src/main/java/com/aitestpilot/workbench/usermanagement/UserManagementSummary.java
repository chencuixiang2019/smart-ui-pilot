package com.aitestpilot.workbench.usermanagement;

import java.util.ArrayList;
import java.util.List;

public class UserManagementSummary {
    private List<Tab> tabs = new ArrayList<Tab>();
    private List<Metric> metrics = new ArrayList<Metric>();
    private List<PlatformUser> users = new ArrayList<PlatformUser>();
    private List<UserRole> roles = new ArrayList<UserRole>();
    private List<PermissionDefinition> permissions = new ArrayList<PermissionDefinition>();
    private List<UserAuditLog> auditLogs = new ArrayList<UserAuditLog>();

    public UserManagementSummary() {}

    public UserManagementSummary(List<Tab> tabs, List<Metric> metrics, List<PlatformUser> users,
                                 List<UserRole> roles, List<PermissionDefinition> permissions,
                                 List<UserAuditLog> auditLogs) {
        this.tabs = tabs;
        this.metrics = metrics;
        this.users = users;
        this.roles = roles;
        this.permissions = permissions;
        this.auditLogs = auditLogs;
    }

    public List<Tab> getTabs() { return tabs; }
    public void setTabs(List<Tab> tabs) { this.tabs = tabs; }
    public List<Metric> getMetrics() { return metrics; }
    public void setMetrics(List<Metric> metrics) { this.metrics = metrics; }
    public List<PlatformUser> getUsers() { return users; }
    public void setUsers(List<PlatformUser> users) { this.users = users; }
    public List<UserRole> getRoles() { return roles; }
    public void setRoles(List<UserRole> roles) { this.roles = roles; }
    public List<PermissionDefinition> getPermissions() { return permissions; }
    public void setPermissions(List<PermissionDefinition> permissions) { this.permissions = permissions; }
    public List<UserAuditLog> getAuditLogs() { return auditLogs; }
    public void setAuditLogs(List<UserAuditLog> auditLogs) { this.auditLogs = auditLogs; }

    public static class Tab {
        private String key;
        private String label;
        private int count;

        public Tab() {}
        public Tab(String key, String label, int count) { this.key = key; this.label = label; this.count = count; }
        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public int getCount() { return count; }
        public void setCount(int count) { this.count = count; }
    }

    public static class Metric {
        private String key;
        private String label;
        private int value;
        private String tone;

        public Metric() {}
        public Metric(String key, String label, int value, String tone) {
            this.key = key; this.label = label; this.value = value; this.tone = tone;
        }
        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public int getValue() { return value; }
        public void setValue(int value) { this.value = value; }
        public String getTone() { return tone; }
        public void setTone(String tone) { this.tone = tone; }
    }
}
