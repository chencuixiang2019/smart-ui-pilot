package com.aitestpilot.workbench.workbench;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workbench")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class WorkbenchController {

    private final WorkbenchService workbenchService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public WorkbenchController(WorkbenchService workbenchService, ApplicationScopeGuard applicationScopeGuard) {
        this.workbenchService = workbenchService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @GetMapping(value = "/summary", produces = "application/json;charset=UTF-8")
    public ApiResponse<WorkbenchSummary> summary() {
        if (applicationScopeGuard.hasAllApplications()) {
            return ApiResponse.ok(workbenchService.getSummary());
        }
        return ApiResponse.ok(workbenchService.getSummary(applicationScopeGuard.authorizedApplicationIds()));
    }
}
