package com.aitestpilot.workbench.recording;

public class CapturePolicy {

    private String screenshots;
    private String domSnapshots;
    private boolean fullVideo;

    public CapturePolicy() {
    }

    public CapturePolicy(String screenshots, String domSnapshots, boolean fullVideo) {
        this.screenshots = screenshots;
        this.domSnapshots = domSnapshots;
        this.fullVideo = fullVideo;
    }

    public static CapturePolicy keyScreenshotAndDom() {
        return new CapturePolicy("key_only", "key_only", false);
    }

    public static CapturePolicy fullVideoOnly() {
        return new CapturePolicy("none", "none", true);
    }

    public String getScreenshots() {
        return screenshots;
    }

    public void setScreenshots(String screenshots) {
        this.screenshots = screenshots;
    }

    public String getDomSnapshots() {
        return domSnapshots;
    }

    public void setDomSnapshots(String domSnapshots) {
        this.domSnapshots = domSnapshots;
    }

    public boolean isFullVideo() {
        return fullVideo;
    }

    public void setFullVideo(boolean fullVideo) {
        this.fullVideo = fullVideo;
    }
}
