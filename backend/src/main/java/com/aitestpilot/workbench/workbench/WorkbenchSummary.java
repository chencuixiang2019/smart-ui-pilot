package com.aitestpilot.workbench.workbench;

import java.util.List;

public class WorkbenchSummary {

    private List<NavItem> navItems;
    private List<ProcessStep> processFlow;
    private List<Metric> metrics;
    private List<ExecutionTask> executionQueue;
    private QualityRisk qualityRisk;

    public WorkbenchSummary() {
    }

    public WorkbenchSummary(List<NavItem> navItems, List<ProcessStep> processFlow, List<Metric> metrics,
                            List<ExecutionTask> executionQueue, QualityRisk qualityRisk) {
        this.navItems = navItems;
        this.processFlow = processFlow;
        this.metrics = metrics;
        this.executionQueue = executionQueue;
        this.qualityRisk = qualityRisk;
    }

    public List<NavItem> getNavItems() {
        return navItems;
    }

    public void setNavItems(List<NavItem> navItems) {
        this.navItems = navItems;
    }

    public List<ProcessStep> getProcessFlow() {
        return processFlow;
    }

    public void setProcessFlow(List<ProcessStep> processFlow) {
        this.processFlow = processFlow;
    }

    public List<Metric> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<Metric> metrics) {
        this.metrics = metrics;
    }

    public List<ExecutionTask> getExecutionQueue() {
        return executionQueue;
    }

    public void setExecutionQueue(List<ExecutionTask> executionQueue) {
        this.executionQueue = executionQueue;
    }

    public QualityRisk getQualityRisk() {
        return qualityRisk;
    }

    public void setQualityRisk(QualityRisk qualityRisk) {
        this.qualityRisk = qualityRisk;
    }

    public static class NavItem {
        private String key;
        private String label;
        private String icon;
        private int count;
        private boolean available;

        public NavItem() {
        }

        public NavItem(String key, String label, String icon, int count, boolean available) {
            this.key = key;
            this.label = label;
            this.icon = icon;
            this.count = count;
            this.available = available;
        }

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getIcon() {
            return icon;
        }

        public void setIcon(String icon) {
            this.icon = icon;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }

        public boolean isAvailable() {
            return available;
        }

        public void setAvailable(boolean available) {
            this.available = available;
        }
    }

    public static class ProcessStep {
        private String key;
        private String title;
        private String description;
        private String targetPage;

        public ProcessStep() {
        }

        public ProcessStep(String key, String title, String description, String targetPage) {
            this.key = key;
            this.title = title;
            this.description = description;
            this.targetPage = targetPage;
        }

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getTargetPage() {
            return targetPage;
        }

        public void setTargetPage(String targetPage) {
            this.targetPage = targetPage;
        }
    }

    public static class Metric {
        private String label;
        private String value;
        private String detail;
        private String tone;

        public Metric() {
        }

        public Metric(String label, String value, String detail, String tone) {
            this.label = label;
            this.value = value;
            this.detail = detail;
            this.tone = tone;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getDetail() {
            return detail;
        }

        public void setDetail(String detail) {
            this.detail = detail;
        }

        public String getTone() {
            return tone;
        }

        public void setTone(String tone) {
            this.tone = tone;
        }
    }

    public static class ExecutionTask {
        private String appId;
        private String name;
        private String scenario;
        private String environment;
        private String status;
        private String statusTone;
        private String startTime;
        private String actionLabel;
        private String targetPage;

        public ExecutionTask() {
        }

        public ExecutionTask(String name, String scenario, String environment, String status, String statusTone,
                             String startTime, String actionLabel, String targetPage) {
            this(null, name, scenario, environment, status, statusTone, startTime, actionLabel, targetPage);
        }

        public ExecutionTask(String appId, String name, String scenario, String environment, String status,
                             String statusTone, String startTime, String actionLabel, String targetPage) {
            this.appId = appId;
            this.name = name;
            this.scenario = scenario;
            this.environment = environment;
            this.status = status;
            this.statusTone = statusTone;
            this.startTime = startTime;
            this.actionLabel = actionLabel;
            this.targetPage = targetPage;
        }

        public String getAppId() {
            return appId;
        }

        public void setAppId(String appId) {
            this.appId = appId;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getScenario() {
            return scenario;
        }

        public void setScenario(String scenario) {
            this.scenario = scenario;
        }

        public String getEnvironment() {
            return environment;
        }

        public void setEnvironment(String environment) {
            this.environment = environment;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getStatusTone() {
            return statusTone;
        }

        public void setStatusTone(String statusTone) {
            this.statusTone = statusTone;
        }

        public String getStartTime() {
            return startTime;
        }

        public void setStartTime(String startTime) {
            this.startTime = startTime;
        }

        public String getActionLabel() {
            return actionLabel;
        }

        public void setActionLabel(String actionLabel) {
            this.actionLabel = actionLabel;
        }

        public String getTargetPage() {
            return targetPage;
        }

        public void setTargetPage(String targetPage) {
            this.targetPage = targetPage;
        }
    }

    public static class QualityRisk {
        private List<DistributionItem> resultDistribution;
        private List<FailureItem> failureTop5;
        private double passRate;
        private int pendingReview;

        public QualityRisk() {
        }

        public QualityRisk(List<DistributionItem> resultDistribution, List<FailureItem> failureTop5,
                           double passRate, int pendingReview) {
            this.resultDistribution = resultDistribution;
            this.failureTop5 = failureTop5;
            this.passRate = passRate;
            this.pendingReview = pendingReview;
        }

        public List<DistributionItem> getResultDistribution() {
            return resultDistribution;
        }

        public void setResultDistribution(List<DistributionItem> resultDistribution) {
            this.resultDistribution = resultDistribution;
        }

        public List<FailureItem> getFailureTop5() {
            return failureTop5;
        }

        public void setFailureTop5(List<FailureItem> failureTop5) {
            this.failureTop5 = failureTop5;
        }

        public double getPassRate() {
            return passRate;
        }

        public void setPassRate(double passRate) {
            this.passRate = passRate;
        }

        public int getPendingReview() {
            return pendingReview;
        }

        public void setPendingReview(int pendingReview) {
            this.pendingReview = pendingReview;
        }
    }

    public static class DistributionItem {
        private String label;
        private int value;
        private String color;

        public DistributionItem() {
        }

        public DistributionItem(String label, int value, String color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public int getValue() {
            return value;
        }

        public void setValue(int value) {
            this.value = value;
        }

        public String getColor() {
            return color;
        }

        public void setColor(String color) {
            this.color = color;
        }
    }

    public static class FailureItem {
        private String name;
        private int count;
        private int percentage;

        public FailureItem() {
        }

        public FailureItem(String name, int count, int percentage) {
            this.name = name;
            this.count = count;
            this.percentage = percentage;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }

        public int getPercentage() {
            return percentage;
        }

        public void setPercentage(int percentage) {
            this.percentage = percentage;
        }
    }
}
