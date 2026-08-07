package com.aitestpilot.workbench.assertion;

import java.util.ArrayList;
import java.util.List;

public class AssertionValidationResult {

    private boolean valid;
    private String validationStatus;
    private List<String> errors = new ArrayList<String>();
    private String preview;

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }

    public String getPreview() {
        return preview;
    }

    public void setPreview(String preview) {
        this.preview = preview;
    }
}
