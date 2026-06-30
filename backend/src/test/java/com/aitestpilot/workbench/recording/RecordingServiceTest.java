package com.aitestpilot.workbench.recording;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecordingServiceTest {

    @Test
    void manualRecordingMovesThroughStartStopAndConvertFlow() {
        RecordingService service = new RecordingService();

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("登录流程录制");
        request.setStartUrl("https://test.shop.com/login");
        request.setBrowserType("chromium");
        request.setCapturePolicy(CapturePolicy.keyScreenshotAndDom());

        RecordingSession draft = service.createManual(request);
        assertThat(draft.getStatus()).isEqualTo("draft");
        assertThat(draft.getStepCount()).isZero();

        RecordingSession recording = service.start(draft.getId());
        assertThat(recording.getStatus()).isEqualTo("recording");
        assertThat(recording.getBrowserLaunchUrl()).contains("https://test.shop.com/login");

        RecordingSession stopped = service.stop(draft.getId());
        assertThat(stopped.getStatus()).isEqualTo("script_review");
        assertThat(stopped.getStepCount()).isEqualTo(5);
        assertThat(stopped.getSteps()).hasSize(5);
        assertThat(stopped.getSteps().get(0).getActionType()).isEqualTo("navigate");
        assertThat(stopped.getSteps().get(0).getScreenshotRef()).contains("screenshots/");
        assertThat(stopped.getSteps().get(0).getDomSnapshotRef()).contains("dom/");

        RecordingSession converted = service.convertDsl(draft.getId());
        assertThat(converted.getStatus()).isEqualTo("converted");
        assertThat(converted.getDslScriptId()).startsWith("dsl_");
        assertThat(converted.getDslDraft()).contains("navigate");
    }

    @Test
    void rejectsInvalidLifecycleTransitions() {
        RecordingService service = new RecordingService();

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("登录流程录制");
        request.setStartUrl("https://test.shop.com/login");
        request.setBrowserType("chromium");
        request.setCapturePolicy(CapturePolicy.keyScreenshotAndDom());

        RecordingSession draft = service.createManual(request);

        assertThatThrownBy(() -> service.convertDsl(draft.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("script_review");
    }
}
