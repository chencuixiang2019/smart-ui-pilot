package com.aitestpilot.workbench.report;

public class ReportTrendPoint {
    public String date;
    public int total;
    public int passed;
    public int failed;
    public double passRate;

    public ReportTrendPoint() {
    }

    public ReportTrendPoint(String date, int total, int passed, int failed, double passRate) {
        this.date = date;
        this.total = total;
        this.passed = passed;
        this.failed = failed;
        this.passRate = passRate;
    }
}
