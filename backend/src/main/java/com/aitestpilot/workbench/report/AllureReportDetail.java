package com.aitestpilot.workbench.report;

import java.util.List;

public class AllureReportDetail {
    public String reportId;
    public String executionTaskId;
    public String scenarioId;
    public String scenarioName;
    public String scenarioContent;
    public String appId;
    public String appName;
    public String envId;
    public String environmentName;
    public String executor;
    public String status;
    public String statusLabel;
    public String statusTone;
    public String startTime;
    public String endTime;
    public String duration;
    public String passRate;
    public String screenshotRef;
    public String screenshotUrl;
    public String videoUrl;
    public ReportStatusCounts summary;
    public List<AllureSuite> suites;
    public List<AllureAttachment> attachments;

    public AllureReportDetail() {
    }

    public AllureReportDetail(String reportId, String executionTaskId, String scenarioId, String scenarioName,
                              String scenarioContent, String appId, String appName, String envId,
                              String environmentName, String executor, String status, String statusLabel,
                              String statusTone, String startTime, String endTime, String duration,
                              String passRate, String screenshotRef, String screenshotUrl, String videoUrl,
                              ReportStatusCounts summary, List<AllureSuite> suites,
                              List<AllureAttachment> attachments) {
        this.reportId = reportId;
        this.executionTaskId = executionTaskId;
        this.scenarioId = scenarioId;
        this.scenarioName = scenarioName;
        this.scenarioContent = scenarioContent;
        this.appId = appId;
        this.appName = appName;
        this.envId = envId;
        this.environmentName = environmentName;
        this.executor = executor;
        this.status = status;
        this.statusLabel = statusLabel;
        this.statusTone = statusTone;
        this.startTime = startTime;
        this.endTime = endTime;
        this.duration = duration;
        this.passRate = passRate;
        this.screenshotRef = screenshotRef;
        this.screenshotUrl = screenshotUrl;
        this.videoUrl = videoUrl;
        this.summary = summary;
        this.suites = suites;
        this.attachments = attachments;
    }

    public static class AllureSuite {
        public String id;
        public String name;
        public String subtitle;
        public ReportStatusCounts counts;
        public List<AllureSuiteGroup> groups;

        public AllureSuite() {
        }

        public AllureSuite(String id, String name, String subtitle, ReportStatusCounts counts,
                           List<AllureSuiteGroup> groups) {
            this.id = id;
            this.name = name;
            this.subtitle = subtitle;
            this.counts = counts;
            this.groups = groups;
        }
    }

    public static class AllureSuiteGroup {
        public String id;
        public String name;
        public String type;
        public String subtitle;
        public ReportStatusCounts counts;
        public List<AllureTestCase> cases;

        public AllureSuiteGroup() {
        }

        public AllureSuiteGroup(String id, String name, String type, String subtitle, ReportStatusCounts counts,
                                List<AllureTestCase> cases) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.subtitle = subtitle;
            this.counts = counts;
            this.cases = cases;
        }
    }

    public static class AllureTestCase {
        public String id;
        public String name;
        public String fullName;
        public String status;
        public String statusText;
        public String tone;
        public String duration;
        public String reason;
        public List<AllureStep> steps;
        public List<AllureAttachment> attachments;
        public List<AllureParameter> parameters;

        public AllureTestCase() {
        }

        public AllureTestCase(String id, String name, String fullName, String status, String statusText,
                              String tone, String duration, String reason, List<AllureStep> steps,
                              List<AllureAttachment> attachments, List<AllureParameter> parameters) {
            this.id = id;
            this.name = name;
            this.fullName = fullName;
            this.status = status;
            this.statusText = statusText;
            this.tone = tone;
            this.duration = duration;
            this.reason = reason;
            this.steps = steps;
            this.attachments = attachments;
            this.parameters = parameters;
        }
    }

    public static class AllureStep {
        public String id;
        public int stepNo;
        public String name;
        public String action;
        public String status;
        public String statusText;
        public String tone;
        public String duration;
        public String screenshotRef;
        public String screenshotUrl;
        public String errorMessage;

        public AllureStep() {
        }

        public AllureStep(String id, int stepNo, String name, String action, String status, String statusText,
                          String tone, String duration, String screenshotRef, String screenshotUrl,
                          String errorMessage) {
            this.id = id;
            this.stepNo = stepNo;
            this.name = name;
            this.action = action;
            this.status = status;
            this.statusText = statusText;
            this.tone = tone;
            this.duration = duration;
            this.screenshotRef = screenshotRef;
            this.screenshotUrl = screenshotUrl;
            this.errorMessage = errorMessage;
        }
    }

    public static class AllureAttachment {
        public String name;
        public String type;
        public String ref;
        public String url;
        public String content;

        public AllureAttachment() {
        }

        public AllureAttachment(String name, String type, String ref, String url, String content) {
            this.name = name;
            this.type = type;
            this.ref = ref;
            this.url = url;
            this.content = content;
        }
    }

    public static class AllureParameter {
        public String name;
        public String value;

        public AllureParameter() {
        }

        public AllureParameter(String name, String value) {
            this.name = name;
            this.value = value;
        }
    }
}
