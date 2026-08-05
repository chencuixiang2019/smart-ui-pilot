package com.aitestpilot.workbench.authstate;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/auth-states")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class AuthStateController {

    private final AuthStateService authStateService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public AuthStateController(AuthStateService authStateService, ApplicationScopeGuard applicationScopeGuard) {
        this.authStateService = authStateService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @GetMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<List<AuthStateProfile>> list() {
        return ApiResponse.ok(applicationScopeGuard.filter(authStateService.list(), AuthStateProfile::getAppId));
    }

    @PostMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<AuthStateProfile> create(@RequestBody AuthStateProfileRequest request) {
        applicationScopeGuard.requireAccess(request == null ? null : request.getAppId());
        return ApiResponse.ok(authStateService.create(request));
    }

    @PostMapping(value = "/{id}/script", consumes = "multipart/form-data",
            produces = "application/json;charset=UTF-8")
    public ApiResponse<AuthStateProfile> uploadScript(@PathVariable String id,
                                                      @RequestPart("file") MultipartFile file) {
        requireProfile(id);
        return ApiResponse.ok(authStateService.uploadScript(id, file));
    }

    @PostMapping(value = "/{id}/capture", produces = "application/json;charset=UTF-8")
    public ApiResponse<AuthStateProfile> capture(@PathVariable String id) {
        requireProfile(id);
        return ApiResponse.ok(authStateService.capture(id));
    }

    @PostMapping(value = "/{id}/validate", produces = "application/json;charset=UTF-8")
    public ApiResponse<AuthStateProfile> validate(@PathVariable String id) {
        requireProfile(id);
        return ApiResponse.ok(authStateService.validate(id));
    }

    @PutMapping(value = "/{id}/status", produces = "application/json;charset=UTF-8")
    public ApiResponse<AuthStateProfile> updateStatus(@PathVariable String id,
                                                      @RequestBody AuthStateStatusRequest request) {
        requireProfile(id);
        return ApiResponse.ok(authStateService.updateStatus(id, request));
    }

    @DeleteMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<Boolean> delete(@PathVariable String id) {
        requireProfile(id);
        return ApiResponse.ok(authStateService.delete(id));
    }

    private void requireProfile(String id) {
        for (AuthStateProfile profile : authStateService.list()) {
            if (id.equals(profile.getId())) {
                applicationScopeGuard.requireAccess(profile.getAppId());
                return;
            }
        }
    }
}
