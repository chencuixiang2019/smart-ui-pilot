package com.aitestpilot.workbench.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@Component
public class ApplicationScopeGuard {
    private final boolean securityEnabled;

    public ApplicationScopeGuard(@Value("${aitestpilot.security.enabled:true}") boolean securityEnabled) {
        this.securityEnabled = securityEnabled;
    }

    public boolean canAccess(String appId) {
        if (!securityEnabled) return true;
        AuthenticatedUser user = currentUser();
        if (user == null) return false;
        return "all".equals(user.getScopeType())
                || appId != null && user.getApplicationIds().contains(appId.trim());
    }

    public boolean isSecurityEnabled() {
        return securityEnabled;
    }

    public void requireAccess(String appId) {
        if (!canAccess(appId)) throw new ApplicationAccessDeniedException();
    }

    public void requireAllApplications() {
        if (!securityEnabled) return;
        AuthenticatedUser user = currentUser();
        if (user == null || !"all".equals(user.getScopeType())) {
            throw new ApplicationAccessDeniedException();
        }
    }

    public boolean hasAllApplications() {
        if (!securityEnabled) return true;
        AuthenticatedUser user = currentUser();
        return user != null && "all".equals(user.getScopeType());
    }

    public List<String> authorizedApplicationIds() {
        if (!securityEnabled) return Collections.emptyList();
        return requireCurrentUser().getApplicationIds();
    }

    public <T> List<T> filter(List<T> values, Function<T, String> appIdGetter) {
        if (securityEnabled) requireCurrentUser();
        if (values == null || values.isEmpty()) return new ArrayList<T>();
        if (!securityEnabled || hasAllApplications()) return new ArrayList<T>(values);
        List<T> filtered = new ArrayList<T>();
        for (T value : values) {
            if (value != null && canAccess(appIdGetter.apply(value))) filtered.add(value);
        }
        return filtered;
    }

    private AuthenticatedUser requireCurrentUser() {
        AuthenticatedUser user = currentUser();
        if (user == null) throw new ApplicationAccessDeniedException();
        return user;
    }

    private AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthenticatedUser)) {
            return null;
        }
        return (AuthenticatedUser) authentication.getPrincipal();
    }
}
