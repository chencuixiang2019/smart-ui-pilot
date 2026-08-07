package com.aitestpilot.workbench.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TestDataset {

    private String id;
    private String name;
    private String type;
    private int recordCount;
    private String reference;
    private String owner;
    private String status;
    private String statusTone;
    private String updatedAt;
    private String importStatus;
    private String aiStatus;
    private int generatedCount;
    private List<Map<String, Object>> previewRecords = new ArrayList<Map<String, Object>>();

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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(int recordCount) {
        this.recordCount = recordCount;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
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

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getImportStatus() {
        return importStatus;
    }

    public void setImportStatus(String importStatus) {
        this.importStatus = importStatus;
    }

    public String getAiStatus() {
        return aiStatus;
    }

    public void setAiStatus(String aiStatus) {
        this.aiStatus = aiStatus;
    }

    public int getGeneratedCount() {
        return generatedCount;
    }

    public void setGeneratedCount(int generatedCount) {
        this.generatedCount = generatedCount;
    }

    public List<Map<String, Object>> getPreviewRecords() {
        return previewRecords;
    }

    public void setPreviewRecords(List<Map<String, Object>> previewRecords) {
        this.previewRecords = previewRecords;
    }
}
