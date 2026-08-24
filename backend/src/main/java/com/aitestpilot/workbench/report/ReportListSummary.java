package com.aitestpilot.workbench.report;

import java.util.List;

public class ReportListSummary {
    public List<ReportListItem> items;
    public int total;
    public ReportFilterOptions filterOptions;
    public ReportStatusCounts statusCounts;

    public ReportListSummary() {
    }

    public ReportListSummary(List<ReportListItem> items, ReportFilterOptions filterOptions,
                             ReportStatusCounts statusCounts) {
        this.items = items;
        this.total = items == null ? 0 : items.size();
        this.filterOptions = filterOptions;
        this.statusCounts = statusCounts;
    }
}
