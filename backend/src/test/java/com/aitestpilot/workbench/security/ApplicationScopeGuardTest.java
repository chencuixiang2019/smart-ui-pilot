package com.aitestpilot.workbench.security;

import com.aitestpilot.workbench.usermanagement.UserManagementStore;
import com.aitestpilot.workbench.usermanagement.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationScopeGuardTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void disabledSecurityAllowsAllWithoutAuthentication() {
        ApplicationScopeGuard guard = new ApplicationScopeGuard(false);

        assertTrue(guard.canAccess("app_admin"));
        guard.requireAccess("app_admin");
        guard.requireAllApplications();
    }

    @Test
    void enabledSecurityDeniesMissingOrNonPlatformPrincipal() {
        ApplicationScopeGuard guard = new ApplicationScopeGuard(true);
        assertFalse(guard.canAccess("app_001"));

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("mock-user", "n/a", Collections.emptyList()));
        assertFalse(guard.canAccess("app_001"));
        assertThrows(ApplicationAccessDeniedException.class, () -> guard.requireAccess("app_001"));
        assertThrows(ApplicationAccessDeniedException.class,
                () -> guard.filter(Arrays.asList("app_001"), value -> value));
        assertThrows(ApplicationAccessDeniedException.class, guard::requireAllApplications);
    }

    @Test
    void applicationScopeAllowsOnlyExplicitApplicationsAndFiltersCollections() {
        authenticate(authenticatedUser("all", "applications", Arrays.asList("app_001", "app_member")));
        ApplicationScopeGuard guard = new ApplicationScopeGuard(true);

        assertTrue(guard.canAccess("app_001"));
        assertFalse(guard.canAccess("app_admin"));
        assertEquals(Arrays.asList("app_001", "app_member"),
                guard.filter(Arrays.asList("app_001", "app_admin", "app_member"), value -> value));
        ApplicationAccessDeniedException denied = assertThrows(ApplicationAccessDeniedException.class,
                guard::requireAllApplications);
        assertTrue(denied instanceof AccessDeniedException);
        assertEquals("无权访问该应用数据", denied.getMessage());
    }

    @Test
    void allScopeAllowsEveryApplicationAndRequireAll() {
        authenticate(authenticatedUser("all", "all", Collections.<String>emptyList()));
        ApplicationScopeGuard guard = new ApplicationScopeGuard(true);

        assertTrue(guard.canAccess("app_admin"));
        guard.requireAllApplications();
    }

    @Test
    void effectiveScopeIsAllOnlyWhenRoleAndUserAreBothAll() {
        AuthenticatedUser user = authenticatedUser("all", "all", Collections.<String>emptyList());

        assertEquals("all", user.getScopeType());
        assertTrue(user.getApplicationIds().isEmpty());
    }

    @Test
    void applicationRoleRestrictsHistoricalAllUserToExplicitApplicationIds() {
        AuthenticatedUser user = authenticatedUser("applications", "all", Collections.<String>emptyList());

        assertEquals("applications", user.getScopeType());
        assertTrue(user.getApplicationIds().isEmpty());
    }

    @Test
    void userApplicationScopeRestrictsAllRoleToUserApplicationIds() {
        AuthenticatedUser user = authenticatedUser("all", "applications", Arrays.asList("app_001", "app_member"));

        assertEquals("applications", user.getScopeType());
        assertEquals(Arrays.asList("app_001", "app_member"), user.getApplicationIds());
    }

    private AuthenticatedUser authenticatedUser(String roleScope, String userScope, java.util.List<String> appIds) {
        UserManagementStore.StoredUser storedUser = new UserManagementStore.StoredUser();
        storedUser.setId("user_scope_test");
        storedUser.setName("Scope Test");
        storedUser.setUsername("scope_test");
        storedUser.setRoleId("role_scope_test");
        storedUser.setScopeType(userScope);
        storedUser.setApplicationIds(appIds);

        UserRole role = new UserRole();
        role.setId("role_scope_test");
        role.setName("Scope Role");
        role.setDataScope(roleScope);
        role.setPermissionKeys(Collections.<String>emptyList());
        return AuthenticatedUser.from(storedUser, role);
    }

    private void authenticate(AuthenticatedUser principal) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                principal, "n/a", principal.getAuthorities()));
    }
}
