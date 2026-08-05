package com.aitestpilot.workbench.scenario;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/scenarios")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class ScenarioController {

    private final ScenarioService scenarioService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public ScenarioController(ScenarioService scenarioService, ApplicationScopeGuard applicationScopeGuard) {
        this.scenarioService = scenarioService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @GetMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDesignerSummary> list() {
        return ApiResponse.ok(scopedSummary(scenarioService.summary()));
    }

    @PostMapping(value = "/modules", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioModuleDefinition> createModule(@RequestBody ScenarioModuleRequest request) {
        return ApiResponse.ok(scenarioService.createModule(request));
    }

    @GetMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDefinition> detail(@PathVariable String id) {
        requireScenario(id);
        return ApiResponse.ok(scenarioService.get(id));
    }

    @PostMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDefinition> create(@RequestBody ScenarioRequest request) {
        applicationScopeGuard.requireAccess(request == null ? null : request.getAppId());
        return ApiResponse.ok(scenarioService.create(request));
    }

    @PutMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDefinition> update(@PathVariable String id, @RequestBody ScenarioRequest request) {
        requireScenario(id);
        if (request != null && request.getAppId() != null) {
            applicationScopeGuard.requireAccess(request.getAppId());
        }
        return ApiResponse.ok(scenarioService.update(id, request));
    }

    @PostMapping(value = "/{id}/validate", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDefinition> validate(@PathVariable String id) {
        requireScenario(id);
        return ApiResponse.ok(scenarioService.validate(id));
    }

    @PostMapping(value = "/{id}/run", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDefinition> run(@PathVariable String id, @RequestBody ScenarioRunRequest request) {
        requireScenario(id);
        return ApiResponse.ok(scenarioService.run(id, request));
    }

    @GetMapping(value = "/{id}/run-logs", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<ScenarioRunLog>> runLogs(@PathVariable String id) {
        requireScenario(id);
        return ApiResponse.ok(scenarioService.runLogs(id));
    }

    @PostMapping(value = "/{id}/copy", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDefinition> copy(@PathVariable String id) {
        requireScenario(id);
        return ApiResponse.ok(scenarioService.copyScenario(id));
    }

    @DeleteMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDesignerSummary> delete(@PathVariable String id) {
        requireScenario(id);
        return ApiResponse.ok(scopedSummary(scenarioService.delete(id)));
    }

    @PostMapping(value = "/{id}/publish", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScenarioDefinition> publish(@PathVariable String id, @RequestBody ScenarioPublishRequest request) {
        requireScenario(id);
        return ApiResponse.ok(scenarioService.publish(id, request));
    }

    @GetMapping(value = "/{id}/versions", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<ScenarioVersion>> versions(@PathVariable String id) {
        requireScenario(id);
        return ApiResponse.ok(scenarioService.versions(id));
    }

    private ScenarioDefinition requireScenario(String id) {
        ScenarioDefinition scenario = scenarioService.get(id);
        applicationScopeGuard.requireAccess(scenario.getAppId());
        return scenario;
    }

    private ScenarioDesignerSummary scopedSummary(ScenarioDesignerSummary summary) {
        List<ScenarioDefinition> scenarios = applicationScopeGuard.filter(
                summary.getScenarios(), ScenarioDefinition::getAppId);
        summary.setScenarios(scenarios);
        summary.setSelectedScenario(scenarios.isEmpty() ? null : scenarios.get(0));
        summary.setAvailableRecordings(applicationScopeGuard.filter(
                summary.getAvailableRecordings(), ScenarioRecordingRef::getAppId));
        int published = 0;
        int draft = 0;
        int ready = 0;
        for (ScenarioDefinition scenario : scenarios) {
            if ("published".equals(scenario.getStatus())) published++;
            if ("draft".equals(scenario.getStatus())) draft++;
            if ("passed".equals(scenario.getValidationStatus())) ready++;
        }
        int[] values = {scenarios.size(), published, draft, ready};
        if (summary.getMetrics() != null) {
            for (int index = 0; index < summary.getMetrics().size() && index < values.length; index++) {
                summary.getMetrics().get(index).setValue(String.valueOf(values[index]));
            }
        }
        return summary;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> conflict(IllegalStateException error) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> invalidRequest(IllegalArgumentException error) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }
}
