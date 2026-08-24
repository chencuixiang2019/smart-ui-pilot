package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.authstate.AuthStateProfile;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.aitestpilot.workbench.data.DataManagementService;
import com.aitestpilot.workbench.scriptvariable.ScriptVariableRequest;
import com.aitestpilot.workbench.scriptvariable.ScriptVariableService;
import com.aitestpilot.workbench.data.ExecutionEnvironmentRequest;
import com.aitestpilot.workbench.data.TestApplicationRequest;
import com.aitestpilot.workbench.settings.AiProviderConfigService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        assertThat(stopped.getRecordingVideoStatus()).isEqualTo("ready");
        assertThat(stopped.getRecordingVideoPath()).contains("videos/" + draft.getId() + "/full-video.webm");
        assertThat(stopped.getSteps()).hasSize(5);
        assertThat(stopped.getSteps().get(0).getActionType()).isEqualTo("navigate");
        assertThat(stopped.getSteps().get(0).getScreenshotRef()).contains("screenshots/");
        assertThat(stopped.getSteps().get(0).getDomSnapshotRef()).contains("dom/");
        assertThat(stopped.getRawRecordingDraft()).contains("原始录制稿");
        assertThat(stopped.getRawRecordingDraft()).contains("from playwright.sync_api import Page, expect");
        assertThat(stopped.getRawRecordingDraft()).contains("def test_example(page: Page) -> None:");
        assertThat(stopped.getRawRecordingDraft()).contains("page.goto(\"https://test.shop.com/login\")");
        assertThat(stopped.getRawRecordingDraft()).doesNotContain("await page.goto");
        assertThat(stopped.getPytestCode()).contains("def test_example(page: Page) -> None:");
        assertThat(stopped.getPytestCode()).contains("page.goto(\"https://test.shop.com/login\")");

        assertThat(stopped.isScriptConfirmed()).isFalse();
        assertThat(stopped.getScriptConfirmedAt()).isNull();
        assertThatThrownBy(() -> service.convertDsl(draft.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("confirmed");

        RecordingSession confirmed = service.confirmScript(draft.getId());
        assertThat(confirmed.getStatus()).isEqualTo("script_review");
        assertThat(confirmed.isScriptConfirmed()).isTrue();
        assertThat(confirmed.getScriptConfirmedAt()).isNotBlank();

        RecordingSession converted = service.convertDsl(draft.getId());
        assertThat(converted.getStatus()).isEqualTo("converted");
        assertThat(converted.isScriptConfirmed()).isTrue();
        assertThat(converted.getDslScriptId()).startsWith("dsl_");
        assertThat(converted.getDslDraft()).contains("navigate");
        assertThat(converted.getRawRecordingDraft()).contains("page.locator(\"#loginBtn\").click()");
        assertThat(converted.getRawRecordingDraft()).doesNotContain("import { test, expect } from '@playwright/test'");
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
    void manualRecordingUsesApplicationAndEnvironmentMaintainedInDataCenter() {
        DataManagementService dataManagementService = new DataManagementService();
        TestApplicationRequest applicationRequest = new TestApplicationRequest();
        applicationRequest.setValue("app_crm");
        applicationRequest.setLabel("CRM 系统");
        applicationRequest.setStatus("enabled");
        dataManagementService.createApplication(applicationRequest);

        ExecutionEnvironmentRequest environmentRequest = new ExecutionEnvironmentRequest();
        environmentRequest.setValue("env_uat");
        environmentRequest.setLabel("uat");
        environmentRequest.setBaseUrl("https://uat.shop.com");
        environmentRequest.setStatus("enabled");
        dataManagementService.createExecutionEnvironment(environmentRequest);

        RecordingService service = new RecordingService(
                new FakeCodegenLauncher(),
                new FakeReplayLauncher(),
                dataManagementService
        );

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_crm");
        request.setEnvId("env_uat");
        request.setRecordingName("CRM 线索录制");
        request.setStartUrl("https://uat.shop.com/leads");
        request.setBrowserType("chromium");

        RecordingSession draft = service.createManual(request);

        assertThat(draft.getAppName()).isEqualTo("CRM 系统");
        assertThat(draft.getEnvName()).isEqualTo("uat");
    }

    @Test
    void manualRecordingDefaultsToFullVideoOnlyCapturePolicy() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher());

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("full video recording");
        request.setStartUrl("https://test.shop.com/login");
        request.setBrowserType("chromium");

        RecordingSession draft = service.createManual(request);

        assertThat(draft.getCapturePolicy().getScreenshots()).isEqualTo("none");
        assertThat(draft.getCapturePolicy().getDomSnapshots()).isEqualTo("none");
        assertThat(draft.getCapturePolicy().isFullVideo()).isTrue();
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
        assertThat(recording.getCodegenLaunchCommand()).contains("playwright codegen --browser chromium --target python-pytest --output");
        assertThat(recording.getCodegenOutputPath()).endsWith("rec_output.py");
    }

    @Test
    void startManualRecordingRevalidatesSelectedAuthStateAgainstStartUrl() {
        FakeCodegenLauncher launcher = new FakeCodegenLauncher();
        AuthStateService authStateService = mock(AuthStateService.class);
        AuthStateProfile profile = new AuthStateProfile();
        profile.setId("auth_buyer");
        profile.setName("买家登录态");
        profile.setVersion(2);
        profile.setStatePath("C:\\auth\\buyer.json");
        when(authStateService.requireAvailableArtifact("auth_buyer", "app_001", "env_test"))
                .thenReturn(profile);
        when(authStateService.requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/orders"))
                .thenThrow(new IllegalStateException("登录态已失效，请重新获取并验证"));
        RecordingService service = new RecordingService(
                launcher,
                new FakeReplayLauncher(),
                new DataManagementService(),
                new NoopAiVisionRecordingLauncher(),
                new AiProviderConfigService(),
                authStateService
        );
        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("免登录录制");
        request.setStartUrl("https://test.shop.com/orders");
        request.setBrowserType("chromium");
        request.setAuthProfileId("auth_buyer");
        RecordingSession draft = service.createManual(request);

        assertThatThrownBy(() -> service.start(draft.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("登录态已失效");
        assertThat(launcher.launchedRecordingId).isNull();
        verify(authStateService).requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/orders");
    }

    @Test
    void stopManualRecordingClosesPlaywrightCodegenWindow() {
        FakeCodegenLauncher launcher = new FakeCodegenLauncher();
        RecordingService service = new RecordingService(launcher);

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("close codegen when stopped");
        request.setStartUrl("https://test.shop.com/login");
        request.setBrowserType("chromium");

        RecordingSession draft = service.createManual(request);
        service.start(draft.getId());

        service.stop(draft.getId());

        assertThat(launcher.stoppedRecordingId).isEqualTo(draft.getId());
        assertThat(launcher.stopCount).isEqualTo(1);
    }

    @Test
    void publishAiRecordingUsesNaturalLanguageYamlFlowAsPythonDraft() {
        FakeCodegenLauncher launcher = new FakeCodegenLauncher();
        FakeAiVisionRecordingLauncher aiLauncher = new FakeAiVisionRecordingLauncher();
        RecordingService service = new RecordingService(launcher, new FakeReplayLauncher(), new DataManagementService(), aiLauncher);

        CreateAiRecordingRequest request = new CreateAiRecordingRequest();
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setBusinessGoal("Query ticket order");
        request.setStartUrl("https://test.shop.com/orders");
        request.setExecutionMode("ai");
        request.setAiApiEndpoint("https://api.example.com/v1/chat/completions");
        request.setAiApiToken("sk-test-token");
        request.setNaturalLanguageScriptYaml(String.join("\n",
                "businessGoal: Query ticket order",
                "startUrl: https://test.shop.com/orders",
                "tasks:",
                "  - name: query order",
                "    flow:",
                "      - ai: \u8f93\u5165\u7968\u53f7\uff1a11111",
                "      - ai: \u8f93\u5165\u8ba2\u5355\u53f7\uff1a22222",
                "      - ai: \u70b9\u51fb\u67e5\u8be2\u6309\u94ae"
        ));

        RecordingSession draft = service.createAiRecordingSession(request, "ai_2001");
        service.start(draft.getId());
        RecordingSession aiStarted = service.startAiAutomation(draft.getId());
        RecordingSession published = service.publishAiRecording(draft.getId(), 3, "dsl_" + draft.getId());

        assertThat(launcher.launchedRecordingId).isEqualTo(draft.getId());
        assertThat(launcher.launchedUrl).isEqualTo("https://test.shop.com/orders");
        assertThat(aiLauncher.launchedRecordingId).isEqualTo(draft.getId());
        assertThat(aiLauncher.naturalLanguageScriptYaml).contains("\u70b9\u51fb\u67e5\u8be2\u6309\u94ae");
        assertThat(aiLauncher.aiApiEndpoint).isEqualTo("https://api.example.com/v1/chat/completions");
        assertThat(aiLauncher.rawAiApiToken).isEqualTo("sk-test-token");
        assertThat(aiStarted.getAiExecutionStatus()).isEqualTo("started");
        assertThat(aiStarted.getAiExecutionCommand()).contains("python target/ai-recording-driver/");
        assertThat(aiStarted.getAiExecutionMessage()).isEqualTo("AI Playwright driver started");
        assertThat(published.getRawRecordingDraft()).contains("from playwright.sync_api import Page, expect");
        assertThat(published.getRawRecordingDraft()).contains("page.goto(\"https://test.shop.com/orders\")");
        assertThat(published.getRawRecordingDraft()).contains("page.get_by_label(\"\u7968\u53f7\").fill(\"11111\")");
        assertThat(published.getRawRecordingDraft()).contains("page.get_by_label(\"\u8ba2\u5355\u53f7\").fill(\"22222\")");
        assertThat(published.getRawRecordingDraft()).contains("page.get_by_role(\"button\", name=\"\u67e5\u8be2\").click()");
        assertThat(published.getRawRecordingDraft()).doesNotContain("#username");
    }

    @Test
    void aiRecordingSessionBindsSelectedAuthStateForDetailValidation() {
        AuthStateService authStateService = mock(AuthStateService.class);
        AuthStateProfile profile = new AuthStateProfile();
        profile.setId("auth_refund_admin");
        profile.setName("退款审核登录态");
        profile.setVersion(4);
        profile.setStatePath("C:\\auth\\refund-admin.json");
        profile.setSessionStatePath("C:\\auth\\refund-admin-session.json");
        when(authStateService.requireAvailableArtifact("auth_refund_admin", "app_001", "env_test"))
                .thenReturn(profile);
        RecordingService service = new RecordingService(
                new FakeCodegenLauncher(),
                new FakeReplayLauncher(),
                new DataManagementService(),
                new FakeAiVisionRecordingLauncher(),
                new AiProviderConfigService(),
                authStateService
        );
        CreateAiRecordingRequest request = new CreateAiRecordingRequest();
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setAuthProfileId("auth_refund_admin");
        request.setBusinessGoal("Use saved auth state to query refund ticket");
        request.setStartUrl("https://test.shop.com/refund-check");
        request.setExecutionMode("ai");

        RecordingSession draft = service.createAiRecordingSession(request, "ai_2002");

        assertThat(draft.getAuthProfileId()).isEqualTo("auth_refund_admin");
        assertThat(draft.getAuthProfileName()).isEqualTo("退款审核登录态");
        assertThat(draft.getAuthProfileVersion()).isEqualTo(4);
        verify(authStateService).requireAvailableArtifact("auth_refund_admin", "app_001", "env_test");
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

    @Test
    void replayLaunchesSavedRawDraftInHeadlessBrowserAndStoresValidationLog() {
        FakeReplayLauncher replayLauncher = new FakeReplayLauncher();
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), replayLauncher);

        RecordingSession source = service.get("rec_901");
        RecordingSession replayed = service.replay(source.getId());

        assertThat(replayLauncher.launchedRecordingId).isEqualTo("rec_901");
        assertThat(replayLauncher.rawDraft).isEqualTo(source.getRawRecordingDraft());
        assertThat(replayed.getReplayStatus()).isEqualTo("started");
        assertThat(replayed.getReplayCommand()).contains("python target/replay-rec_901.py");
        assertThat(replayed.getReplayCommand()).doesNotContain("--headed");
        assertThat(replayed.getReplayCommand()).doesNotContain("--browser");
        assertThat(replayed.getReplayScriptPath()).endsWith("replay-rec_901.py");
        assertThat(replayed.getReplayMessage()).contains("后台");
        assertThat(replayed.getReplayMessage()).doesNotContain("弹出的浏览器窗口");
        assertThat(replayed.getReplayMessage()).doesNotContain("browser playback");
        assertThat(replayed.getReplayMessage()).doesNotContain("target/replay");
        assertThat(replayed.getValidationLog()).contains("[AITESTPILOT] headless chromium validation");
        assertThat(replayed.getValidationLog()).contains("[AITESTPILOT_STEP_PASS] 1");
        assertThat(replayed.getValidationStatus()).isEqualTo("passed");
        assertThat(replayed.getValidationResults()).hasSize(source.getSteps().size());
        assertThat(replayed.getValidationResults().get(0).getStatus()).isEqualTo("passed");
        assertThat(replayed.getValidationFinalScreenshot().getRef()).isEqualTo("screenshots/rec_901/validation-final.png");
        assertThat(replayed.getValidationFinalScreenshot().getDataUrl()).startsWith("data:image/png;base64,");
        assertThat(replayed.getValidationVideoPath()).isEqualTo("videos/rec_901/validation_rec_901_video.webm");
        assertThat(replayed.getValidationVideoUrl()).isEqualTo("/artifacts/videos/rec_901/validation_rec_901_video.webm");
    }

    @Test
    void replayResolvesScriptVariablesInExecutionSnapshotWithoutChangingRawDraft() {
        DataManagementService dataManagementService = new DataManagementService();
        ScriptVariableService variableService = new ScriptVariableService(dataManagementService);
        ScriptVariableRequest variable = new ScriptVariableRequest();
        variable.setScriptId("rec_901");
        variable.setKey("login.username");
        variable.setRequired(true);
        variable.setEnvironmentId("env_test");
        variable.setSourceType("fixed");
        variable.setSourceValue("buyer_01");
        variableService.create(variable);

        FakeReplayLauncher replayLauncher = new FakeReplayLauncher();
        RecordingService service = new RecordingService(
                new FakeCodegenLauncher(), replayLauncher, dataManagementService, variableService);
        String rawDraft = "def test_example(page):\n    page.fill(\"#username\", \"${login.username}\")\n";
        service.updateRawRecordingDraft("rec_901", rawDraft);

        service.replay("rec_901");

        assertThat(replayLauncher.rawDraft).contains("buyer_01").doesNotContain("${login.username}");
        assertThat(service.get("rec_901").getRawRecordingDraft()).isEqualTo(rawDraft);
    }

    @Test
    void replayResolvesRuntimeVariablesProvidedByExecutionRequest() {
        DataManagementService dataManagementService = new DataManagementService();
        ScriptVariableService variableService = new ScriptVariableService(dataManagementService);
        ScriptVariableRequest variable = new ScriptVariableRequest();
        variable.setScriptId("rec_901");
        variable.setKey("search.keyword");
        variable.setRequired(true);
        variable.setEnvironmentId("env_test");
        variable.setSourceType("runtime");
        variableService.create(variable);

        FakeReplayLauncher replayLauncher = new FakeReplayLauncher();
        RecordingService service = new RecordingService(
                new FakeCodegenLauncher(), replayLauncher, dataManagementService, variableService);
        String rawDraft = "def test_example(page):\n    page.fill(\"#search\", \"${search.keyword}\")\n";
        service.updateRawRecordingDraft("rec_901", rawDraft);

        service.replay("rec_901", Collections.singletonMap("search.keyword", "iPhone 16"));

        assertThat(replayLauncher.rawDraft).contains("iPhone 16").doesNotContain("${search.keyword}");
        assertThat(service.get("rec_901").getRawRecordingDraft()).isEqualTo(rawDraft);
    }

    @Test
    void replayRedactsResolvedSensitiveVariablesFromValidationLog() {
        DataManagementService dataManagementService = new DataManagementService();
        ScriptVariableService variableService = new ScriptVariableService(dataManagementService);
        ScriptVariableRequest variable = new ScriptVariableRequest();
        variable.setScriptId("rec_901");
        variable.setKey("login.password");
        variable.setVariableType("secret");
        variable.setRequired(true);
        variable.setSensitive(true);
        variable.setEnvironmentId("env_test");
        variable.setSourceType("fixed");
        variable.setSourceValue("Strong123!");
        variableService.create(variable);

        PlaywrightReplayLauncher replayLauncher = session -> ReplayLaunch.started(
                "python target/replay.py",
                "replay started",
                "target/replay.py"
        ).withFinalScreenshot(
                "screenshots/rec_901/validation-final.png",
                "data:image/png;base64,ZmFrZS1wbmc="
        ).withLogText("Traceback: " + session.getRawRecordingDraft());
        RecordingService service = new RecordingService(
                new FakeCodegenLauncher(), replayLauncher, dataManagementService, variableService);
        service.updateRawRecordingDraft(
                "rec_901",
                "def test_example(page):\n    page.fill(\"#password\", \"${login.password}\")\n"
        );

        RecordingSession replayed = service.replay("rec_901");

        assertThat(replayed.getValidationLog()).doesNotContain("Strong123!");
        assertThat(replayed.getValidationLog()).contains("******");
    }

    @Test
    void replayRedactsWithTheSameSensitiveSnapshotUsedForExecution() {
        DataManagementService dataManagementService = new DataManagementService();
        ScriptVariableService variableService = new ScriptVariableService(dataManagementService);
        ScriptVariableRequest variable = new ScriptVariableRequest();
        variable.setScriptId("rec_901");
        variable.setKey("login.password");
        variable.setVariableType("secret");
        variable.setRequired(true);
        variable.setSensitive(true);
        variable.setEnvironmentId("env_test");
        variable.setSourceType("fixed");
        variable.setSourceValue("OldSecret123!");
        String variableId = variableService.create(variable).getId();

        PlaywrightReplayLauncher replayLauncher = session -> {
            ScriptVariableRequest updated = new ScriptVariableRequest();
            updated.setScriptId("rec_901");
            updated.setKey("login.password");
            updated.setVariableType("secret");
            updated.setRequired(true);
            updated.setSensitive(true);
            updated.setEnvironmentId("env_test");
            updated.setSourceType("fixed");
            updated.setSourceValue("NewSecret456!");
            variableService.update(variableId, updated);
            return ReplayLaunch.started(
                    "python target/replay.py",
                    "replay started",
                    "target/replay.py"
            ).withFinalScreenshot(
                    "screenshots/rec_901/validation-final.png",
                    "data:image/png;base64,ZmFrZS1wbmc="
            ).withLogText("Traceback: " + session.getRawRecordingDraft());
        };
        RecordingService service = new RecordingService(
                new FakeCodegenLauncher(), replayLauncher, dataManagementService, variableService);
        service.updateRawRecordingDraft(
                "rec_901",
                "def test_example(page):\n    page.fill(\"#password\", \"${login.password}\")\n"
        );

        RecordingSession replayed = service.replay("rec_901");

        assertThat(replayed.getValidationLog()).doesNotContain("OldSecret123!");
        assertThat(replayed.getValidationLog()).contains("******");
    }

    @Test
    void replaySnapshotKeepsBoundAuthenticationState() {
        FakeReplayLauncher replayLauncher = new FakeReplayLauncher();
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), replayLauncher);
        RecordingSession source = service.get("rec_901");
        source.setAuthProfileId("auth_saved");
        source.setAuthStatePath("C:\\auth\\storage-state.json");
        source.setAuthSessionStatePath("C:\\auth\\session-state.json");

        service.replay("rec_901");

        assertThat(replayLauncher.authStatePath).isEqualTo("C:\\auth\\storage-state.json");
        assertThat(replayLauncher.authSessionStatePath).isEqualTo("C:\\auth\\session-state.json");
    }

    @Test
    void replayCanDisableAuthenticationForOneRunWithoutChangingStoredBinding() {
        FakeReplayLauncher replayLauncher = new FakeReplayLauncher();
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), replayLauncher);
        RecordingSession source = service.get("rec_901");
        source.setAuthProfileId("auth_saved");
        source.setAuthProfileName("已保存登录态");
        source.setAuthProfileVersion(3);
        source.setAuthStatePath("C:\\auth\\storage-state.json");
        source.setAuthSessionStatePath("C:\\auth\\session-state.json");

        service.replay("rec_901", Collections.<String, String>emptyMap(), false);

        assertThat(replayLauncher.authStatePath).isNull();
        assertThat(replayLauncher.authSessionStatePath).isNull();
        assertThat(source.getAuthProfileId()).isEqualTo("auth_saved");
        assertThat(source.getAuthProfileName()).isEqualTo("已保存登录态");
        assertThat(source.getAuthProfileVersion()).isEqualTo(3);
        assertThat(source.rawAuthStatePath()).isEqualTo("C:\\auth\\storage-state.json");
        assertThat(source.rawAuthSessionStatePath()).isEqualTo("C:\\auth\\session-state.json");
    }

    @Test
    void replayMarksValidationFailedWhenFinalScreenshotIsMissing() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), new MissingScreenshotReplayLauncher());

        RecordingSession replayed = service.replay("rec_901");

        assertThat(replayed.getReplayStatus()).isEqualTo("passed");
        assertThat(replayed.getValidationStatus()).isEqualTo("failed");
        assertThat(replayed.getValidationMessage()).contains("screenshot");
        assertThat(replayed.getValidationLog()).contains("AITESTPILOT_SCREENSHOT_FAILED");
        assertThat(replayed.getValidationResults().get(replayed.getValidationResults().size() - 1).getStatus())
                .isEqualTo("failed");
        assertThat(replayed.getValidationFinalScreenshot().getRef()).isEqualTo("screenshots/rec_901/validation-final.png");
        assertThat(replayed.getValidationFinalScreenshot().getStatus()).isEqualTo("failed");
        assertThat(replayed.getValidationFinalScreenshot().getDataUrl()).isNull();
    }

    @Test
    void replayMarksFailedStepAndAllFollowingStepsAsFailed() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), new StepFailureReplayLauncher());

        RecordingSession replayed = service.replay("rec_901");

        assertThat(replayed.getValidationStatus()).isEqualTo("failed");
        assertThat(replayed.getValidationResults())
                .extracting(RecordingValidationResult::getStatus)
                .containsExactly("passed", "passed", "failed", "failed", "failed");
        assertThat(replayed.getValidationVideoPath())
                .isEqualTo("videos/rec_901/validation_rec_901_video.webm");
        assertThat(replayed.getValidationVideoUrl())
                .isEqualTo("/artifacts/videos/rec_901/validation_rec_901_video.webm");
    }

    @Test
    void replayKeepsRunningAfterSoftAssertionFailure() {
        PlaywrightReplayLauncher replayLauncher = session -> ReplayLaunch.started(
                "python target/replay.py",
                "replay completed",
                "target/replay.py"
        ).withFinalScreenshot(
                "screenshots/rec_901/validation-final.png",
                "data:image/png;base64,ZmFrZS1wbmc="
        ).withLogText(
                "[AITESTPILOT_STEP_PASS] 1|navigate\n"
                        + "[AITESTPILOT_STEP_SOFT_FAIL] 2|assert|non-blocking assertion failed\n"
                        + "[AITESTPILOT_STEP_PASS] 3|click\n"
        );
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), replayLauncher);
        service.updateRawRecordingDraft("rec_901", "def test_example(page):\n"
                + "    page.goto(\"https://test.shop.com/login\")\n"
                + "    expect(page.get_by_text(\"陈萃祥\")).to_be_visible()\n"
                + "    page.get_by_role(\"button\", name=\"订单管理\").click()\n");

        RecordingSession replayed = service.replay("rec_901");

        assertThat(replayed.getValidationStatus()).isEqualTo("passed");
        assertThat(replayed.getValidationMessage()).contains("assertion");
        assertThat(replayed.getValidationResults())
                .extracting(RecordingValidationResult::getStatus)
                .containsExactly("passed", "failed", "passed");
        assertThat(replayed.getValidationResults().get(1).getActionType()).isEqualTo("assert");
    }

    @Test
    void replayMarksLastStartedStepAndFollowingStepsAsFailedWhenReplayTimesOut() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), new StartedStepReplayLauncher());

        RecordingSession replayed = service.replay("rec_901");

        assertThat(replayed.getValidationStatus()).isEqualTo("failed");
        assertThat(replayed.getValidationResults())
                .extracting(RecordingValidationResult::getStatus)
                .containsExactly("passed", "failed", "failed", "failed", "failed");
    }

    @Test
    void replayValidationResultsIncludeCaptchaFillFromRawCodegenDraft() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher(), new FakeReplayLauncher());
        String draft = "from playwright.sync_api import Page, expect\n\n"
                + "def test_example(page: Page) -> None:\n"
                + "    page.goto(\"https://tktest.laiu8.cn/#/login\")\n"
                + "    page.get_by_role(\"textbox\", name=\"请输入用户名\").click()\n"
                + "    page.get_by_role(\"textbox\", name=\"请输入用户名\").fill(\"590001\")\n"
                + "    page.get_by_role(\"textbox\", name=\"请输入密码\").click()\n"
                + "    page.get_by_role(\"textbox\", name=\"请输入密码\").fill(\"Ccx@202401\")\n"
                + "    page.get_by_role(\"textbox\").nth(2).click()\n"
                + "    page.get_by_role(\"textbox\").nth(2).fill(\"2756\")\n"
                + "    page.get_by_role(\"button\", name=\"提交\").click()\n"
                + "    page.get_by_role(\"button\", name=\"确定\").click()\n";
        service.updateRawRecordingDraft("rec_901", draft);

        RecordingSession replayed = service.replay("rec_901");

        assertThat(replayed.getValidationResults()).extracting(RecordingValidationResult::getTitle)
                .contains("输入验证码");
        assertThat(replayed.getValidationResults()).extracting(RecordingValidationResult::getValue)
                .contains("2756");
        assertThat(replayed.getValidationLog()).contains("7|input|输入验证码");
    }


    @Test
    void stopRecordingKeepsPlaywrightCodegenOutputAsRawDraft() throws Exception {
        Path outputFile = Files.createTempFile("aitestpilot-codegen", ".py");
        String realCodegenDraft = "import re\n"
                + "from playwright.sync_api import Page, expect\n\n\n"
                + "def test_example(page: Page) -> None:\n"
                + "    page.goto(\"https://m8test.laiu8.cn/\")\n"
                + "    page.get_by_role(\"link\", name=\"我的\").click()\n"
                + "    page.get_by_placeholder(\"请输入手机号码\").fill(\"18378407958\")\n";
        RecordingService service = new RecordingService(new FakeCodegenLauncher(outputFile.toString()));

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("真实 codegen 输出");
        request.setStartUrl("https://m8test.laiu8.cn/");
        request.setBrowserType("chromium");
        request.setCapturePolicy(CapturePolicy.keyScreenshotAndDom());

        RecordingSession draft = service.createManual(request);
        service.start(draft.getId());
        Files.write(outputFile, realCodegenDraft.getBytes(StandardCharsets.UTF_8));

        RecordingSession stopped = service.stop(draft.getId());

        assertThat(stopped.getRawRecordingDraft()).isEqualTo(realCodegenDraft);
        assertThat(stopped.getPytestCode()).isEqualTo(realCodegenDraft);
        assertThat(stopped.getRawRecordingDraft()).doesNotContain("import { test, expect } from '@playwright/test'");
        assertThat(stopped.getRawRecordingDraft()).doesNotContain("#username");
    }

    @Test
    void stopRecordingWaitsBrieflyForThrottledCodegenOutput() throws Exception {
        Path outputFile = Files.createTempFile("aitestpilot-codegen-delayed", ".py");
        Files.deleteIfExists(outputFile);
        String realCodegenDraft = "from playwright.sync_api import Page, expect\n\n\n"
                + "def test_example(page: Page) -> None:\n"
                + "    page.goto(\"https://m8test.laiu8.cn/\")\n";
        RecordingService service = new RecordingService(new FakeCodegenLauncher(outputFile.toString()));

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("延迟写入 codegen 输出");
        request.setStartUrl("https://m8test.laiu8.cn/");
        request.setBrowserType("chromium");
        request.setCapturePolicy(CapturePolicy.keyScreenshotAndDom());

        RecordingSession draft = service.createManual(request);
        service.start(draft.getId());
        Thread writer = new Thread(() -> {
            try {
                Thread.sleep(300);
                Files.write(outputFile, realCodegenDraft.getBytes(StandardCharsets.UTF_8));
            } catch (Exception error) {
                throw new RuntimeException(error);
            }
        });
        writer.start();

        RecordingSession stopped = service.stop(draft.getId());
        writer.join();

        assertThat(stopped.getRawRecordingDraft()).isEqualTo(realCodegenDraft);
    }

    @Test
    void stopRecordingReadsCodegenOutputWrittenWhenCodegenWindowCloses() throws Exception {
        Path outputFile = Files.createTempFile("aitestpilot-codegen-on-stop", ".py");
        Files.deleteIfExists(outputFile);
        String realCodegenDraft = "from playwright.sync_api import Page, expect\n\n\n"
                + "def test_example(page: Page) -> None:\n"
                + "    page.goto(\"https://test.shop.com/login\")\n";
        FakeCodegenLauncher launcher = new FakeCodegenLauncher(outputFile.toString());
        launcher.draftToWriteOnStop = realCodegenDraft;
        RecordingService service = new RecordingService(launcher);

        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRecordingName("codegen writes on stop");
        request.setStartUrl("https://test.shop.com/login");
        request.setBrowserType("chromium");

        RecordingSession draft = service.createManual(request);
        service.start(draft.getId());

        RecordingSession stopped = service.stop(draft.getId());

        assertThat(launcher.stoppedRecordingId).isEqualTo(draft.getId());
        assertThat(stopped.getRawRecordingDraft()).isEqualTo(realCodegenDraft);
        assertThat(stopped.getPytestCode()).isEqualTo(realCodegenDraft);
    }

    @Test
    void copyRecordingCreatesEditableCloneWithOriginalArtifacts() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher());

        RecordingSession source = service.get("rec_901");
        RecordingSession copied = service.copy(source.getId());

        assertThat(copied.getId()).isNotEqualTo(source.getId());
        assertThat(copied.getRecordingName()).isEqualTo("登录流程录制 副本");
        assertThat(copied.getStatus()).isEqualTo(source.getStatus());
        assertThat(copied.getRawRecordingDraft()).isEqualTo(source.getRawRecordingDraft());
        assertThat(copied.getPytestCode()).isEqualTo(source.getPytestCode());
        assertThat(copied.getDslScriptId()).startsWith("dsl_").contains(copied.getId());
        assertThat(copied.getDslDraft()).contains(copied.getId());
        assertThat(copied.getDslDraft()).contains("navigate");
        assertThat(copied.getSteps()).hasSize(source.getSteps().size());
        assertThat(copied.getSteps()).isNotSameAs(source.getSteps());
        assertThat(copied.getSteps().get(0)).isNotSameAs(source.getSteps().get(0));
        assertThat(service.getCenterSummary().getRecordings().get(0).getId()).isEqualTo(copied.getId());
    }

    @Test
    void deleteRecordingRemovesAssetFromCenter() {
        RecordingService service = new RecordingService(new FakeCodegenLauncher());

        RecordingCenterSummary center = service.delete("rec_901");

        assertThat(center.getRecordings()).extracting(RecordingSession::getId).doesNotContain("rec_901");
        assertThat(center.getRecordings()).hasSize(1);
        assertThat(center.getSelectedRecording().getId()).isEqualTo("rec_902");
        assertThatThrownBy(() -> service.get("rec_901"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Recording not found");
    }

    private static class FakeCodegenLauncher implements PlaywrightCodegenLauncher {
        private String launchedRecordingId;
        private String launchedUrl;
        private String launchedBrowser;
        private String stoppedRecordingId;
        private int stopCount;
        private String draftToWriteOnStop;
        private final String outputPath;

        private FakeCodegenLauncher() {
            this("target/test-codegen-output/rec_output.py");
        }

        private FakeCodegenLauncher(String outputPath) {
            this.outputPath = outputPath;
        }

        @Override
        public CodegenLaunch launch(RecordingSession session) {
            launchedRecordingId = session.getId();
            launchedUrl = session.getStartUrl();
            launchedBrowser = session.getBrowserType();
            return CodegenLaunch.started(
                    "playwright-codegen://record/" + session.getId() + "?url=" + session.getStartUrl(),
                    "playwright codegen --browser " + session.getBrowserType() + " --target python-pytest --output " + outputPath + " " + session.getStartUrl(),
                    "codegen popup requested",
                    outputPath
            );
        }

        public void stop(RecordingSession session) {
            stoppedRecordingId = session.getId();
            stopCount++;
            if (draftToWriteOnStop != null) {
                try {
                    Files.write(Paths.get(outputPath), draftToWriteOnStop.getBytes(StandardCharsets.UTF_8));
                } catch (IOException error) {
                    throw new RuntimeException(error);
                }
            }
        }
    }

    private static class FakeReplayLauncher implements PlaywrightReplayLauncher {
        private String launchedRecordingId;
        private String rawDraft;
        private String authStatePath;
        private String authSessionStatePath;

        @Override
        public ReplayLaunch launch(RecordingSession session) {
            launchedRecordingId = session.getId();
            rawDraft = session.getRawRecordingDraft();
            authStatePath = session.rawAuthStatePath();
            authSessionStatePath = session.rawAuthSessionStatePath();
            return ReplayLaunch.started(
                    "python target/replay-" + session.getId() + ".py",
                    "browser playback requested",
                    "target/replay-" + session.getId() + ".py"
            ).withFinalScreenshot(
                    "screenshots/" + session.getId() + "/validation-final.png",
                    "data:image/png;base64,ZmFrZS1wbmc="
            ).withVideoPath(
                    "videos/" + session.getId() + "/validation_" + session.getId() + "_video.webm"
            ).withLogText(
                    "[AITESTPILOT] headless chromium validation\n"
                            + "[AITESTPILOT_STEP_START] 1|page.goto\n"
                            + "[AITESTPILOT_STEP_PASS] 1|0.4s\n"
            );
        }
    }

    private static class FakeAiVisionRecordingLauncher implements AiVisionRecordingLauncher {
        private String launchedRecordingId;
        private String naturalLanguageScriptYaml;
        private String aiApiEndpoint;
        private String rawAiApiToken;

        @Override
        public AiVisionLaunch launch(RecordingSession session) {
            launchedRecordingId = session.getId();
            naturalLanguageScriptYaml = session.getNaturalLanguageScriptYaml();
            aiApiEndpoint = session.getAiApiEndpoint();
            rawAiApiToken = session.rawAiApiToken();
            return AiVisionLaunch.started(
                    "python target/ai-recording-driver/" + session.getId() + ".py",
                    "AI Playwright driver started",
                    "target/ai-recording-driver/" + session.getId() + ".py",
                    "target/ai-recording-driver/" + session.getId() + ".log"
            );
        }
    }

    private static class MissingScreenshotReplayLauncher implements PlaywrightReplayLauncher {
        @Override
        public ReplayLaunch launch(RecordingSession session) {
            return new ReplayLaunch(
                    "python target/replay-" + session.getId() + ".py",
                    "passed",
                    "Playwright headless validation completed but screenshot was not created.",
                    "target/replay-" + session.getId() + ".py"
            ).withFinalScreenshot(
                    "screenshots/" + session.getId() + "/validation-final.png",
                    null
            ).withLogText("[AITESTPILOT_SCREENSHOT_FAILED] no screenshot\n");
        }
    }

    private static class StepFailureReplayLauncher implements PlaywrightReplayLauncher {
        @Override
        public ReplayLaunch launch(RecordingSession session) {
            return new ReplayLaunch(
                    "python target/replay-" + session.getId() + ".py",
                    "failed",
                    "step failed",
                    "target/replay-" + session.getId() + ".py"
            ).withFinalScreenshot(
                    "screenshots/" + session.getId() + "/validation-final.png",
                    "data:image/png;base64,ZmFrZS1wbmc="
            ).withVideoPath(
                    "videos/" + session.getId() + "/validation_" + session.getId() + "_video.webm"
            ).withLogText(
                    "[AITESTPILOT_STEP_PASS] 1|0.4s\n"
                            + "[AITESTPILOT_STEP_PASS] 2|0.6s\n"
                            + "[AITESTPILOT_STEP_FAIL] 3|element not found\n"
            );
        }
    }

    private static class StartedStepReplayLauncher implements PlaywrightReplayLauncher {
        @Override
        public ReplayLaunch launch(RecordingSession session) {
            return ReplayLaunch.started(
                    "python target/replay-" + session.getId() + ".py",
                    "replay timed out",
                    "target/replay-" + session.getId() + ".py"
            ).withFinalScreenshot(
                    "screenshots/" + session.getId() + "/validation-final.png",
                    "data:image/png;base64,ZmFrZS1wbmc="
            ).withLogText(
                    "[AITESTPILOT_STEP_START] 1|navigate\n"
                            + "[AITESTPILOT_STEP_PASS] 1|0.4s\n"
                            + "[AITESTPILOT_STEP_START] 2|click\n"
            );
        }
    }
}
