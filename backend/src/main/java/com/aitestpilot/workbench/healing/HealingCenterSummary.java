package com.aitestpilot.workbench.healing;

import java.util.List;

public class HealingCenterSummary {

    private List<HealingTab> tabs;
    private List<HealingMetric> metrics;
    private List<HealingRecord> records;
    private HealingRecord selectedRecord;

    public HealingCenterSummary() {
    }

    public HealingCenterSummary(List<HealingTab> tabs, List<HealingMetric> metrics,
                                List<HealingRecord> records, HealingRecord selectedRecord) {
        this.tabs = tabs;
        this.metrics = metrics;
        this.records = records;
        this.selectedRecord = selectedRecord;
    }

    public List<HealingTab> getTabs() {
        return tabs;
    }

    public void setTabs(List<HealingTab> tabs) {
        this.tabs = tabs;
    }

    public List<HealingMetric> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<HealingMetric> metrics) {
        this.metrics = metrics;
    }

    public List<HealingRecord> getRecords() {
        return records;
    }

    public void setRecords(List<HealingRecord> records) {
        this.records = records;
    }

    public HealingRecord getSelectedRecord() {
        return selectedRecord;
    }

    public void setSelectedRecord(HealingRecord selectedRecord) {
        this.selectedRecord = selectedRecord;
    }
}
