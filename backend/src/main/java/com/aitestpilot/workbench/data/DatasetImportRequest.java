package com.aitestpilot.workbench.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DatasetImportRequest {

    private String sourceType;
    private List<Map<String, Object>> records = new ArrayList<Map<String, Object>>();

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public List<Map<String, Object>> getRecords() {
        return records;
    }

    public void setRecords(List<Map<String, Object>> records) {
        this.records = records;
    }
}
