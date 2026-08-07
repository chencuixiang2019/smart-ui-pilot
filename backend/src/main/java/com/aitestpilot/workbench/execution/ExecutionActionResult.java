package com.aitestpilot.workbench.execution;

public class ExecutionActionResult {

    private String taskId;
    private String status;
    private String statusLabel;
    private String message;
    private int progress;

    public ExecutionActionResult() {
    }

    public ExecutionActionResult(String taskId, String status, String statusLabel, String message, int progress) {
        this.taskId = taskId;
        this.status = status;
        this.statusLabel = statusLabel;
        this.message = message;
        this.progress = progress;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }
}
