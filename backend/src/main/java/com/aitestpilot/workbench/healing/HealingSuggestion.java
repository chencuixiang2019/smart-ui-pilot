package com.aitestpilot.workbench.healing;

public class HealingSuggestion {

    private String id;
    private String title;
    private String description;
    private int confidence;
    private boolean autoApplicable;
    private String originalSelector;
    private String recommendedSelector;
    private String action;
    private String status;
    private String statusTone;

    public HealingSuggestion() {
    }

    public HealingSuggestion(String id, String title, String description, int confidence, boolean autoApplicable,
                             String originalSelector, String recommendedSelector, String action, String status,
                             String statusTone) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.confidence = confidence;
        this.autoApplicable = autoApplicable;
        this.originalSelector = originalSelector;
        this.recommendedSelector = recommendedSelector;
        this.action = action;
        this.status = status;
        this.statusTone = statusTone;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getConfidence() {
        return confidence;
    }

    public void setConfidence(int confidence) {
        this.confidence = confidence;
    }

    public boolean isAutoApplicable() {
        return autoApplicable;
    }

    public void setAutoApplicable(boolean autoApplicable) {
        this.autoApplicable = autoApplicable;
    }

    public String getOriginalSelector() {
        return originalSelector;
    }

    public void setOriginalSelector(String originalSelector) {
        this.originalSelector = originalSelector;
    }

    public String getRecommendedSelector() {
        return recommendedSelector;
    }

    public void setRecommendedSelector(String recommendedSelector) {
        this.recommendedSelector = recommendedSelector;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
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
}
