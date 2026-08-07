package com.aitestpilot.workbench.report;

import java.util.List;

public class ReportFilterOptions {
    public List<ReportOption> dateRangeOptions;
    public List<ReportOption> appOptions;
    public List<ReportOption> envOptions;
    public List<ReportOption> scenarioOptions;
    public List<ReportOption> statusOptions;

    public ReportFilterOptions() {
    }

    public ReportFilterOptions(List<ReportOption> dateRangeOptions, List<ReportOption> appOptions,
                               List<ReportOption> envOptions, List<ReportOption> scenarioOptions,
                               List<ReportOption> statusOptions) {
        this.dateRangeOptions = dateRangeOptions;
        this.appOptions = appOptions;
        this.envOptions = envOptions;
        this.scenarioOptions = scenarioOptions;
        this.statusOptions = statusOptions;
    }
}
