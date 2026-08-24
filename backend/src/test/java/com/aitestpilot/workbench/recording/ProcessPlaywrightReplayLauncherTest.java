package com.aitestpilot.workbench.recording;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessPlaywrightReplayLauncherTest {

    @Test
    void replayTimeoutAllowsLongRunningOcrValidationByDefault() throws Exception {
        String propertyName = "aitestpilot.replay.timeout.seconds";
        String previousValue = System.getProperty(propertyName);
        System.clearProperty(propertyName);
        try {
            Method resolveReplayTimeoutSeconds = ProcessPlaywrightReplayLauncher.class
                    .getDeclaredMethod("resolveReplayTimeoutSeconds");
            resolveReplayTimeoutSeconds.setAccessible(true);

            int timeoutSeconds = (Integer) resolveReplayTimeoutSeconds
                    .invoke(new ProcessPlaywrightReplayLauncher());

            assertThat(timeoutSeconds).isEqualTo(300);
        } finally {
            if (previousValue == null) {
                System.clearProperty(propertyName);
            } else {
                System.setProperty(propertyName, previousValue);
            }
        }
    }

    @Test
    void buildCommandRunsStandaloneReplayScriptWithoutPytestPluginArguments() throws Exception {
        RecordingSession session = new RecordingSession();
        session.setId("rec_validation");
        session.setBrowserType("chromium");

        File scriptFile = new File("target/test-replay/replay-rec_validation.py");
        Method buildCommand = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("buildCommand", File.class, RecordingSession.class);
        buildCommand.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<String> command = (List<String>) buildCommand.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session);

        assertThat(command).hasSize(2);
        assertThat(command.get(1)).isEqualTo(scriptFile.getAbsolutePath());
        assertThat(command).doesNotContain("-m", "pytest", "--browser", "chromium", "-s");
        assertThat(command).doesNotContain("--headed");
    }

    @Test
    void resolvePythonCommandFromPathSkipsWindowsAppsExecutionAlias() throws Exception {
        Path root = Files.createTempDirectory("aitestpilot-python-path");
        Path windowsApps = root.resolve("WindowsApps");
        Path realPythonDir = root.resolve("python310");
        Files.createDirectories(windowsApps);
        Files.createDirectories(realPythonDir);
        Files.createFile(windowsApps.resolve("python.exe"));
        Files.createFile(realPythonDir.resolve("python.exe"));

        Method resolvePythonCommandFromPath = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("resolvePythonCommandFromPath", String.class);
        resolvePythonCommandFromPath.setAccessible(true);

        String command = (String) resolvePythonCommandFromPath.invoke(
                new ProcessPlaywrightReplayLauncher(),
                windowsApps.toString() + File.pathSeparator + realPythonDir.toString()
        );

        assertThat(command).isEqualTo(realPythonDir.resolve("python.exe").toFile().getAbsolutePath());
    }

    @Test
    void writeReplayScriptCapturesFinalScreenshotBeforePlaywrightPageTeardown() throws Exception {
        File targetDir = new File("target/test-replay-capture");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "replay-rec_capture.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        String rawDraft = "from playwright.sync_api import Page, expect\n\n\n"
                + "def test_example(page: Page) -> None:\n"
                + "    page.goto(\"https://test.shop.com/login\")\n"
                + "    page.locator(\"#loginBtn\").click()\n";

        RecordingSession session = new RecordingSession();
        session.setId("rec_capture");
        session.setRawRecordingDraft(rawDraft);
        session.setBrowserType("chromium");

        Method writeReplayScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeReplayScript", File.class, RecordingSession.class, File.class);
        writeReplayScript.setAccessible(true);
        writeReplayScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);

        assertThat(script).contains("from playwright.sync_api import sync_playwright");
        assertThat(script).contains("browser_type = getattr(playwright, \"chromium\")");
        assertThat(script).contains("context = browser.new_context(record_video_dir=");
        assertThat(script).contains("record_video_size={\"width\": 1366, \"height\": 768}");
        assertThat(script).contains("page = context.new_page()");
        assertThat(script).contains("replay_function = replay_namespace.get(\"test_example\")");
        assertThat(script).contains("replay_function(page)");
        assertThat(script).contains("page.screenshot(path=\"" + pyString(screenshotFile.getAbsolutePath()) + "\", full_page=True)");
        assertThat(script).contains("context.close()");
        assertThat(script).contains("page.video.save_as(");
        assertThat(script).contains("validation_rec_capture_video.webm");
        assertThat(script).contains("[AITESTPILOT_VIDEO_CAPTURED]");
        assertThat(script).contains("[AITESTPILOT_SCREENSHOT_CAPTURED]");
        assertThat(script).contains("[AITESTPILOT_SCREENSHOT_FAILED]");
        assertThat(script).doesNotContain("@pytest.fixture(autouse=True)");
        assertThat(script).doesNotContain("request.node.funcargs");
    }

    @Test
    void writeReplayScriptStartsVideoBeforeLoadingOptionalRawDraftDependencies() throws Exception {
        File targetDir = new File("target/test-replay-missing-dependency-video");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "replay-rec_missing_dependency.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        RecordingSession session = new RecordingSession();
        session.setId("rec_missing_dependency");
        session.setStartUrl("https://test.shop.com/login");
        session.setRawRecordingDraft(
                "from missing_optional_ocr_package import OCR\n\n"
                        + "def test_example(page) -> None:\n"
                        + "    page.goto(\"https://test.shop.com/login\")\n"
        );

        Method writeReplayScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeReplayScript", File.class, RecordingSession.class, File.class);
        writeReplayScript.setAccessible(true);
        writeReplayScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);
        int videoContextIndex = script.indexOf("context = browser.new_context(record_video_dir=");
        int pageCreationIndex = script.indexOf("page = context.new_page()");
        int startUrlNavigationIndex = script.indexOf("page.goto(START_URL");
        int rawDraftLoadIndex = script.indexOf("exec(compile(RAW_RECORDING_DRAFT");
        int videoSaveIndex = script.indexOf("page.video.save_as(FINAL_VIDEO)");

        assertThat(script).contains("RAW_RECORDING_DRAFT_B64 =");
        assertThat(script).contains("RAW_SCRIPT_FILENAME =");
        assertThat(script).contains("START_URL = \"https://test.shop.com/login\"");
        assertThat(script).doesNotContain("\nfrom missing_optional_ocr_package import OCR\n");
        assertThat(videoContextIndex).isGreaterThanOrEqualTo(0);
        assertThat(pageCreationIndex).isGreaterThan(videoContextIndex);
        assertThat(startUrlNavigationIndex).isGreaterThan(pageCreationIndex);
        assertThat(rawDraftLoadIndex).isGreaterThan(startUrlNavigationIndex);
        assertThat(rawDraftLoadIndex).isGreaterThan(videoContextIndex);
        assertThat(videoSaveIndex).isGreaterThan(rawDraftLoadIndex);
    }

    @Test
    void writeReplayScriptLoadsSelectedAuthenticationStateIntoBrowserContext() throws Exception {
        File targetDir = new File("target/test-replay-auth-state");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "replay-rec_auth_state.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        File stateFile = new File(targetDir, "buyer-state.json");
        RecordingSession session = new RecordingSession();
        session.setId("rec_auth_state");
        session.setStartUrl("https://test.shop.com/orders");
        session.setRawRecordingDraft("def test_example(page):\n    page.goto('https://test.shop.com/orders')\n");
        session.setAuthStatePath(stateFile.getAbsolutePath());

        Method writeReplayScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeReplayScript", File.class, RecordingSession.class, File.class);
        writeReplayScript.setAccessible(true);
        writeReplayScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);
        assertThat(script).contains("AUTH_STATE_PATH = \"" + pyString(stateFile.getAbsolutePath()) + "\"");
        assertThat(script).contains("storage_state=AUTH_STATE_PATH");
        assertThat(script).contains("record_video_dir=VIDEO_DIRECTORY");
    }

    @Test
    void writeReplayScriptRestoresSessionStorageBeforeOpeningThePage() throws Exception {
        File targetDir = new File("target/test-replay-auth-session");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "replay-rec_auth_session.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        File stateFile = new File(targetDir, "buyer-state.json");
        File sessionFile = new File(targetDir, "buyer-session.json");
        RecordingSession session = new RecordingSession();
        session.setId("rec_auth_session");
        session.setStartUrl("https://test.shop.com/orders");
        session.setRawRecordingDraft("def test_example(page):\n    page.goto('https://test.shop.com/orders')\n");
        session.setAuthStatePath(stateFile.getAbsolutePath());
        session.setAuthSessionStatePath(sessionFile.getAbsolutePath());

        Method writeReplayScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeReplayScript", File.class, RecordingSession.class, File.class);
        writeReplayScript.setAccessible(true);
        writeReplayScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);
        assertThat(script).contains("SESSION_STATE_PATH = \"" + pyString(sessionFile.getAbsolutePath()) + "\"");
        assertThat(script).contains("context.add_init_script(script=session_script)");
        assertThat(script.indexOf("context.add_init_script(script=session_script)"))
                .isLessThan(script.indexOf("page = context.new_page()"));
    }

    @Test
    void writeReplayScriptEmitsFailedStepMarkerWhenAnActionRaises() throws Exception {
        File targetDir = new File("target/test-replay-step-failure");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "replay-rec_step_failure.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        RecordingSession session = new RecordingSession();
        session.setId("rec_step_failure");
        session.setRawRecordingDraft(
                "from playwright.sync_api import Page\n\n"
                        + "def test_example(page: Page) -> None:\n"
                        + "    page.goto(\"https://test.shop.com/login\")\n"
                        + "    page.locator(\"#missing\").click()\n"
        );

        Method writeReplayScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeReplayScript", File.class, RecordingSession.class, File.class);
        writeReplayScript.setAccessible(true);
        writeReplayScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);

        assertThat(script).contains("sys.settrace(aitestpilot_trace)");
        assertThat(script).contains("[AITESTPILOT_STEP_FAIL]");
        assertThat(script).contains("2|click");
        assertThat(script).contains("page.set_default_timeout(5000)");
        assertThat(script).contains("[AITESTPILOT_STEP_START]");
    }

    @Test
    void writeReplayScriptMapsWrappedSoftAssertionToOriginalRawStep() throws Exception {
        File targetDir = new File("target/test-replay-soft-assertion");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "replay-rec_soft_assertion.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        RecordingSession session = new RecordingSession();
        session.setId("rec_soft_assertion");
        session.setRawRecordingDraft(
                "from playwright.sync_api import Page\n\n"
                        + "def test_example(page: Page) -> None:\n"
                        + "    page.goto(\"https://test.shop.com/login\")\n"
                        + "    page.get_by_role(\"button\", name=\"陈萃祥 \uE6DF\").click()\n"
                        + "    page.get_by_role(\"button\", name=\"订单管理\").click()\n"
        );

        Method writeReplayScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeReplayScript", File.class, RecordingSession.class, File.class);
        writeReplayScript.setAccessible(true);
        writeReplayScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);

        assertThat(script).contains("def aitestpilot_current_step_marker():");
        assertThat(script).contains("frame.f_code.co_filename == RAW_SCRIPT_FILENAME");
        assertThat(script).contains("marker = aitestpilot_current_step_marker()");
        assertThat(script).contains("AITESTPILOT_STEP_LINES = {4: \"1|navigate\", 5: \"2|assert\", 6: \"3|click\"}");
        String rawReplayDraft = decodeRawRecordingDraft(script);
        assertThat(rawReplayDraft).contains("aitestpilot_assert_visible(lambda: page.get_by_role(\"button\", name=re.compile(re.escape(\"陈萃祥\"))), \"陈萃祥\")");
        assertThat(rawReplayDraft).doesNotContain("name=\"陈萃祥 \uE6DF\").click()");
    }

    @Test
    void writeReplayScriptMapsRawStepsAndChecksLoginStateAfterSubmit() throws Exception {
        File targetDir = new File("target/test-replay-login-state");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "replay-rec_login_state.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        RecordingSession session = new RecordingSession();
        session.setId("rec_login_state");
        session.setStartUrl("https://test.shop.com/");
        session.setRawRecordingDraft(
                "from playwright.sync_api import Page\n\n"
                        + "def test_example(page: Page) -> None:\n"
                        + "    page.goto(\"https://test.shop.com/login\")\n"
                        + "    page.locator(\"#username\").fill(\"demo\")\n"
                        + "    page.locator(\"#password\").fill(\"secret\")\n"
                        + "    page.get_by_role(\"button\", name=\"submit\").click()\n"
                        + "    page.get_by_role(\"button\", name=\"confirm\").click()\n"
        );

        Method writeReplayScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeReplayScript", File.class, RecordingSession.class, File.class);
        writeReplayScript.setAccessible(true);
        writeReplayScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);

        assertThat(script).contains("AITESTPILOT_STEP_LINES = {4: \"1|navigate\", 5: \"2|input\", 6: \"3|input\", 7: \"4|click\", 8: \"5|click\"}");
        assertThat(script).contains("AITESTPILOT_LOGIN_GUARD_STEP = 5");
        assertThat(script).contains("[AITESTPILOT_LOGIN_STATE_FAILED]");
        assertThat(script).contains("login state did not change");
        assertThat(script).contains("still_on_login_url = page.url.rstrip(\"/\") == START_URL.rstrip(\"/\")");
        assertThat(script).contains("if still_on_login_url and password_inputs.count() > 0");
    }

    @Test
    void writeFallbackScreenshotScriptCapturesStartUrlWhenReplayDidNotProduceImage() throws Exception {
        File targetDir = new File("target/test-replay-fallback");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "fallback-rec_capture.py");
        File screenshotFile = new File(targetDir, "validation-final.png");

        RecordingSession session = new RecordingSession();
        session.setStartUrl("https://tktest.laiu8.cn/#/");
        session.setBrowserType("chromium");

        Method writeFallbackScreenshotScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeFallbackScreenshotScript", File.class, RecordingSession.class, File.class);
        writeFallbackScreenshotScript.setAccessible(true);
        writeFallbackScreenshotScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);

        assertThat(script).contains("sync_playwright");
        assertThat(script).contains("browser_type = getattr(playwright, \"chromium\")");
        assertThat(script).contains("page.goto(\"https://tktest.laiu8.cn/#/\"");
        assertThat(script).contains("page.screenshot(path=\"" + pyString(screenshotFile.getAbsolutePath()) + "\", full_page=True)");
        assertThat(script).contains("[AITESTPILOT_FALLBACK_SCREENSHOT_CAPTURED]");
        assertThat(script).contains("[AITESTPILOT_FALLBACK_SCREENSHOT_FAILED]");
    }

    @Test
    void writeFallbackScreenshotScriptLoadsSelectedAuthenticationState() throws Exception {
        File targetDir = new File("target/test-replay-fallback-auth-state");
        assertThat(targetDir.mkdirs() || targetDir.exists()).isTrue();
        File scriptFile = new File(targetDir, "fallback-rec-auth-state.py");
        File screenshotFile = new File(targetDir, "validation-final.png");
        File stateFile = new File(targetDir, "buyer-state.json");

        RecordingSession session = new RecordingSession();
        session.setStartUrl("https://test.shop.com/orders");
        session.setBrowserType("chromium");
        session.setAuthStatePath(stateFile.getAbsolutePath());

        Method writeFallbackScreenshotScript = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("writeFallbackScreenshotScript", File.class, RecordingSession.class, File.class);
        writeFallbackScreenshotScript.setAccessible(true);
        writeFallbackScreenshotScript.invoke(new ProcessPlaywrightReplayLauncher(), scriptFile, session, screenshotFile);

        String script = new String(Files.readAllBytes(scriptFile.toPath()), StandardCharsets.UTF_8);

        assertThat(script).contains("AUTH_STATE_PATH = \"" + pyString(stateFile.getAbsolutePath()) + "\"");
        assertThat(script).contains("context = browser.new_context(storage_state=AUTH_STATE_PATH");
        assertThat(script).contains("page = context.new_page()");
        assertThat(script).contains("context.close()");
    }

    @Test
    void replayLogRedactsAuthenticationStatePath() throws Exception {
        File stateFile = new File("target/test-replay-auth-state/secret-buyer-state.json");
        File sessionFile = new File("target/test-replay-auth-state/secret-buyer-session.json");
        RecordingSession session = new RecordingSession();
        session.setAuthStatePath(stateFile.getAbsolutePath());
        session.setAuthSessionStatePath(sessionFile.getAbsolutePath());
        Method redactAuthStatePath = ProcessPlaywrightReplayLauncher.class
                .getDeclaredMethod("redactAuthStatePath", String.class, RecordingSession.class);
        redactAuthStatePath.setAccessible(true);

        String redacted = (String) redactAuthStatePath.invoke(
                new ProcessPlaywrightReplayLauncher(),
                "unable to read storage state from " + stateFile.getAbsolutePath()
                        + " and session state from " + sessionFile.getAbsolutePath(),
                session
        );

        assertThat(redacted).contains("[AUTH_STATE_PATH]");
        assertThat(redacted).doesNotContain(stateFile.getAbsolutePath());
        assertThat(redacted).contains("[AUTH_SESSION_STATE_PATH]");
        assertThat(redacted).doesNotContain(sessionFile.getAbsolutePath());
    }

    private String pyString(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String decodeRawRecordingDraft(String script) {
        String prefix = "RAW_RECORDING_DRAFT_B64 = \"";
        int start = script.indexOf(prefix);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int end = script.indexOf("\"", start + prefix.length());
        assertThat(end).isGreaterThan(start);
        return new String(Base64.getDecoder().decode(script.substring(start + prefix.length(), end)), StandardCharsets.UTF_8);
    }
}
