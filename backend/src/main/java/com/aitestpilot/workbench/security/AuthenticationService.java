package com.aitestpilot.workbench.security;

import com.aitestpilot.workbench.usermanagement.PasswordHasher;
import com.aitestpilot.workbench.usermanagement.UserManagementService;
import com.aitestpilot.workbench.usermanagement.UserManagementStore;
import com.aitestpilot.workbench.usermanagement.UserRole;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {
    private final UserManagementService userManagementService;

    public AuthenticationService(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    public AuthenticatedUser login(LoginRequest request) {
        if (request == null || !hasText(request.getUsername()) || !hasText(request.getPassword())) {
            throw new IllegalArgumentException("用户名和密码不能为空");
        }

        UserManagementStore.StoredUser user = userManagementService.findStoredUserByUsername(request.getUsername());
        if (user == null || !PasswordHasher.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("用户名或密码错误");
        }
        if (!"enabled".equals(user.getStatus())) {
            throw new DisabledException("账号已停用，请联系管理员");
        }

        AuthenticatedUser authenticatedUser = toAuthenticatedUser(user);
        if (authenticatedUser == null) throw new BadCredentialsException("用户名或密码错误");
        userManagementService.markLoginSucceeded(user.getId());
        userManagementService.recordAuthenticationAudit("login", user.getId(), user.getName(), "用户登录成功");
        return authenticatedUser;
    }

    public AuthenticatedUser refresh(String userId) {
        UserManagementStore.StoredUser user = userManagementService.findStoredUserById(userId);
        if (user == null || !"enabled".equals(user.getStatus())) return null;
        return toAuthenticatedUser(user);
    }

    public void recordLogout(AuthenticatedUser user) {
        if (user != null) {
            userManagementService.recordAuthenticationAudit("logout", user.getId(), user.getName(), "用户退出登录");
        }
    }

    private AuthenticatedUser toAuthenticatedUser(UserManagementStore.StoredUser user) {
        UserRole role = userManagementService.roleById(user.getRoleId());
        return role == null ? null : AuthenticatedUser.from(user, role);
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
