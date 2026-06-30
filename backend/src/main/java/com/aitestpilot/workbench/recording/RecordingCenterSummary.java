package com.aitestpilot.workbench.recording;

import java.util.List;

public class RecordingCenterSummary {

    private List<Metric> metrics;
    private List<RecordingSession> recordings;
    private RecordingSession selectedRecording;

    public RecordingCenterSummary() {
    }

    public RecordingCenterSummary(List<Metric> metrics, List<RecordingSession> recordings,
                                  RecordingSession selectedRecording) {
        this.metrics = metrics;
        this.recordings = recordings;
        this.selectedRecording = selectedRecording;
    }

    public List<Metric> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<Metric> metrics) {
        this.metrics = metrics;
    }

    public List<RecordingSession> getRecordings() {
        return recordings;
    }

    public void setRecordings(List<RecordingSession> recordings) {
        this.recordings = recordings;
    }

    public RecordingSession getSelectedRecording() {
        return selectedRecording;
    }

    public void setSelectedRecording(RecordingSession selectedRecording) {
        this.selectedRecording = selectedRecording;
    }

    public static class Metric {
        private String label;
        private String value;
        private String detail;
        private String tone;

        public Metric() {
        }

        public Metric(String label, String value, String detail, String tone) {
            this.label = label;
            this.value = value;
            this.detail = detail;
            this.tone = tone;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getDetail() {
            return detail;
        }

        public void setDetail(String detail) {
            this.detail = detail;
        }

        public String getTone() {
            return tone;
        }

        public void setTone(String tone) {
            this.tone = tone;
        }
    }
}
