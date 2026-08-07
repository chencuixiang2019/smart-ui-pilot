package com.aitestpilot.workbench.report;

public class ReportMetric {
    public String label;
    public String value;
    public String detail;
    public String tone;

    public ReportMetric() {
    }

    public ReportMetric(String label, String value, String detail, String tone) {
        this.label = label;
        this.value = value;
        this.detail = detail;
        this.tone = tone;
    }
}
