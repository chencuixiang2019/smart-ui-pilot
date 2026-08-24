package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.common.SensitiveProcessLogWriter;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Component
public class ProcessPlaywrightReplayLauncher implements PlaywrightReplayLauncher {

    @Override
    public ReplayLaunch launch(RecordingSession session) {
        File scriptFile = resolveReplayScriptFile(session.getId());
        File logFile = resolveLogFile(session.getId());
        File screenshotFile = resolveFinalScreenshotFile(session.getId());
        File videoFile = resolveValidationVideoFile(session.getId());
        writeReplayScript(scriptFile, session, screenshotFile);
        resetArtifact(logFile);
        resetArtifact(screenshotFile);
        resetArtifact(videoFile);
        List<String> command = buildCommand(scriptFile, session);

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(scriptFile.getParentFile());
        builder.environment().put("HTTP_PROXY", "");
        builder.environment().put("HTTPS_PROXY", "");
        builder.environment().put("ALL_PROXY", "");
        builder.redirectErrorStream(true);

        try {
            Process process = builder.start();
            Thread logWriter = SensitiveProcessLogWriter.redirect(process, logFile, session.rawAuthStatePath());
            boolean completed = process.waitFor(resolveReplayTimeoutSeconds(), TimeUnit.SECONDS);
            if (!completed) {
                process.destroyForcibly();
            }
            SensitiveProcessLogWriter.await(logWriter);
            captureFallbackScreenshotIfMissing(session, screenshotFile, logFile);
            String status = completed ? (process.exitValue() == 0 ? "passed" : "failed") : "started";
            String message = completed
                    ? (process.exitValue() == 0 ? "Playwright headless validation completed." : "Playwright headless validation failed; check replay log.")
                    : "Playwright headless validation started; final screenshot will be available after the browser run finishes.";
            return new ReplayLaunch(
                    printableCommand(command),
                    status,
                    message,
                    scriptFile.getAbsolutePath()
            ).withFinalScreenshot(
                    toProjectArtifactRef(screenshotFile),
                    readScreenshotDataUrl(screenshotFile)
            ).withVideoPath(
                    isUsableArtifact(videoFile) ? toProjectArtifactRef(videoFile) : ""
            ).withLogText(redactAuthStatePath(readLogText(logFile), session));
        } catch (IOException error) {
            throw new IllegalStateException("Unable to launch Playwright replay: " + error.getMessage(), error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Playwright replay interrupted: " + error.getMessage(), error);
        }
    }

    private void captureFallbackScreenshotIfMissing(RecordingSession session, File screenshotFile, File logFile) {
        if (screenshotFile.exists() && screenshotFile.length() > 0) {
            return;
        }
        appendLog(logFile, "[AITESTPILOT_FALLBACK_SCREENSHOT] validation-final.png missing; capturing startUrl.\n");
        File fallbackScriptFile = resolveFallbackScreenshotScriptFile(session.getId());
        writeFallbackScreenshotScript(fallbackScriptFile, session, screenshotFile);
        List<String> command = buildFallbackScreenshotCommand(fallbackScriptFile);

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(fallbackScriptFile.getParentFile());
        builder.environment().put("HTTP_PROXY", "");
        builder.environment().put("HTTPS_PROXY", "");
        builder.environment().put("ALL_PROXY", "");
        builder.redirectErrorStream(true);

        try {
            Process process = builder.start();
            Thread logWriter = SensitiveProcessLogWriter.redirect(process, logFile, session.rawAuthStatePath());
            boolean completed = process.waitFor(resolveReplayTimeoutSeconds(), TimeUnit.SECONDS);
            if (!completed) {
                process.destroyForcibly();
            }
            SensitiveProcessLogWriter.await(logWriter);
            if (!completed) {
                appendLog(logFile, "[AITESTPILOT_FALLBACK_SCREENSHOT_FAILED] timeout\n");
            }
        } catch (IOException error) {
            appendLog(logFile, "[AITESTPILOT_FALLBACK_SCREENSHOT_FAILED] " + error.getMessage() + "\n");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            appendLog(logFile, "[AITESTPILOT_FALLBACK_SCREENSHOT_FAILED] interrupted: " + error.getMessage() + "\n");
        }
    }

    private List<String> buildFallbackScreenshotCommand(File scriptFile) {
        List<String> command = new ArrayList<String>();
        command.add(resolvePythonCommand());
        command.add(scriptFile.getAbsolutePath());
        return command;
    }

    private void writeFallbackScreenshotScript(File scriptFile, RecordingSession session, File screenshotFile) {
        File parent = scriptFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Unable to create replay directory: " + parent.getAbsolutePath());
        }
        File screenshotParent = screenshotFile.getParentFile();
        if (screenshotParent != null && !screenshotParent.exists() && !screenshotParent.mkdirs()) {
            throw new IllegalStateException("Unable to create screenshot directory: " + screenshotParent.getAbsolutePath());
        }
        String browserType = fallbackBrowserType(session.getBrowserType());
        String authStatePath = session.rawAuthStatePath();
        boolean hasAuthState = !isBlank(authStatePath);
        StringBuilder script = new StringBuilder();
        script.append("from playwright.sync_api import sync_playwright\n\n");
        script.append("import json\n");
        script.append("import os\n\n");
        if (hasAuthState) {
            script.append("AUTH_STATE_PATH = \"").append(pyString(authStatePath)).append("\"\n\n");
        }
        appendSessionStateHelper(script, session);
        script.append("def main():\n");
        script.append("    with sync_playwright() as playwright:\n");
        script.append("        browser_type = getattr(playwright, \"").append(pyString(browserType)).append("\")\n");
        script.append("        browser = browser_type.launch(headless=True)\n");
        script.append("        try:\n");
        if (hasAuthState) {
            script.append("            context = browser.new_context(storage_state=AUTH_STATE_PATH, viewport={\"width\": 1366, \"height\": 768})\n");
            script.append("            aitestpilot_restore_session_state(context)\n");
            script.append("            page = context.new_page()\n");
        } else {
            script.append("            page = browser.new_page(viewport={\"width\": 1366, \"height\": 768})\n");
        }
        script.append("            try:\n");
        script.append("                page.goto(\"").append(pyString(session.getStartUrl())).append("\", wait_until=\"networkidle\", timeout=15000)\n");
        script.append("            except Exception as error:\n");
        script.append("                print(f\"[AITESTPILOT_FALLBACK_NAVIGATION_WARNING] {error}\")\n");
        script.append("            page.screenshot(path=\"").append(pyString(screenshotFile.getAbsolutePath())).append("\", full_page=True)\n");
        script.append("            print(\"[AITESTPILOT_FALLBACK_SCREENSHOT_CAPTURED] ").append(pyString(screenshotFile.getAbsolutePath())).append("\")\n");
        script.append("        finally:\n");
        if (hasAuthState) {
            script.append("            context.close()\n");
        }
        script.append("            browser.close()\n\n");
        script.append("try:\n");
        script.append("    main()\n");
        script.append("except Exception as error:\n");
        script.append("    print(f\"[AITESTPILOT_FALLBACK_SCREENSHOT_FAILED] {error}\")\n");
        script.append("    raise\n");

        try {
            Files.write(scriptFile.toPath(), script.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            throw new IllegalStateException("Unable to write fallback screenshot script: " + error.getMessage(), error);
        }
    }

    private void appendLog(File logFile, String text) {
        try {
            Files.write(logFile.toPath(), text.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // The replay result still carries the process status even when logging cannot be appended.
        }
    }

    private void appendSessionStateHelper(StringBuilder script, RecordingSession session) {
        script.append("SESSION_STATE_PATH = \"")
                .append(pyString(defaultText(session.rawAuthSessionStatePath(), "")))
                .append("\"\n\n");
        script.append("def aitestpilot_restore_session_state(context):\n");
        script.append("    if not SESSION_STATE_PATH or not os.path.isfile(SESSION_STATE_PATH):\n");
        script.append("        return\n");
        script.append("    with open(SESSION_STATE_PATH, \"r\", encoding=\"utf-8\") as handle:\n");
        script.append("        session_state = json.load(handle)\n");
        script.append("    session_script = \"(() => { const state = \" + json.dumps(session_state, ensure_ascii=False) + \"; const origin = (state.origins || []).find((item) => item.origin === window.location.origin); if (!origin) return; for (const item of (origin.sessionStorage || [])) sessionStorage.setItem(item.name, item.value); })();\"\n");
        script.append("    context.add_init_script(script=session_script)\n\n");
    }

    private String redactAuthStatePath(String text, RecordingSession session) {
        if (isBlank(text) || session == null) {
            return text;
        }
        String redacted = redactPath(text, session.rawAuthStatePath(), "[AUTH_STATE_PATH]");
        return redactPath(redacted, session.rawAuthSessionStatePath(), "[AUTH_SESSION_STATE_PATH]");
    }

    private String redactPath(String text, String path, String marker) {
        if (isBlank(path)) {
            return text;
        }
        return text
                .replace(path.replace("\\", "\\\\"), marker)
                .replace(path.replace('\\', '/'), marker)
                .replace(path, marker);
    }

    private List<String> buildCommand(File scriptFile, RecordingSession session) {
        List<String> command = new ArrayList<String>();
        command.add(resolvePythonCommand());
        command.add(scriptFile.getAbsolutePath());
        return command;
    }

    private void resetArtifact(File artifact) {
        if (artifact == null || !artifact.exists()) {
            return;
        }
        try {
            Files.deleteIfExists(artifact.toPath());
        } catch (IOException error) {
            throw new IllegalStateException("Unable to reset replay artifact: " + artifact.getAbsolutePath(), error);
        }
    }

    private void writeReplayScript(File scriptFile, RecordingSession session, File screenshotFile) {
        File parent = scriptFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Unable to create replay directory: " + parent.getAbsolutePath());
        }
        File screenshotParent = screenshotFile.getParentFile();
        if (screenshotParent != null && !screenshotParent.exists() && !screenshotParent.mkdirs()) {
            throw new IllegalStateException("Unable to create screenshot directory: " + screenshotParent.getAbsolutePath());
        }
        File videoFile = resolveValidationVideoFile(session.getId());
        File videoParent = videoFile.getParentFile();
        if (videoParent != null && !videoParent.exists() && !videoParent.mkdirs()) {
            throw new IllegalStateException("Unable to create validation video directory: " + videoParent.getAbsolutePath());
        }

        String rawRecordingDraft = PlaywrightReplayDrafts.prepareForReplay(defaultText(session.getRawRecordingDraft(), ""));
        String replayFunctionName = detectReplayFunctionName(rawRecordingDraft);
        String rawRecordingDraftBase64 = Base64.getEncoder()
                .encodeToString(rawRecordingDraft.getBytes(StandardCharsets.UTF_8));
        List<ReplayStepMarker> replayStepMarkers = detectReplayStepMarkers(rawRecordingDraft);
        LoginReplayGuard loginReplayGuard = detectLoginReplayGuard(rawRecordingDraft, replayStepMarkers.size());
        String browserType = fallbackBrowserType(session.getBrowserType());
        StringBuilder script = new StringBuilder();
        script.append("from playwright.sync_api import sync_playwright\n\n");
        script.append("import base64\n");
        script.append("import json\n");
        script.append("import os\n");
        script.append("import re\n");
        script.append("import sys\n\n");
        script.append("try:\n");
        script.append("    sys.stdout.reconfigure(encoding=\"utf-8\", errors=\"replace\")\n");
        script.append("    sys.stderr.reconfigure(encoding=\"utf-8\", errors=\"replace\")\n");
        script.append("except Exception:\n");
        script.append("    pass\n\n");
        script.append("VIDEO_DIRECTORY = \"").append(pyString(videoParent.getAbsolutePath())).append("\"\n");
        script.append("FINAL_VIDEO = \"").append(pyString(videoFile.getAbsolutePath())).append("\"\n\n");
        script.append("AUTH_STATE_PATH = \"").append(pyString(defaultText(session.rawAuthStatePath(), ""))).append("\"\n");
        script.append("START_URL = \"").append(pyString(defaultText(session.getStartUrl(), ""))).append("\"\n\n");
        appendSessionStateHelper(script, session);
        script.append("RAW_RECORDING_DRAFT_B64 = \"").append(rawRecordingDraftBase64).append("\"\n");
        script.append("RAW_RECORDING_DRAFT = base64.b64decode(RAW_RECORDING_DRAFT_B64).decode(\"utf-8\")\n");
        script.append("RAW_SCRIPT_FILENAME = __file__ + \"::raw-recording\"\n\n");
        script.append("AITESTPILOT_STEP_LINES = {");
        for (int i = 0; i < replayStepMarkers.size(); i++) {
            if (i > 0) {
                script.append(", ");
            }
            ReplayStepMarker marker = replayStepMarkers.get(i);
            script.append(marker.lineNumber)
                    .append(": \"")
                    .append(marker.index)
                    .append("|")
                    .append(marker.actionType)
                    .append("\"");
        }
        script.append("}\n");
        script.append("AITESTPILOT_FAILED_STEP_LINES = set()\n");
        script.append("AITESTPILOT_SOFT_ASSERT_DEPTH = 0\n");
        script.append("AITESTPILOT_LOGIN_GUARD_STEP = ").append(loginReplayGuard.failureStepIndex).append("\n\n");
        script.append("def aitestpilot_trace(frame, event, arg):\n");
        script.append("    if frame.f_code.co_filename == RAW_SCRIPT_FILENAME:\n");
        script.append("        marker = AITESTPILOT_STEP_LINES.get(frame.f_lineno)\n");
        script.append("        if marker is not None and event == \"line\":\n");
        script.append("            print(\"[AITESTPILOT_STEP_START] \" + marker)\n");
        script.append("        if marker is not None and event == \"exception\" and AITESTPILOT_SOFT_ASSERT_DEPTH <= 0 and frame.f_lineno not in AITESTPILOT_FAILED_STEP_LINES:\n");
        script.append("            AITESTPILOT_FAILED_STEP_LINES.add(frame.f_lineno)\n");
        script.append("            print(\"[AITESTPILOT_STEP_FAIL] \" + marker + \"|\" + str(arg[1]))\n");
        script.append("    return aitestpilot_trace\n\n");
        script.append("def aitestpilot_current_step_marker():\n");
        script.append("    frame = sys._getframe(1)\n");
        script.append("    while frame is not None:\n");
        script.append("        if frame.f_code.co_filename == RAW_SCRIPT_FILENAME:\n");
        script.append("            marker = AITESTPILOT_STEP_LINES.get(frame.f_lineno)\n");
        script.append("            if marker is not None:\n");
        script.append("                return marker\n");
        script.append("        frame = frame.f_back\n");
        script.append("    return \"0|assert\"\n\n");
        script.append("def aitestpilot_safe_text(value):\n");
        script.append("    text = str(value)\n");
        script.append("    return \"\".join(ch for ch in text if not (\"\\ue000\" <= ch <= \"\\uf8ff\"))\n\n");
        script.append("def aitestpilot_soft_assert(action, label):\n");
        script.append("    global AITESTPILOT_SOFT_ASSERT_DEPTH\n");
        script.append("    marker = aitestpilot_current_step_marker()\n");
        script.append("    AITESTPILOT_SOFT_ASSERT_DEPTH += 1\n");
        script.append("    try:\n");
        script.append("        action()\n");
        script.append("    except Exception as error:\n");
        script.append("        print(\"[AITESTPILOT_STEP_SOFT_FAIL] \" + marker + \"|\" + aitestpilot_safe_text(label) + \"|\" + aitestpilot_safe_text(error))\n\n");
        script.append("    finally:\n");
        script.append("        AITESTPILOT_SOFT_ASSERT_DEPTH -= 1\n\n");
        script.append("def aitestpilot_assert_visible(locator_factory, label):\n");
        script.append("    def action():\n");
        script.append("        locator = locator_factory()\n");
        script.append("        locator.first.wait_for(state=\"visible\", timeout=3000)\n");
        script.append("    aitestpilot_soft_assert(action, label)\n\n");
        script.append("def aitestpilot_assert_condition(condition_factory, label, message_factory=None):\n");
        script.append("    def action():\n");
        script.append("        if not condition_factory():\n");
        script.append("            detail = message_factory() if callable(message_factory) else label\n");
        script.append("            raise AssertionError(detail)\n");
        script.append("    aitestpilot_soft_assert(action, label)\n\n");
        script.append("def aitestpilot_replay_main():\n");
        script.append("    with sync_playwright() as playwright:\n");
        script.append("        browser_type = getattr(playwright, \"").append(pyString(browserType)).append("\")\n");
        script.append("        browser = browser_type.launch(headless=True)\n");
        script.append("        context = None\n");
        script.append("        page = None\n");
        script.append("        try:\n");
        if (isBlank(session.rawAuthStatePath())) {
            script.append("            context = browser.new_context(record_video_dir=VIDEO_DIRECTORY, record_video_size={\"width\": 1366, \"height\": 768})\n");
        } else {
            script.append("            context = browser.new_context(storage_state=AUTH_STATE_PATH, record_video_dir=VIDEO_DIRECTORY, record_video_size={\"width\": 1366, \"height\": 768})\n");
        }
        script.append("            aitestpilot_restore_session_state(context)\n");
        script.append("            page = context.new_page()\n");
        script.append("            page.set_default_timeout(5000)\n");
        script.append("            page.set_default_navigation_timeout(15000)\n");
        script.append("            if START_URL:\n");
        script.append("                try:\n");
        script.append("                    page.goto(START_URL, wait_until=\"domcontentloaded\", timeout=15000)\n");
        script.append("                    page.wait_for_timeout(500)\n");
        script.append("                except Exception as error:\n");
        script.append("                    print(f\"[AITESTPILOT_PRELOAD_WARNING] {error}\")\n");
        script.append("            sys.settrace(aitestpilot_trace)\n");
        script.append("            try:\n");
        script.append("                replay_namespace = {\"__name__\": \"aitestpilot_raw_recording\", \"re\": re, \"aitestpilot_soft_assert\": aitestpilot_soft_assert, \"aitestpilot_assert_visible\": aitestpilot_assert_visible, \"aitestpilot_assert_condition\": aitestpilot_assert_condition}\n");
        script.append("                exec(compile(RAW_RECORDING_DRAFT, RAW_SCRIPT_FILENAME, \"exec\"), replay_namespace, replay_namespace)\n");
        script.append("                replay_function = replay_namespace.get(\"")
                .append(pyString(defaultText(replayFunctionName, ""))).append("\")\n");
        script.append("                if not callable(replay_function):\n");
        script.append("                    raise RuntimeError(\"No Playwright codegen test function with a page argument was found.\")\n");
        script.append("                replay_function(page)\n");
        script.append("            finally:\n");
        script.append("                sys.settrace(None)\n");
        script.append("            if AITESTPILOT_LOGIN_GUARD_STEP > 0:\n");
        script.append("                page.wait_for_timeout(800)\n");
        script.append("                still_on_login_url = page.url.rstrip(\"/\") == START_URL.rstrip(\"/\")\n");
        script.append("                password_inputs = page.locator(\"input[type='password']\")\n");
        script.append("                if still_on_login_url and password_inputs.count() > 0 and password_inputs.first.is_visible():\n");
        script.append("                    print(\"[AITESTPILOT_LOGIN_STATE_FAILED] password input is still visible after submit\")\n");
        script.append("                    print(\"[AITESTPILOT_STEP_FAIL] \" + str(AITESTPILOT_LOGIN_GUARD_STEP) + \"|login state did not change\")\n");
        script.append("                    raise RuntimeError(\"Login did not reach an authenticated state after submit.\")\n");
        script.append("            try:\n");
        script.append("                page.wait_for_load_state(\"networkidle\", timeout=5000)\n");
        script.append("            except Exception as error:\n");
        script.append("                print(f\"[AITESTPILOT_NETWORKIDLE_WARNING] {error}\")\n");
        script.append("        finally:\n");
        script.append("            if page is not None:\n");
        script.append("                try:\n");
        script.append("                    page.screenshot(path=\"").append(pyString(screenshotFile.getAbsolutePath())).append("\", full_page=True)\n");
        script.append("                    print(\"[AITESTPILOT_SCREENSHOT_CAPTURED] ").append(pyString(screenshotFile.getAbsolutePath())).append("\")\n");
        script.append("                except Exception as error:\n");
        script.append("                    print(f\"[AITESTPILOT_SCREENSHOT_FAILED] {error}\")\n");
        script.append("            if context is not None:\n");
        script.append("                try:\n");
        script.append("                    context.close()\n");
        script.append("                    if page is not None and page.video is not None:\n");
        script.append("                        page.video.save_as(FINAL_VIDEO)\n");
        script.append("                        print(\"[AITESTPILOT_VIDEO_CAPTURED] \" + FINAL_VIDEO)\n");
        script.append("                except Exception as error:\n");
        script.append("                    print(f\"[AITESTPILOT_VIDEO_FAILED] {error}\")\n");
        script.append("            browser.close()\n\n");
        script.append("if __name__ == \"__main__\":\n");
        script.append("    aitestpilot_replay_main()\n");

        try {
            Files.write(scriptFile.toPath(), script.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            throw new IllegalStateException("Unable to write replay script: " + error.getMessage(), error);
        }
    }

    private String detectReplayFunctionName(String rawRecordingDraft) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?m)^\\s*def\\s+(test_[A-Za-z0-9_]+)\\s*\\(\\s*page(?:\\s*:[^)]*)?\\)\\s*(?:->\\s*[^:]+)?\\s*:")
                .matcher(defaultText(rawRecordingDraft, ""));
        return matcher.find() ? matcher.group(1) : null;
    }

    private List<ReplayStepMarker> detectReplayStepMarkers(String rawRecordingDraft) {
        List<ReplayStepMarker> markers = new ArrayList<ReplayStepMarker>();
        String[] lines = defaultText(rawRecordingDraft, "").split("\\r?\\n", -1);
        int stepIndex = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            String actionType = replayActionType(line);
            if (actionType != null) {
                stepIndex++;
                markers.add(new ReplayStepMarker(i + 1, stepIndex, actionType));
            }
        }
        return markers;
    }

    private LoginReplayGuard detectLoginReplayGuard(String rawRecordingDraft, int stepCount) {
        boolean usernameFilled = false;
        boolean passwordFilled = false;
        int stepIndex = 0;
        for (String rawLine : rawRecordingDraft.split("\\r?\\n")) {
            String line = rawLine.trim();
            String actionType = replayActionType(line);
            if (actionType == null) {
                continue;
            }
            stepIndex++;
            String normalizedLine = line.toLowerCase(Locale.ROOT);
            if ("input".equals(actionType)
                    && (normalizedLine.contains("username") || normalizedLine.contains("account")
                    || line.contains("用户名") || line.contains("账号"))) {
                usernameFilled = true;
            }
            if ("input".equals(actionType)
                    && (normalizedLine.contains("password") || line.contains("密码"))) {
                passwordFilled = true;
            }
            if (usernameFilled && passwordFilled && "click".equals(actionType)
                    && isLoginSubmitAction(line, normalizedLine)) {
                return new LoginReplayGuard(stepIndex < stepCount ? stepIndex + 1 : stepIndex);
            }
        }
        return LoginReplayGuard.none();
    }

    private String replayActionType(String line) {
        return PlaywrightReplayDrafts.replayActionType(line);
    }

    private boolean isLoginSubmitAction(String line, String normalizedLine) {
        return line.contains("提交") || line.contains("登录")
                || normalizedLine.contains("submit") || normalizedLine.contains("login");
    }

    private static class ReplayStepMarker {
        private final int lineNumber;
        private final int index;
        private final String actionType;

        private ReplayStepMarker(int lineNumber, int index, String actionType) {
            this.lineNumber = lineNumber;
            this.index = index;
            this.actionType = actionType;
        }
    }

    private static class LoginReplayGuard {
        private final int failureStepIndex;

        private LoginReplayGuard(int failureStepIndex) {
            this.failureStepIndex = failureStepIndex;
        }

        private static LoginReplayGuard none() {
            return new LoginReplayGuard(0);
        }
    }

    private File resolveReplayScriptFile(String recordingId) {
        return new File(resolveLogsDir(), "replay-" + recordingId + ".py");
    }

    private File resolveFallbackScreenshotScriptFile(String recordingId) {
        return new File(resolveLogsDir(), "fallback-screenshot-" + recordingId + ".py");
    }

    private File resolveLogFile(String recordingId) {
        return new File(resolveLogsDir(), "replay-" + recordingId + ".log");
    }

    private File resolveFinalScreenshotFile(String recordingId) {
        return new File(new File(new File(resolveProjectRoot(), "screenshots"), recordingId), "validation-final.png");
    }

    private File resolveValidationVideoFile(String recordingId) {
        return new File(new File(new File(resolveProjectRoot(), "videos"), recordingId),
                "validation_" + recordingId + "_video.webm");
    }

    private boolean isUsableArtifact(File artifact) {
        return artifact != null && artifact.exists() && artifact.length() > 0;
    }

    private File resolveLogsDir() {
        File logsDir = new File(resolveProjectRoot(), "logs");
        if (!logsDir.exists() && !logsDir.mkdirs()) {
            throw new IllegalStateException("Unable to create logs directory: " + logsDir.getAbsolutePath());
        }
        return logsDir;
    }

    private File resolveProjectRoot() {
        File backendDir = new File(System.getProperty("user.dir"));
        File projectRoot = backendDir.getParentFile();
        return projectRoot == null ? backendDir : projectRoot;
    }

    private String resolvePythonCommand() {
        String configured = System.getProperty("aitestpilot.python.command");
        if (isBlank(configured)) {
            configured = System.getenv("PYTHON_COMMAND");
        }
        if (!isBlank(configured)) {
            return configured.trim();
        }
        String pathPython = resolvePythonCommandFromPath(System.getenv("PATH"));
        if (!isBlank(pathPython)) {
            return pathPython;
        }
        return isWindows() ? "py.exe" : "python";
    }

    private String resolvePythonCommandFromPath(String pathValue) {
        if (isBlank(pathValue)) {
            return null;
        }
        String executableName = isWindows() ? "python.exe" : "python";
        String[] entries = pathValue.split(java.util.regex.Pattern.quote(File.pathSeparator));
        for (String entry : entries) {
            String directory = cleanPathEntry(entry);
            if (isBlank(directory)) {
                continue;
            }
            File candidate = new File(directory, executableName);
            if (candidate.isFile() && !isWindowsAppsExecutionAlias(candidate)) {
                return candidate.getAbsolutePath();
            }
        }
        return null;
    }

    private boolean isWindowsAppsExecutionAlias(File candidate) {
        String normalized = candidate.getAbsolutePath().replace('/', '\\').toLowerCase(Locale.ROOT);
        return normalized.contains("\\windowsapps\\");
    }

    private String cleanPathEntry(String value) {
        String result = defaultText(value, "");
        if (result.length() >= 2 && result.startsWith("\"") && result.endsWith("\"")) {
            return result.substring(1, result.length() - 1).trim();
        }
        return result;
    }

    private int resolveReplayTimeoutSeconds() {
        String configured = System.getProperty("aitestpilot.replay.timeout.seconds");
        if (isBlank(configured)) {
            configured = System.getenv("AITESTPILOT_REPLAY_TIMEOUT_SECONDS");
        }
        if (!isBlank(configured)) {
            try {
                return Math.max(3, Integer.parseInt(configured.trim()));
            } catch (NumberFormatException ignored) {
                return 300;
            }
        }
        return 300;
    }

    private String readScreenshotDataUrl(File screenshotFile) {
        if (!screenshotFile.exists()) {
            return null;
        }
        try {
            byte[] bytes = Files.readAllBytes(screenshotFile.toPath());
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (IOException error) {
            return null;
        }
    }

    private String readLogText(File logFile) {
        if (!logFile.exists()) {
            return "";
        }
        try {
            byte[] bytes = Files.readAllBytes(logFile.toPath());
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException error) {
            return "";
        }
    }

    private String toProjectArtifactRef(File file) {
        File root = resolveProjectRoot();
        String absolute = file.getAbsolutePath();
        String prefix = root.getAbsolutePath();
        if (absolute.startsWith(prefix)) {
            String relative = absolute.substring(prefix.length());
            while (relative.startsWith(File.separator)) {
                relative = relative.substring(1);
            }
            return relative.replace(File.separatorChar, '/');
        }
        return absolute;
    }

    private String printableCommand(List<String> command) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < command.size(); i++) {
            if (i > 0) {
                builder.append(" ");
            }
            builder.append(command.get(i));
        }
        return builder.toString();
    }

    private String pyString(String value) {
        return defaultText(value, "").replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String fallbackBrowserType(String value) {
        String browserType = defaultText(value, "chromium").toLowerCase();
        if ("firefox".equals(browserType) || "webkit".equals(browserType)) {
            return browserType;
        }
        return "chromium";
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }
}
