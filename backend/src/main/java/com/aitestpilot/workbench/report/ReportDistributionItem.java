package com.aitestpilot.workbench.report;

public class ReportDistributionItem {
    public String label;
    public int value;
    public double percentage;
    public String color;

    public ReportDistributionItem() {
    }

    public ReportDistributionItem(String label, int value, double percentage, String color) {
        this.label = label;
        this.value = value;
        this.percentage = percentage;
        this.color = color;
    }
}
