package com.aitestpilot.workbench.authstate;

public class AuthStateValidation {

    private final boolean valid;
    private final String stage;
    private final String message;
    private final String finalUrl;

    private AuthStateValidation(boolean valid, String stage, String message, String finalUrl) {
        this.valid = valid;
        this.stage = stage;
        this.message = message;
        this.finalUrl = finalUrl;
    }

    public static AuthStateValidation success(String finalUrl) {
        return new AuthStateValidation(true, "complete", "登录态验证通过", finalUrl);
    }

    public static AuthStateValidation failed(String stage, String message, String finalUrl) {
        return new AuthStateValidation(false, stage, message, finalUrl);
    }

    public boolean isValid() {
        return valid;
    }

    public String getStage() {
        return stage;
    }

    public String getMessage() {
        return message;
    }

    public String getFinalUrl() {
        return finalUrl;
    }
}
