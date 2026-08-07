package com.aitestpilot.workbench.scenario;

import java.util.List;

public class ScenarioDesignerSummary {

    private List<ScenarioDefinition> scenarios;
    private List<ScenarioModuleDefinition> modules;
    private ScenarioDefinition selectedScenario;
    private List<ScenarioNodeLibraryItem> nodeLibrary;
    private List<ScenarioDslScriptRef> availableDslScripts;
    private List<ScenarioRecordingRef> availableRecordings;
    private List<ScenarioMetric> metrics;

    public ScenarioDesignerSummary() {
    }

    public ScenarioDesignerSummary(List<ScenarioDefinition> scenarios,
                                   List<ScenarioModuleDefinition> modules,
                                   ScenarioDefinition selectedScenario,
                                   List<ScenarioNodeLibraryItem> nodeLibrary,
                                   List<ScenarioDslScriptRef> availableDslScripts,
                                   List<ScenarioRecordingRef> availableRecordings,
                                   List<ScenarioMetric> metrics) {
        this.scenarios = scenarios;
        this.modules = modules;
        this.selectedScenario = selectedScenario;
        this.nodeLibrary = nodeLibrary;
        this.availableDslScripts = availableDslScripts;
        this.availableRecordings = availableRecordings;
        this.metrics = metrics;
    }

    public List<ScenarioDefinition> getScenarios() {
        return scenarios;
    }

    public void setScenarios(List<ScenarioDefinition> scenarios) {
        this.scenarios = scenarios;
    }

    public List<ScenarioModuleDefinition> getModules() {
        return modules;
    }

    public void setModules(List<ScenarioModuleDefinition> modules) {
        this.modules = modules;
    }

    public ScenarioDefinition getSelectedScenario() {
        return selectedScenario;
    }

    public void setSelectedScenario(ScenarioDefinition selectedScenario) {
        this.selectedScenario = selectedScenario;
    }

    public List<ScenarioNodeLibraryItem> getNodeLibrary() {
        return nodeLibrary;
    }

    public void setNodeLibrary(List<ScenarioNodeLibraryItem> nodeLibrary) {
        this.nodeLibrary = nodeLibrary;
    }

    public List<ScenarioDslScriptRef> getAvailableDslScripts() {
        return availableDslScripts;
    }

    public void setAvailableDslScripts(List<ScenarioDslScriptRef> availableDslScripts) {
        this.availableDslScripts = availableDslScripts;
    }

    public List<ScenarioRecordingRef> getAvailableRecordings() {
        return availableRecordings;
    }

    public void setAvailableRecordings(List<ScenarioRecordingRef> availableRecordings) {
        this.availableRecordings = availableRecordings;
    }

    public List<ScenarioMetric> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<ScenarioMetric> metrics) {
        this.metrics = metrics;
    }
}
