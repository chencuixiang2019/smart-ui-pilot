package com.aitestpilot.workbench.data;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class DataManagementController {

    private final DataManagementService dataManagementService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public DataManagementController(DataManagementService dataManagementService,
                                    ApplicationScopeGuard applicationScopeGuard) {
        this.dataManagementService = dataManagementService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @GetMapping(value = "/api/data-management", produces = "application/json;charset=UTF-8")
    public ApiResponse<DataManagementSummary> summary() {
        DataManagementSummary summary = dataManagementService.summary();
        List<TestApplication> applications = scopedApplications(summary.getApplications());
        summary.setApplications(applications);
        if (summary.getMetrics() != null && !summary.getMetrics().isEmpty()) {
            summary.getMetrics().get(0).setValue(String.valueOf(applications.size()));
        }
        return ApiResponse.ok(summary);
    }

    @GetMapping(value = "/api/data-management/audit-logs", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<DataAuditLog>> auditLogs() {
        return ApiResponse.ok(dataManagementService.auditLogs());
    }

    @GetMapping(value = "/api/test-accounts", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<TestAccount>> accounts() {
        return ApiResponse.ok(dataManagementService.accounts());
    }

    @GetMapping(value = "/api/test-applications", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<TestApplication>> applications() {
        return ApiResponse.ok(scopedApplications(dataManagementService.applications()));
    }

    @PostMapping(value = "/api/test-applications", produces = "application/json;charset=UTF-8")
    public ApiResponse<TestApplication> createApplication(@RequestBody TestApplicationRequest request) {
        applicationScopeGuard.requireAllApplications();
        return ApiResponse.ok(dataManagementService.createApplication(request));
    }

    @PutMapping(value = "/api/test-applications/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<TestApplication> updateApplication(@PathVariable String id,
                                                          @RequestBody TestApplicationRequest request) {
        TestApplication existing = requireApplication(id);
        if (existing != null && request != null && request.getValue() != null
                && !existing.getValue().equals(request.getValue().trim())) {
            applicationScopeGuard.requireAllApplications();
        }
        return ApiResponse.ok(dataManagementService.updateApplication(id, request));
    }

    @DeleteMapping(value = "/api/test-applications/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<Boolean> deleteApplication(@PathVariable String id) {
        requireApplication(id);
        return ApiResponse.ok(dataManagementService.deleteApplication(id));
    }

    @GetMapping(value = "/api/execution-environments", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<ExecutionEnvironment>> executionEnvironments() {
        return ApiResponse.ok(dataManagementService.executionEnvironments());
    }

    @PostMapping(value = "/api/execution-environments", produces = "application/json;charset=UTF-8")
    public ApiResponse<ExecutionEnvironment> createExecutionEnvironment(@RequestBody ExecutionEnvironmentRequest request) {
        return ApiResponse.ok(dataManagementService.createExecutionEnvironment(request));
    }

    @PutMapping(value = "/api/execution-environments/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<ExecutionEnvironment> updateExecutionEnvironment(@PathVariable String id,
                                                                        @RequestBody ExecutionEnvironmentRequest request) {
        return ApiResponse.ok(dataManagementService.updateExecutionEnvironment(id, request));
    }

    @DeleteMapping(value = "/api/execution-environments/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<Boolean> deleteExecutionEnvironment(@PathVariable String id) {
        return ApiResponse.ok(dataManagementService.deleteExecutionEnvironment(id));
    }

    @PostMapping(value = "/api/test-accounts", produces = "application/json;charset=UTF-8")
    public ApiResponse<TestAccount> createAccount(@RequestBody TestAccountRequest request) {
        return ApiResponse.ok(dataManagementService.createAccount(request));
    }

    @PostMapping(value = "/api/test-accounts/{id}/reveal", produces = "application/json;charset=UTF-8")
    public ApiResponse<SecretRevealResult> revealAccount(@PathVariable String id,
                                                         @RequestBody SecretRevealRequest request) {
        return ApiResponse.ok(dataManagementService.revealAccount(id, request));
    }

    @GetMapping(value = "/api/environments/{envId}/variables", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<EnvironmentVariable>> environmentVariables(@PathVariable String envId) {
        return ApiResponse.ok(dataManagementService.environmentVariables(envId));
    }

    @PostMapping(value = "/api/environments/{envId}/variables", produces = "application/json;charset=UTF-8")
    public ApiResponse<EnvironmentVariable> createEnvironmentVariable(@PathVariable String envId,
                                                                      @RequestBody EnvironmentVariableRequest request) {
        return ApiResponse.ok(dataManagementService.createEnvironmentVariable(envId, request));
    }

    @PostMapping(value = "/api/environments/{envId}/variables/{variableId}/reveal", produces = "application/json;charset=UTF-8")
    public ApiResponse<SecretRevealResult> revealEnvironmentVariable(@PathVariable String envId,
                                                                     @PathVariable String variableId,
                                                                     @RequestBody SecretRevealRequest request) {
        return ApiResponse.ok(dataManagementService.revealEnvironmentVariable(envId, variableId, request));
    }

    @GetMapping(value = "/api/datasets", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<TestDataset>> datasets() {
        return ApiResponse.ok(dataManagementService.datasets());
    }

    @PostMapping(value = "/api/datasets", produces = "application/json;charset=UTF-8")
    public ApiResponse<TestDataset> createDataset(@RequestBody TestDatasetRequest request) {
        return ApiResponse.ok(dataManagementService.createDataset(request));
    }

    @PostMapping(value = "/api/datasets/{id}/records/import", produces = "application/json;charset=UTF-8")
    public ApiResponse<TestDataset> importDatasetRecords(@PathVariable String id,
                                                         @RequestBody DatasetImportRequest request) {
        return ApiResponse.ok(dataManagementService.importDatasetRecords(id, request));
    }

    @PostMapping(value = "/api/datasets/{id}/ai-generate", produces = "application/json;charset=UTF-8")
    public ApiResponse<TestDataset> generateAiDatasetRecords(@PathVariable String id,
                                                             @RequestBody AiDataGenerationRequest request) {
        return ApiResponse.ok(dataManagementService.generateAiDatasetRecords(id, request));
    }

    @GetMapping(value = "/api/mock-rules", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<MockRule>> mockRules() {
        return ApiResponse.ok(dataManagementService.mockRules());
    }

    @PostMapping(value = "/api/mock-rules", produces = "application/json;charset=UTF-8")
    public ApiResponse<MockRule> createMockRule(@RequestBody MockRuleRequest request) {
        return ApiResponse.ok(dataManagementService.createMockRule(request));
    }

    private List<TestApplication> scopedApplications(List<TestApplication> applications) {
        return applicationScopeGuard.filter(applications, TestApplication::getValue);
    }

    private TestApplication requireApplication(String id) {
        for (TestApplication application : dataManagementService.applications()) {
            if (id.equals(application.getId())) {
                applicationScopeGuard.requireAccess(application.getValue());
                return application;
            }
        }
        return null;
    }
}
