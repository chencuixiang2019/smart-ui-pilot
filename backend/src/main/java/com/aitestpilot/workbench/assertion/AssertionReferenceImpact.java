package com.aitestpilot.workbench.assertion;

import java.util.ArrayList;
import java.util.List;

public class AssertionReferenceImpact {

    private String assertionId;
    private int totalReferences;
    private boolean deletable;
    private String warning;
    private List<AssertionReference> references = new ArrayList<AssertionReference>();

    public String getAssertionId() {
        return assertionId;
    }

    public void setAssertionId(String assertionId) {
        this.assertionId = assertionId;
    }

    public int getTotalReferences() {
        return totalReferences;
    }

    public void setTotalReferences(int totalReferences) {
        this.totalReferences = totalReferences;
    }

    public boolean isDeletable() {
        return deletable;
    }

    public void setDeletable(boolean deletable) {
        this.deletable = deletable;
    }

    public String getWarning() {
        return warning;
    }

    public void setWarning(String warning) {
        this.warning = warning;
    }

    public List<AssertionReference> getReferences() {
        return references;
    }

    public void setReferences(List<AssertionReference> references) {
        this.references = references;
    }
}
