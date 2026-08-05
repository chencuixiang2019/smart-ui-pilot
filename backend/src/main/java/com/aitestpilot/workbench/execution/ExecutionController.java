package com.aitestpilot.workbench.execution;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.healing.HealingRecord;
import com.aitestpilot.workbench.healing.HealingService;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ExecutionController {

    private final ExecutionService executionService;
    private final HealingService healingService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public ExecutionController(ExecutionService executionService, HealingService healingService,
                               ApplicationScopeGuard applicationScopeGuard) {
        this.executionService = executionService;
        this.healingService = healingService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @GetMapping("/execution-tasks")
    public ApiResponse<ExecutionCenterSummary> summary() {
        return ApiResponse.ok(scopedSummary(executionService.summary()));
    }

    @PostMapping("/execution-tasks")
    public ApiResponse<ExecutionTask> create(@RequestBody ExecutionTaskRequest request) {
        applicationScopeGuard.requireAccess(request == null ? null : request.getAppId());
        return ApiResponse.ok(executionService.create(request));
    }

    @GetMapping("/execution-tasks/{id}")
    public ApiResponse<ExecutionTask> get(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(executionService.get(id));
    }

    @PostMapping("/execution-tasks/{id}/cancel")
    public ApiResponse<ExecutionActionResult> cancel(@PathVariable String id, @RequestBody(required = false) ExecutionActionRequest request) {
        requireTask(id);
        return ApiResponse.ok(executionService.cancel(id, request));
    }

    @PostMapping("/execution-tasks/{id}/rerun")
    public ApiResponse<ExecutionTask> rerun(@PathVariable String id, @RequestBody(required = false) ExecutionActionRequest request) {
        requireTask(id);
        return ApiResponse.ok(executionService.rerun(id, request));
    }

    @GetMapping("/execution-tasks/{id}/logs")
    public ApiResponse<List<ExecutionLog>> logs(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(executionService.logs(id));
    }

    @PostMapping("/healing/analyze")
    public ApiResponse<HealingRecord> analyze(@RequestBody(required = false) HealingAnalysisRequest request) {
        return ApiResponse.ok(healingService.analyze(request));
    }

    private ExecutionTask requireTask(String id) {
        ExecutionTask task = executionService.get(id);
        applicationScopeGuard.requireAccess(task.getAppId());
        return task;
    }

    private ExecutionCenterSummary scopedSummary(ExecutionCenterSummary summary) {
        List<ExecutionTask> tasks = applicationScopeGuard.filter(summary.getTasks(), ExecutionTask::getAppId);
        summary.setTasks(tasks);
        summary.setSelectedTask(tasks.isEmpty() ? null : tasks.get(0));

        List<ExecutionOption> appOptions = applicationScopeGuard.filter(
                summary.getAppOptions(), ExecutionOption::getValue);
        for (ExecutionTask task : tasks) {
            boolean present = false;
            for (ExecutionOption option : appOptions) {
                if (task.getAppId().equals(option.getValue())) {
                    present = true;
                    break;
                }
            }
            if (!present) appOptions.add(new ExecutionOption(task.getAppId(), task.getAppName()));
        }
        summary.setAppOptions(appOptions);

        int running = 0;
        int done = 0;
        int failed = 0;
        for (ExecutionTask task : tasks) {
            if ("running".equals(task.getStatus())) running++;
            if ("success".equals(task.getStatus())) done++;
            if ("failed".equals(task.getStatus())) failed++;
        }
        int completed = done + failed;
        String passRate = completed == 0 ? "0%" : Math.round(done * 1000.0 / completed) / 10.0 + "%";
        String[] values = {String.valueOf(running), String.valueOf(done), String.valueOf(failed), passRate};
        if (summary.getMetrics() != null) {
            for (int index = 0; index < summary.getMetrics().size() && index < values.length; index++) {
                summary.getMetrics().get(index).setValue(values[index]);
            }
        }
        return summary;
    }
}
