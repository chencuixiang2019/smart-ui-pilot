package com.aitestpilot.workbench.execution;

import java.util.List;

public class ExecutionCenterSummary {

    private List<ExecutionTab> tabs;
    private List<ExecutionMetric> metrics;
    private List<ExecutionTask> tasks;
    private ExecutionTask selectedTask;
    private List<ExecutionOption> appOptions;
    private List<ExecutionOption> environmentOptions;
    private List<ExecutionOption> scenarioOptions;
    private List<ExecutionOption> executorOptions;

    public ExecutionCenterSummary() {
    }

    public ExecutionCenterSummary(List<ExecutionTab> tabs, List<ExecutionMetric> metrics, List<ExecutionTask> tasks,
                                  ExecutionTask selectedTask, List<ExecutionOption> appOptions,
                                  List<ExecutionOption> environmentOptions, List<ExecutionOption> scenarioOptions,
                                  List<ExecutionOption> executorOptions) {
        this.tabs = tabs;
        this.metrics = metrics;
        this.tasks = tasks;
        this.selectedTask = selectedTask;
        this.appOptions = appOptions;
        this.environmentOptions = environmentOptions;
        this.scenarioOptions = scenarioOptions;
        this.executorOptions = executorOptions;
    }

    public List<ExecutionTab> getTabs() {
        return tabs;
    }

    public void setTabs(List<ExecutionTab> tabs) {
        this.tabs = tabs;
    }

    public List<ExecutionMetric> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<ExecutionMetric> metrics) {
        this.metrics = metrics;
    }

    public List<ExecutionTask> getTasks() {
        return tasks;
    }

    public void setTasks(List<ExecutionTask> tasks) {
        this.tasks = tasks;
    }

    public ExecutionTask getSelectedTask() {
        return selectedTask;
    }

    public void setSelectedTask(ExecutionTask selectedTask) {
        this.selectedTask = selectedTask;
    }

    public List<ExecutionOption> getAppOptions() {
        return appOptions;
    }

    public void setAppOptions(List<ExecutionOption> appOptions) {
        this.appOptions = appOptions;
    }

    public List<ExecutionOption> getEnvironmentOptions() {
        return environmentOptions;
    }

    public void setEnvironmentOptions(List<ExecutionOption> environmentOptions) {
        this.environmentOptions = environmentOptions;
    }

    public List<ExecutionOption> getScenarioOptions() {
        return scenarioOptions;
    }

    public void setScenarioOptions(List<ExecutionOption> scenarioOptions) {
        this.scenarioOptions = scenarioOptions;
    }

    public List<ExecutionOption> getExecutorOptions() {
        return executorOptions;
    }

    public void setExecutorOptions(List<ExecutionOption> executorOptions) {
        this.executorOptions = executorOptions;
    }
}
