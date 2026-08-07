package com.aitestpilot.workbench.assertion;

import java.util.ArrayList;
import java.util.List;

public class AssertionCenterSummary {

    private List<AssertionTab> tabs = new ArrayList<AssertionTab>();
    private List<AssertionMetric> metrics = new ArrayList<AssertionMetric>();
    private List<AssertionRule> rules = new ArrayList<AssertionRule>();
    private AssertionRule selectedRule;
    private List<AssertionTypeOption> typeOptions = new ArrayList<AssertionTypeOption>();

    public AssertionCenterSummary() {
    }

    public AssertionCenterSummary(List<AssertionTab> tabs, List<AssertionMetric> metrics,
                                  List<AssertionRule> rules, AssertionRule selectedRule,
                                  List<AssertionTypeOption> typeOptions) {
        this.tabs = tabs;
        this.metrics = metrics;
        this.rules = rules;
        this.selectedRule = selectedRule;
        this.typeOptions = typeOptions;
    }

    public List<AssertionTab> getTabs() {
        return tabs;
    }

    public void setTabs(List<AssertionTab> tabs) {
        this.tabs = tabs;
    }

    public List<AssertionMetric> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<AssertionMetric> metrics) {
        this.metrics = metrics;
    }

    public List<AssertionRule> getRules() {
        return rules;
    }

    public void setRules(List<AssertionRule> rules) {
        this.rules = rules;
    }

    public AssertionRule getSelectedRule() {
        return selectedRule;
    }

    public void setSelectedRule(AssertionRule selectedRule) {
        this.selectedRule = selectedRule;
    }

    public List<AssertionTypeOption> getTypeOptions() {
        return typeOptions;
    }

    public void setTypeOptions(List<AssertionTypeOption> typeOptions) {
        this.typeOptions = typeOptions;
    }
}
