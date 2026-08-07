package com.aitestpilot.workbench.dsl;

import java.util.ArrayList;
import java.util.List;

public class DslScript {

    private String id;
    private String name;
    private String recordingId;
    private String sourceType;
    private String format;
    private String content;
    private String status;
    private String statusTone;
    private int stepCount;
    private String validationStatus;
    private List<String> validationErrors = new ArrayList<String>();
    private String debugStatus;
    private List<String> debugLogs = new ArrayList<String>();
    private DslEvidence evidence;
    private String publishStatus;
    private String currentVersion;
    private String owner;
    private int linkedScenarioCount;
    private String createdAt;
    private String updatedAt;
    private List<DslScriptVersion> versions = new ArrayList<DslScriptVersion>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRecordingId() {
        return recordingId;
    }

    public void setRecordingId(String recordingId) {
        this.recordingId = recordingId;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusTone() {
        return statusTone;
    }

    public void setStatusTone(String statusTone) {
        this.statusTone = statusTone;
    }

    public int getStepCount() {
        return stepCount;
    }

    public void setStepCount(int stepCount) {
        this.stepCount = stepCount;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }

    public void setValidationErrors(List<String> validationErrors) {
        this.validationErrors = validationErrors;
    }

    public String getDebugStatus() {
        return debugStatus;
    }

    public void setDebugStatus(String debugStatus) {
        this.debugStatus = debugStatus;
    }

    public List<String> getDebugLogs() {
        return debugLogs;
    }

    public void setDebugLogs(List<String> debugLogs) {
        this.debugLogs = debugLogs;
    }

    public DslEvidence getEvidence() {
        return evidence;
    }

    public void setEvidence(DslEvidence evidence) {
        this.evidence = evidence;
    }

    public String getPublishStatus() {
        return publishStatus;
    }

    public void setPublishStatus(String publishStatus) {
        this.publishStatus = publishStatus;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public int getLinkedScenarioCount() {
        return linkedScenarioCount;
    }

    public void setLinkedScenarioCount(int linkedScenarioCount) {
        this.linkedScenarioCount = linkedScenarioCount;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<DslScriptVersion> getVersions() {
        return versions;
    }

    public void setVersions(List<DslScriptVersion> versions) {
        this.versions = versions;
    }
}
