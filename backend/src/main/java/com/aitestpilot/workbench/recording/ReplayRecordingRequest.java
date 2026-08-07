package com.aitestpilot.workbench.recording;

import java.util.LinkedHashMap;
import java.util.Map;

public class ReplayRecordingRequest {

    private Map<String, String> runtimeValues = new LinkedHashMap<String, String>();
    private boolean useAuthPrecondition = true;

    public Map<String, String> getRuntimeValues() {
        return runtimeValues;
    }

    public void setRuntimeValues(Map<String, String> runtimeValues) {
        this.runtimeValues = runtimeValues;
    }

    public boolean isUseAuthPrecondition() {
        return useAuthPrecondition;
    }

    public void setUseAuthPrecondition(boolean useAuthPrecondition) {
        this.useAuthPrecondition = useAuthPrecondition;
    }
}
