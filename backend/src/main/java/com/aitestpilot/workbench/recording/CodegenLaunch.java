package com.aitestpilot.workbench.recording;

public class CodegenLaunch {

    private String launchUrl;
    private String command;
    private String status;
    private String message;

    public CodegenLaunch() {
    }

    public CodegenLaunch(String launchUrl, String command, String status, String message) {
        this.launchUrl = launchUrl;
        this.command = command;
        this.status = status;
        this.message = message;
    }

    public static CodegenLaunch started(String launchUrl, String command, String message) {
        return new CodegenLaunch(launchUrl, command, "started", message);
    }

    public String getLaunchUrl() {
        return launchUrl;
    }

    public void setLaunchUrl(String launchUrl) {
        this.launchUrl = launchUrl;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
