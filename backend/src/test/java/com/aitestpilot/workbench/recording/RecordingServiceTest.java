package com.aitestpilot.workbench.recording;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecordingServiceTest {

    @Test
    void manualRecordingMovesThroughStartStopAndConvertFlow() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher());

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
        assertThat(stopped.getRawRecordingDraft()).contains("原始录制稿");
        assertThat(stopped.getRawRecordingDraft()).contains("await page.goto('https://test.shop.com/login')");
        assertThat(stopped.getPytestCode()).contains("def test_login_flow");
        assertThat(stopped.getPytestCode()).contains("page.goto(\"https://test.shop.com/login\")");

        RecordingSession converted = service.convertDsl(draft.getId());
        assertThat(converted.getStatus()).isEqualTo("converted");
        assertThat(converted.getDslScriptId()).startsWith("dsl_");
        assertThat(converted.getDslDraft()).contains("navigate");
        assertThat(converted.getRawRecordingDraft()).contains("await page.locator('#loginBtn').click()");
        assertThat(converted.getPytestCode()).contains("page.locator(\"#loginBtn\").click()");
    }

    @Test
    void rejectsInvalidLifecycleTransitions() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher());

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

    @Test
    void startManualRecordingLaunchesPlaywrightCodegen() {
        FakeCodegenLauncher launcher = new FakeCodegenLauncher();
        RecordingService service = new RecordingService(launcher);

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("登录流程录制");
        request.setStartUrl("https://test.shop.com/login");
        request.setBrowserType("chromium");
        request.setCapturePolicy(CapturePolicy.keyScreenshotAndDom());

        RecordingSession draft = service.createManual(request);
        RecordingSession recording = service.start(draft.getId());

        assertThat(launcher.launchedRecordingId).isEqualTo(draft.getId());
        assertThat(launcher.launchedUrl).isEqualTo("https://test.shop.com/login");
        assertThat(launcher.launchedBrowser).isEqualTo("chromium");
        assertThat(recording.getBrowserLaunchUrl()).startsWith("playwright-codegen://record/");
        assertThat(recording.getCodegenLaunchStatus()).isEqualTo("started");
        assertThat(recording.getCodegenLaunchCommand()).contains("playwright codegen --browser chromium https://test.shop.com/login");
    }

    @Test
    void failedRecordingCanBeRetriedWithPlaywrightCodegen() {
        FakeCodegenLauncher launcher = new FakeCodegenLauncher();
        RecordingService service = new RecordingService(launcher);

        RecordingSession failed = service.get("rec_902");
        assertThat(failed.getStatus()).isEqualTo("failed");
        assertThat(failed.getFailureReason()).isNotBlank();

        RecordingSession retried = service.start(failed.getId());

        assertThat(retried.getStatus()).isEqualTo("recording");
        assertThat(retried.getFailureReason()).isNull();
        assertThat(retried.getSteps()).isEmpty();
        assertThat(retried.getStepCount()).isZero();
        assertThat(retried.getRawRecordingDraft()).isNull();
        assertThat(launcher.launchedRecordingId).isEqualTo("rec_902");
    }

    private static class FakeCodegenLauncher implements PlaywrightCodegenLauncher {
        private String launchedRecordingId;
        private String launchedUrl;
        private String launchedBrowser;

        @Override
        public CodegenLaunch launch(RecordingSession session) {
            launchedRecordingId = session.getId();
            launchedUrl = session.getStartUrl();
            launchedBrowser = session.getBrowserType();
            return CodegenLaunch.started(
                    "playwright-codegen://record/" + session.getId() + "?url=" + session.getStartUrl(),
                    "playwright codegen --browser " + session.getBrowserType() + " " + session.getStartUrl(),
                    "codegen popup requested"
            );
        }
    }
}
