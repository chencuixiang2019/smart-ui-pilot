package com.aitestpilot.workbench.recording;

public class ReplayLaunch {

    private String command;
    private String status;
    private String message;
    private String scriptPath;
    private String finalScreenshotRef;
    private String finalScreenshotDataUrl;
    private String videoPath;
    private String logText;

    public ReplayLaunch() {
    }

    public ReplayLaunch(String command, String status, String message, String scriptPath) {
        this.command = command;
        this.status = status;
        this.message = message;
        this.scriptPath = scriptPath;
    }

    public static ReplayLaunch started(String command, String message, String scriptPath) {
        return new ReplayLaunch(command, "started", message, scriptPath);
    }

    public ReplayLaunch withFinalScreenshot(String finalScreenshotRef, String finalScreenshotDataUrl) {
        this.finalScreenshotRef = finalScreenshotRef;
        this.finalScreenshotDataUrl = finalScreenshotDataUrl;
        return this;
    }

    public ReplayLaunch withVideoPath(String videoPath) {
        this.videoPath = videoPath;
        return this;
    }

    public ReplayLaunch withLogText(String logText) {
        this.logText = logText;
        return this;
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

    public String getScriptPath() {
        return scriptPath;
    }

    public void setScriptPath(String scriptPath) {
        this.scriptPath = scriptPath;
    }

    public String getFinalScreenshotRef() {
        return finalScreenshotRef;
    }

    public void setFinalScreenshotRef(String finalScreenshotRef) {
        this.finalScreenshotRef = finalScreenshotRef;
    }

    public String getFinalScreenshotDataUrl() {
        return finalScreenshotDataUrl;
    }

    public void setFinalScreenshotDataUrl(String finalScreenshotDataUrl) {
        this.finalScreenshotDataUrl = finalScreenshotDataUrl;
    }

    public String getVideoPath() {
        return videoPath;
    }

    public void setVideoPath(String videoPath) {
        this.videoPath = videoPath;
    }

    public String getLogText() {
        return logText;
    }

    public void setLogText(String logText) {
        this.logText = logText;
    }
}
