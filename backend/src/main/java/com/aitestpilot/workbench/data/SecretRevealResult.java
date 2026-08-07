package com.aitestpilot.workbench.data;

public class SecretRevealResult {

    private String secretValue;
    private String auditLogId;
    private String visibleUntil;

    public SecretRevealResult() {
    }

    public SecretRevealResult(String secretValue, String auditLogId, String visibleUntil) {
        this.secretValue = secretValue;
        this.auditLogId = auditLogId;
        this.visibleUntil = visibleUntil;
    }

    public String getSecretValue() {
        return secretValue;
    }

    public void setSecretValue(String secretValue) {
        this.secretValue = secretValue;
    }

    public String getAuditLogId() {
        return auditLogId;
    }

    public void setAuditLogId(String auditLogId) {
        this.auditLogId = auditLogId;
    }

    public String getVisibleUntil() {
        return visibleUntil;
    }

    public void setVisibleUntil(String visibleUntil) {
        this.visibleUntil = visibleUntil;
    }
}
