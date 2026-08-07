package com.aitestpilot.workbench.usermanagement;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@Component
public class UserManagementStore {
    private final ObjectMapper objectMapper;
    private final Path dataFile;

    @Autowired
    public UserManagementStore(ObjectMapper objectMapper,
            @Value("${aitestpilot.user-management.data.path:}") String configuredPath,
            @Value("${aitestpilot.user-management.persistence.enabled:true}") boolean persistenceEnabled) {
        this(objectMapper, persistenceEnabled ? resolveDataFile(configuredPath) : null);
    }

    UserManagementStore(ObjectMapper objectMapper, Path dataFile) {
        this.objectMapper = objectMapper.copy().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.dataFile = dataFile;
    }

    synchronized State load() {
        if (dataFile == null || !Files.isRegularFile(dataFile)) {
            return new State();
        }
        try {
            State state = objectMapper.readValue(dataFile.toFile(), State.class);
            return state == null ? new State() : state;
        } catch (IOException error) {
            throw new IllegalStateException("无法读取用户管理数据", error);
        }
    }

    synchronized void save(State state) {
        if (dataFile == null) return;
        Path parent = dataFile.getParent();
        Path temporary = dataFile.resolveSibling(dataFile.getFileName().toString() + ".tmp");
        try {
            if (parent != null) Files.createDirectories(parent);
            objectMapper.writeValue(temporary.toFile(), state);
            try {
                Files.move(temporary, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            throw new IllegalStateException("无法保存用户管理数据", error);
        }
    }

    private static Path resolveDataFile(String configuredPath) {
        String configured = configuredPath;
        if (configured == null || configured.trim().isEmpty()) configured = System.getProperty("aitestpilot.user-management.data.path");
        if (configured == null || configured.trim().isEmpty()) configured = System.getenv("AITESTPILOT_USER_MANAGEMENT_DATA_PATH");
        if (configured != null && !configured.trim().isEmpty()) {
            return Paths.get(configured.trim()).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.dir"), ".aitestpilot", "user-management.json")
                .toAbsolutePath().normalize();
    }

    public static class State {
        private List<StoredUser> users = new ArrayList<StoredUser>();
        private List<UserRole> roles = new ArrayList<UserRole>();
        private List<UserAuditLog> auditLogs = new ArrayList<UserAuditLog>();

        public List<StoredUser> getUsers() { return users; }
        public void setUsers(List<StoredUser> users) { this.users = users == null ? new ArrayList<StoredUser>() : users; }
        public List<UserRole> getRoles() { return roles; }
        public void setRoles(List<UserRole> roles) { this.roles = roles == null ? new ArrayList<UserRole>() : roles; }
        public List<UserAuditLog> getAuditLogs() { return auditLogs; }
        public void setAuditLogs(List<UserAuditLog> auditLogs) { this.auditLogs = auditLogs == null ? new ArrayList<UserAuditLog>() : auditLogs; }
    }

    public static class StoredUser {
        private String id;
        private String name;
        private String username;
        private String email;
        private String phone;
        private String passwordHash;
        private String roleId;
        private String scopeType;
        private List<String> applicationIds = new ArrayList<String>();
        private String status;
        private boolean mustChangePassword;
        private String lastLoginAt;
        private String createdAt;
        private String updatedAt;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getPasswordHash() { return passwordHash; }
        public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
        public String getRoleId() { return roleId; }
        public void setRoleId(String roleId) { this.roleId = roleId; }
        public String getScopeType() { return scopeType; }
        public void setScopeType(String scopeType) { this.scopeType = scopeType; }
        public List<String> getApplicationIds() { return applicationIds; }
        public void setApplicationIds(List<String> applicationIds) { this.applicationIds = applicationIds == null ? new ArrayList<String>() : applicationIds; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public boolean isMustChangePassword() { return mustChangePassword; }
        public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
        public String getLastLoginAt() { return lastLoginAt; }
        public void setLastLoginAt(String lastLoginAt) { this.lastLoginAt = lastLoginAt; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
        public String getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    }
}
