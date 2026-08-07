package com.aitestpilot.workbench.recording;

class NoopAiVisionRecordingLauncher implements AiVisionRecordingLauncher {

    @Override
    public AiVisionLaunch launch(RecordingSession session) {
        return AiVisionLaunch.blocked("AI Playwright driver is not configured for this test context");
    }
}
