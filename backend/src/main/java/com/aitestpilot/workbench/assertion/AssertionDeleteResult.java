package com.aitestpilot.workbench.assertion;

public class AssertionDeleteResult {

    private String ruleId;
    private boolean deleted;
    private String message;

    public AssertionDeleteResult() {
    }

    public AssertionDeleteResult(String ruleId, boolean deleted, String message) {
        this.ruleId = ruleId;
        this.deleted = deleted;
        this.message = message;
    }

    public String getRuleId() {
        return ruleId;
    }

    public void setRuleId(String ruleId) {
        this.ruleId = ruleId;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
