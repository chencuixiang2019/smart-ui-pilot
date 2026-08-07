package com.aitestpilot.workbench.usermanagement;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class UserManagementController {
    private final UserManagementService service;

    public UserManagementController(UserManagementService service) { this.service = service; }

    @GetMapping(value = "/api/user-management", produces = "application/json;charset=UTF-8")
    public ApiResponse<UserManagementSummary> summary() { return ApiResponse.ok(service.summary()); }

    @GetMapping(value = "/api/platform-users", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<PlatformUser>> users() { return ApiResponse.ok(service.users()); }

    @PostMapping(value = "/api/platform-users", produces = "application/json;charset=UTF-8")
    public ApiResponse<PlatformUser> createUser(@RequestBody PlatformUserRequest request) {
        return ApiResponse.ok(service.createUser(request));
    }

    @PutMapping(value = "/api/platform-users/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<PlatformUser> updateUser(@PathVariable String id, @RequestBody PlatformUserRequest request) {
        return ApiResponse.ok(service.updateUser(id, request));
    }

    @PostMapping(value = "/api/platform-users/{id}/status", produces = "application/json;charset=UTF-8")
    public ApiResponse<PlatformUser> changeStatus(@PathVariable String id, @RequestBody UserStatusRequest request) {
        return ApiResponse.ok(service.changeStatus(id, request == null ? null : request.getStatus()));
    }

    @PostMapping(value = "/api/platform-users/{id}/reset-password", produces = "application/json;charset=UTF-8")
    public ApiResponse<PasswordResetResult> resetPassword(@PathVariable String id,
            @RequestBody(required = false) PasswordResetRequest request) {
        return ApiResponse.ok(service.resetPassword(id, request));
    }

    @DeleteMapping(value = "/api/platform-users/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<Boolean> deleteUser(@PathVariable String id) { return ApiResponse.ok(service.deleteUser(id)); }

    @GetMapping(value = "/api/platform-roles", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<UserRole>> roles() { return ApiResponse.ok(service.roles()); }

    @PostMapping(value = "/api/platform-roles", produces = "application/json;charset=UTF-8")
    public ApiResponse<UserRole> createRole(@RequestBody UserRoleRequest request) {
        return ApiResponse.ok(service.createRole(request));
    }

    @PutMapping(value = "/api/platform-roles/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<UserRole> updateRole(@PathVariable String id, @RequestBody UserRoleRequest request) {
        return ApiResponse.ok(service.updateRole(id, request));
    }

    @DeleteMapping(value = "/api/platform-roles/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<Boolean> deleteRole(@PathVariable String id) { return ApiResponse.ok(service.deleteRole(id)); }

    @GetMapping(value = "/api/platform-permissions", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<PermissionDefinition>> permissions() { return ApiResponse.ok(service.permissions()); }

    @GetMapping(value = "/api/user-management/audit-logs", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<UserAuditLog>> auditLogs() { return ApiResponse.ok(service.auditLogs()); }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> invalidRequest(IllegalArgumentException error) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> conflict(IllegalStateException error) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }
}
