package com.aitestpilot.workbench.workbench;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workbench")
@CrossOrigin(origins = {"http://127.0.0.1:5173", "http://localhost:5173"})
public class WorkbenchController {

    private final WorkbenchService workbenchService;

    public WorkbenchController(WorkbenchService workbenchService) {
        this.workbenchService = workbenchService;
    }

    @GetMapping(value = "/summary", produces = "application/json;charset=UTF-8")
    public ApiResponse<WorkbenchSummary> summary() {
        return ApiResponse.ok(workbenchService.getSummary());
    }
}
