package com.aitestpilot.workbench.healing;

public class HealingAutoRepairRequest {

    private int minConfidence;
    private boolean autoVerify;

    public int getMinConfidence() {
        return minConfidence;
    }

    public void setMinConfidence(int minConfidence) {
        this.minConfidence = minConfidence;
    }

    public boolean isAutoVerify() {
        return autoVerify;
    }

    public void setAutoVerify(boolean autoVerify) {
        this.autoVerify = autoVerify;
    }
}
