package com.aitestpilot.workbench.authstate;

public class AuthStateScriptExecution {

    private final boolean success;
    private final String message;

    private AuthStateScriptExecution(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static AuthStateScriptExecution success() {
        return new AuthStateScriptExecution(true, "登录脚本执行完成");
    }

    public static AuthStateScriptExecution failed(String message) {
        return new AuthStateScriptExecution(false, message);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
