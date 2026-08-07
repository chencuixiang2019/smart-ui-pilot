package com.aitestpilot.workbench.dsl;

import java.util.ArrayList;
import java.util.List;

public class DslEvidence {

    private List<String> screenshots = new ArrayList<String>();
    private List<String> domSnapshots = new ArrayList<String>();
    private boolean fullVideo;

    public List<String> getScreenshots() {
        return screenshots;
    }

    public void setScreenshots(List<String> screenshots) {
        this.screenshots = screenshots;
    }

    public List<String> getDomSnapshots() {
        return domSnapshots;
    }

    public void setDomSnapshots(List<String> domSnapshots) {
        this.domSnapshots = domSnapshots;
    }

    public boolean isFullVideo() {
        return fullVideo;
    }

    public void setFullVideo(boolean fullVideo) {
        this.fullVideo = fullVideo;
    }
}
