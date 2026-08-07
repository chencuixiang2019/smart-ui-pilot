package com.aitestpilot.workbench.dsl;

public class DslScriptVersion {

    private String versionNo;
    private String scriptId;
    private String content;
    private String comment;
    private String createdAt;
    private String createdBy;

    public DslScriptVersion() {
    }

    public DslScriptVersion(String versionNo, String scriptId, String content, String comment, String createdAt, String createdBy) {
        this.versionNo = versionNo;
        this.scriptId = scriptId;
        this.content = content;
        this.comment = comment;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public String getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(String versionNo) {
        this.versionNo = versionNo;
    }

    public String getScriptId() {
        return scriptId;
    }

    public void setScriptId(String scriptId) {
        this.scriptId = scriptId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
}
