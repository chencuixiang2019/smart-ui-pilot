package com.aitestpilot.workbench.security;

import com.aitestpilot.workbench.usermanagement.UserManagementStore;
import com.aitestpilot.workbench.usermanagement.UserRole;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class AuthenticatedUser implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final String username;
    private final String roleId;
    private final String roleName;
    private final List<String> permissionKeys;
    private final String scopeType;
    private final List<String> applicationIds;
    private final boolean mustChangePassword;

    private AuthenticatedUser(String id, String name, String username, String roleId, String roleName,
            List<String> permissionKeys, String scopeType, List<String> applicationIds, boolean mustChangePassword) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.roleId = roleId;
        this.roleName = roleName;
        this.permissionKeys = immutableCopy(permissionKeys);
        this.scopeType = scopeType;
        this.applicationIds = immutableCopy(applicationIds);
        this.mustChangePassword = mustChangePassword;
    }

    public static AuthenticatedUser from(UserManagementStore.StoredUser user, UserRole role) {
        boolean allApplications = "all".equals(role.getDataScope()) && "all".equals(user.getScopeType());
        return new AuthenticatedUser(user.getId(), user.getName(), user.getUsername(), role.getId(), role.getName(),
                role.getPermissionKeys(), allApplications ? "all" : "applications",
                allApplications ? Collections.<String>emptyList() : user.getApplicationIds(),
                user.isMustChangePassword());
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getUsername() { return username; }
    public String getRoleId() { return roleId; }
    public String getRoleName() { return roleName; }
    public List<String> getPermissionKeys() { return permissionKeys; }
    public String getScopeType() { return scopeType; }
    public List<String> getApplicationIds() { return applicationIds; }
    public boolean isMustChangePassword() { return mustChangePassword; }

    @JsonIgnore
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<GrantedAuthority>();
        for (String permissionKey : permissionKeys) authorities.add(new SimpleGrantedAuthority(permissionKey));
        return authorities;
    }

    private static List<String> immutableCopy(List<String> values) {
        return Collections.unmodifiableList(new ArrayList<String>(values == null ? Collections.<String>emptyList() : values));
    }
}
