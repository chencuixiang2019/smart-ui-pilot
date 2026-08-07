package com.aitestpilot.workbench.dsl;

public class DslAssertion {

    private String name;
    private String type;
    private String expression;

    public DslAssertion() {
    }

    public DslAssertion(String name, String type, String expression) {
        this.name = name;
        this.type = type;
        this.expression = expression;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getExpression() {
        return expression;
    }

    public void setExpression(String expression) {
        this.expression = expression;
    }
}
