package com.aitestpilot.workbench.data;

import java.util.List;

public class DataManagementSummary {

    private List<DataTab> tabs;
    private List<DataMetric> metrics;
    private List<TestApplication> applications;
    private List<ExecutionEnvironment> executionEnvironments;
    private List<TestAccount> accounts;
    private List<EnvironmentVariable> environmentVariables;
    private List<TestDataset> datasets;
    private List<MockRule> mockRules;
    private List<AiGenerationPreset> aiGenerationPresets;
    private List<DataAuditLog> auditLogs;

    public DataManagementSummary() {
    }

    public DataManagementSummary(List<DataTab> tabs, List<DataMetric> metrics, List<TestAccount> accounts,
                                 List<EnvironmentVariable> environmentVariables, List<TestDataset> datasets,
                                 List<MockRule> mockRules, List<AiGenerationPreset> aiGenerationPresets,
                                 List<DataAuditLog> auditLogs) {
        this.tabs = tabs;
        this.metrics = metrics;
        this.accounts = accounts;
        this.environmentVariables = environmentVariables;
        this.datasets = datasets;
        this.mockRules = mockRules;
        this.aiGenerationPresets = aiGenerationPresets;
        this.auditLogs = auditLogs;
    }

    public DataManagementSummary(List<DataTab> tabs, List<DataMetric> metrics,
                                 List<TestApplication> applications,
                                 List<ExecutionEnvironment> executionEnvironments,
                                 List<TestAccount> accounts,
                                 List<EnvironmentVariable> environmentVariables,
                                 List<TestDataset> datasets,
                                 List<MockRule> mockRules,
                                 List<AiGenerationPreset> aiGenerationPresets,
                                 List<DataAuditLog> auditLogs) {
        this.tabs = tabs;
        this.metrics = metrics;
        this.applications = applications;
        this.executionEnvironments = executionEnvironments;
        this.accounts = accounts;
        this.environmentVariables = environmentVariables;
        this.datasets = datasets;
        this.mockRules = mockRules;
        this.aiGenerationPresets = aiGenerationPresets;
        this.auditLogs = auditLogs;
    }

    public List<DataTab> getTabs() {
        return tabs;
    }

    public void setTabs(List<DataTab> tabs) {
        this.tabs = tabs;
    }

    public List<DataMetric> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<DataMetric> metrics) {
        this.metrics = metrics;
    }

    public List<TestApplication> getApplications() {
        return applications;
    }

    public void setApplications(List<TestApplication> applications) {
        this.applications = applications;
    }

    public List<ExecutionEnvironment> getExecutionEnvironments() {
        return executionEnvironments;
    }

    public void setExecutionEnvironments(List<ExecutionEnvironment> executionEnvironments) {
        this.executionEnvironments = executionEnvironments;
    }

    public List<TestAccount> getAccounts() {
        return accounts;
    }

    public void setAccounts(List<TestAccount> accounts) {
        this.accounts = accounts;
    }

    public List<EnvironmentVariable> getEnvironmentVariables() {
        return environmentVariables;
    }

    public void setEnvironmentVariables(List<EnvironmentVariable> environmentVariables) {
        this.environmentVariables = environmentVariables;
    }

    public List<TestDataset> getDatasets() {
        return datasets;
    }

    public void setDatasets(List<TestDataset> datasets) {
        this.datasets = datasets;
    }

    public List<MockRule> getMockRules() {
        return mockRules;
    }

    public void setMockRules(List<MockRule> mockRules) {
        this.mockRules = mockRules;
    }

    public List<AiGenerationPreset> getAiGenerationPresets() {
        return aiGenerationPresets;
    }

    public void setAiGenerationPresets(List<AiGenerationPreset> aiGenerationPresets) {
        this.aiGenerationPresets = aiGenerationPresets;
    }

    public List<DataAuditLog> getAuditLogs() {
        return auditLogs;
    }

    public void setAuditLogs(List<DataAuditLog> auditLogs) {
        this.auditLogs = auditLogs;
    }
}
