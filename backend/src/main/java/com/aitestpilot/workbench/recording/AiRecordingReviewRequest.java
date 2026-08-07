package com.aitestpilot.workbench.recording;

public class AiRecordingReviewRequest {

    private String reviewStatus;
    private String comment;

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
