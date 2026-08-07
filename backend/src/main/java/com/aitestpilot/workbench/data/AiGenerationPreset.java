package com.aitestpilot.workbench.data;

public class AiGenerationPreset {

    private String targetDatasetId;
    private String businessObject;
    private int generateCount;
    private String dataType;
    private String fieldDescription;

    public AiGenerationPreset() {
    }

    public AiGenerationPreset(String targetDatasetId, String businessObject, int generateCount,
                              String dataType, String fieldDescription) {
        this.targetDatasetId = targetDatasetId;
        this.businessObject = businessObject;
        this.generateCount = generateCount;
        this.dataType = dataType;
        this.fieldDescription = fieldDescription;
    }

    public String getTargetDatasetId() {
        return targetDatasetId;
    }

    public void setTargetDatasetId(String targetDatasetId) {
        this.targetDatasetId = targetDatasetId;
    }

    public String getBusinessObject() {
        return businessObject;
    }

    public void setBusinessObject(String businessObject) {
        this.businessObject = businessObject;
    }

    public int getGenerateCount() {
        return generateCount;
    }

    public void setGenerateCount(int generateCount) {
        this.generateCount = generateCount;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public String getFieldDescription() {
        return fieldDescription;
    }

    public void setFieldDescription(String fieldDescription) {
        this.fieldDescription = fieldDescription;
    }
}
