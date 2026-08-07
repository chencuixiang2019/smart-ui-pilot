package com.aitestpilot.workbench.usermanagement;

public class PasswordResetResult {
    private String userId;
    private String temporaryPassword;
    private boolean mustChangePassword;

    public PasswordResetResult() {}
    public PasswordResetResult(String userId, String temporaryPassword, boolean mustChangePassword) {
        this.userId = userId;
        this.temporaryPassword = temporaryPassword;
        this.mustChangePassword = mustChangePassword;
    }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTemporaryPassword() { return temporaryPassword; }
    public void setTemporaryPassword(String temporaryPassword) { this.temporaryPassword = temporaryPassword; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
}
