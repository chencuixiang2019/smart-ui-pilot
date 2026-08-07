package com.aitestpilot.workbench.recording;

public class AiVisionLaunch {

    private final String status;
    private final String command;
    private final String message;
    private final String scriptPath;
    private final String logPath;

    private AiVisionLaunch(String status, String command, String message, String scriptPath, String logPath) {
        this.status = status;
        this.command = command;
        this.message = message;
        this.scriptPath = scriptPath;
        this.logPath = logPath;
    }

    public static AiVisionLaunch started(String command, String message, String scriptPath, String logPath) {
        return new AiVisionLaunch("started", command, message, scriptPath, logPath);
    }

    public static AiVisionLaunch blocked(String message) {
        return new AiVisionLaunch("blocked", "", message, "", "");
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

    public String getScriptPath() {
        return scriptPath;
    }

    public String getLogPath() {
        return logPath;
    }
}
