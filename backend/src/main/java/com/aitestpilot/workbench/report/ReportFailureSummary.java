package com.aitestpilot.workbench.report;

import java.util.List;

public class ReportFailureSummary {
    public List<ReportFailureItem> items;
    public int totalFailures;
    public String topFailureType;

    public ReportFailureSummary() {
    }

    public ReportFailureSummary(List<ReportFailureItem> items, int totalFailures, String topFailureType) {
        this.items = items;
        this.totalFailures = totalFailures;
        this.topFailureType = topFailureType;
    }
}
