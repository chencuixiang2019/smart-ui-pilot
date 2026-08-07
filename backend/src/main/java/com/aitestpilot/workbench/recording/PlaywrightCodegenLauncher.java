package com.aitestpilot.workbench.recording;

public interface PlaywrightCodegenLauncher {

    CodegenLaunch launch(RecordingSession session);

    default void stop(RecordingSession session) {
        // Most tests and fallback launchers do not own an external process.
    }
}
