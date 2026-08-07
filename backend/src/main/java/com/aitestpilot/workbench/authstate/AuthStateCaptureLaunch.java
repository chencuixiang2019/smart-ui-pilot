package com.aitestpilot.workbench.authstate;

public class AuthStateCaptureLaunch {

    private final String status;
    private final String command;
    private final String message;

    public AuthStateCaptureLaunch(String status, String command, String message) {
        this.status = status;
        this.command = command;
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public String getCommand() {
        return command;
    }

    public String getMessage() {
        return message;
    }
}
