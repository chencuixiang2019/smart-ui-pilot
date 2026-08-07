package com.aitestpilot.workbench.dsl;

import java.util.ArrayList;
import java.util.List;

public class DslDesignerSummary {

    private List<DslScript> scripts = new ArrayList<DslScript>();
    private DslScript selectedScript;
    private List<DslLibraryGroup> componentLibrary = new ArrayList<DslLibraryGroup>();
    private List<DslVariable> variables = new ArrayList<DslVariable>();
    private List<DslDataset> datasets = new ArrayList<DslDataset>();
    private List<DslAssertion> assertions = new ArrayList<DslAssertion>();

    public DslDesignerSummary() {
    }

    public DslDesignerSummary(List<DslScript> scripts, DslScript selectedScript,
                              List<DslLibraryGroup> componentLibrary, List<DslVariable> variables,
                              List<DslDataset> datasets, List<DslAssertion> assertions) {
        this.scripts = scripts;
        this.selectedScript = selectedScript;
        this.componentLibrary = componentLibrary;
        this.variables = variables;
        this.datasets = datasets;
        this.assertions = assertions;
    }

    public List<DslScript> getScripts() {
        return scripts;
    }

    public void setScripts(List<DslScript> scripts) {
        this.scripts = scripts;
    }

    public DslScript getSelectedScript() {
        return selectedScript;
    }

    public void setSelectedScript(DslScript selectedScript) {
        this.selectedScript = selectedScript;
    }

    public List<DslLibraryGroup> getComponentLibrary() {
        return componentLibrary;
    }

    public void setComponentLibrary(List<DslLibraryGroup> componentLibrary) {
        this.componentLibrary = componentLibrary;
    }

    public List<DslVariable> getVariables() {
        return variables;
    }

    public void setVariables(List<DslVariable> variables) {
        this.variables = variables;
    }

    public List<DslDataset> getDatasets() {
        return datasets;
    }

    public void setDatasets(List<DslDataset> datasets) {
        this.datasets = datasets;
    }

    public List<DslAssertion> getAssertions() {
        return assertions;
    }

    public void setAssertions(List<DslAssertion> assertions) {
        this.assertions = assertions;
    }
}
