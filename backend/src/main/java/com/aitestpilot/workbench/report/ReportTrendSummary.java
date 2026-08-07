package com.aitestpilot.workbench.report;

import java.util.List;

public class ReportTrendSummary {
    public List<ReportTrendPoint> points;
    public String summary;
    public int maxTotal;
    public double latestPassRate;

    public ReportTrendSummary() {
    }

    public ReportTrendSummary(List<ReportTrendPoint> points, String summary, int maxTotal, double latestPassRate) {
        this.points = points;
        this.summary = summary;
        this.maxTotal = maxTotal;
        this.latestPassRate = latestPassRate;
    }
}
