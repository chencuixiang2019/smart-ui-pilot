package com.aitestpilot.workbench.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {
    private static final String SYSTEM_TASK = "系统任务";

    public AuthenticatedUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthenticatedUser)) {
            return null;
        }
        return (AuthenticatedUser) authentication.getPrincipal();
    }

    public String currentNameOrSystem() {
        AuthenticatedUser user = current();
        if (user == null || user.getName() == null || user.getName().trim().isEmpty()) return SYSTEM_TASK;
        return user.getName();
    }
}
