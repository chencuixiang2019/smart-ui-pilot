package com.aitestpilot.workbench.report;

public class ReportStatusCounts {
    public int total;
    public int passed;
    public int failed;
    public int broken;
    public int skipped;

    public ReportStatusCounts() {
    }

    public ReportStatusCounts(int total, int passed, int failed, int broken, int skipped) {
        this.total = total;
        this.passed = passed;
        this.failed = failed;
        this.broken = broken;
        this.skipped = skipped;
    }
}
