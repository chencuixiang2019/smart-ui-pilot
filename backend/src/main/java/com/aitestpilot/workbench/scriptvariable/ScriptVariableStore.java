package com.aitestpilot.workbench.scriptvariable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class ScriptVariableStore {

    private int counter = 100;
    private List<ScriptVariable> variables = new ArrayList<ScriptVariable>();
    private Map<String, String> bindingValues = new LinkedHashMap<String, String>();

    public int getCounter() {
        return counter;
    }

    public void setCounter(int counter) {
        this.counter = counter;
    }

    public List<ScriptVariable> getVariables() {
        return variables;
    }

    public void setVariables(List<ScriptVariable> variables) {
        this.variables = variables;
    }

    public Map<String, String> getBindingValues() {
        return bindingValues;
    }

    public void setBindingValues(Map<String, String> bindingValues) {
        this.bindingValues = bindingValues;
    }
}
