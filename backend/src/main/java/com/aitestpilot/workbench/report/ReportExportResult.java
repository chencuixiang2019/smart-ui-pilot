package com.aitestpilot.workbench.report;

public class ReportExportResult {
    public String exportId;
    public String format;
    public String status;
    public String fileName;
    public String downloadUrl;
    public String message;
    public String createdAt;

    public ReportExportResult() {
    }

    public ReportExportResult(String exportId, String format, String status, String fileName,
                              String downloadUrl, String message, String createdAt) {
        this.exportId = exportId;
        this.format = format;
        this.status = status;
        this.fileName = fileName;
        this.downloadUrl = downloadUrl;
        this.message = message;
        this.createdAt = createdAt;
    }
}
