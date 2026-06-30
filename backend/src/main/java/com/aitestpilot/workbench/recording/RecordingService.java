package com.aitestpilot.workbench.recording;

import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class RecordingService {

    private final Map<String, RecordingSession> sessions = new LinkedHashMap<String, RecordingSession>();
    private final AtomicInteger sequence = new AtomicInteger(1000);
    private final PlaywrightCodegenLauncher codegenLauncher;

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher) {
        this.codegenLauncher = codegenLauncher;
        seed();
    }

    public synchronized RecordingCenterSummary getCenterSummary() {
        List<RecordingSession> recordings = listNewestFirst();
        return new RecordingCenterSummary(metrics(recordings), recordings, recordings.isEmpty() ? null : recordings.get(0));
    }

    public synchronized RecordingSession get(String id) {
        RecordingSession session = sessions.get(id);
        if (session == null) {
            throw new IllegalArgumentException("Recording not found: " + id);
        }
        return session;
    }

    public synchronized RecordingSession createManual(CreateRecordingRequest request) {
        validateCreate(request);

        RecordingSession session = new RecordingSession();
        session.setId("rec_" + sequence.incrementAndGet());
        session.setRecordingMode("manual");
        session.setRecordingName(request.getRecordingName().trim());
        session.setAppId(request.getAppId());
        session.setAppName(resolveAppName(request.getAppId()));
        session.setEnvId(request.getEnvId());
        session.setEnvName(resolveEnvName(request.getEnvId()));
        session.setStartUrl(request.getStartUrl().trim());
        session.setBrowserType(defaultText(request.getBrowserType(), "chromium").toLowerCase());
        session.setCapturePolicy(request.getCapturePolicy() == null
                ? CapturePolicy.keyScreenshotAndDom()
                : request.getCapturePolicy());
        session.setStatus("draft");
        session.setStatusTone("gray");
        session.setStepCount(0);
        session.setTestPointCount(0);
        session.setCreatedAt(now());
        session.setUpdatedAt(session.getCreatedAt());
        sessions.put(session.getId(), session);
        return session;
    }

    public synchronized RecordingSession start(String id) {
        RecordingSession session = get(id);
        requireStatus(session, "draft", "failed");
        CodegenLaunch launch = codegenLauncher.launch(session);
        session.setSteps(new ArrayList<RecordingStep>());
        session.setStepCount(0);
        session.setTestPointCount(0);
        session.setDslScriptId(null);
        session.setDslDraft(null);
        session.setRawRecordingDraft(null);
        session.setPytestCode(null);
        session.setFailureReason(null);
        session.setStatus("recording");
        session.setStatusTone("run");
        session.setBrowserLaunchUrl(launch.getLaunchUrl());
        session.setCodegenLaunchStatus(launch.getStatus());
        session.setCodegenLaunchCommand(launch.getCommand());
        session.setCodegenLaunchMessage(launch.getMessage());
        session.setUpdatedAt(now());
        return session;
    }

    public synchronized RecordingSession stop(String id) {
        RecordingSession session = get(id);
        requireStatus(session, "recording");
        session.setSteps(mockSteps(session.getId(), session.getStartUrl()));
        session.setStepCount(session.getSteps().size());
        session.setRawRecordingDraft(buildRawRecordingDraft(session));
        session.setPytestCode(buildPytestCode(session));
        session.setStatus("script_review");
        session.setStatusTone("warn");
        session.setUpdatedAt(now());
        return session;
    }

    public synchronized RecordingSession convertDsl(String id) {
        RecordingSession session = get(id);
        requireStatus(session, "script_review");
        session.setDslScriptId("dsl_" + session.getId());
        session.setDslDraft(buildDslDraft(session));
        session.setStatus("converted");
        session.setStatusTone("ok");
        session.setUpdatedAt(now());
        return session;
    }

    private void seed() {
        if (!sessions.isEmpty()) {
            return;
        }

        RecordingSession login = seedSession("rec_901", "登录流程录制", "app_001", "env_test", "converted", "ok", 5);
        login.setDslScriptId("dsl_rec_901");
        login.setDslDraft(buildDslDraft(login));
        sessions.put(login.getId(), login);

        RecordingSession search = seedSession("rec_902", "搜索商品录制", "app_001", "env_test", "failed", "bad", 3);
        search.setFailureReason("元素定位失败：#searchInput 不稳定");
        sessions.put(search.getId(), search);
    }

    private RecordingSession seedSession(String id, String name, String appId, String envId, String status,
                                         String statusTone, int stepCount) {
        RecordingSession session = new RecordingSession();
        session.setId(id);
        session.setRecordingMode("manual");
        session.setRecordingName(name);
        session.setAppId(appId);
        session.setAppName(resolveAppName(appId));
        session.setEnvId(envId);
        session.setEnvName(resolveEnvName(envId));
        session.setStartUrl("https://test.shop.com/login");
        session.setBrowserType("chromium");
        session.setCapturePolicy(CapturePolicy.keyScreenshotAndDom());
        session.setStatus(status);
        session.setStatusTone(statusTone);
        session.setCreatedAt("2026-06-18 10:30");
        session.setUpdatedAt(session.getCreatedAt());
        session.setSteps(mockSteps(id, session.getStartUrl()).subList(0, stepCount));
        session.setStepCount(session.getSteps().size());
        session.setRawRecordingDraft(buildRawRecordingDraft(session));
        session.setPytestCode(buildPytestCode(session));
        return session;
    }

    private List<RecordingSession> listNewestFirst() {
        List<RecordingSession> recordings = new ArrayList<RecordingSession>(sessions.values());
        Collections.reverse(recordings);
        return recordings;
    }

    private List<RecordingCenterSummary.Metric> metrics(List<RecordingSession> recordings) {
        int manual = 0;
        int ai = 0;
        int converted = 0;
        int failed = 0;
        for (RecordingSession session : recordings) {
            if ("manual".equals(session.getRecordingMode())) {
                manual++;
            }
            if ("ai".equals(session.getRecordingMode())) {
                ai++;
            }
            if ("converted".equals(session.getStatus())) {
                converted++;
            }
            if ("failed".equals(session.getStatus())) {
                failed++;
            }
        }
        return Arrays.asList(
                new RecordingCenterSummary.Metric("总录制数", String.valueOf(recordings.size()), "我的与团队资产", "blue"),
                new RecordingCenterSummary.Metric("手动操作录制", String.valueOf(manual), "真实操作采集步骤", "cyan"),
                new RecordingCenterSummary.Metric("AI 录制", String.valueOf(ai), "后续接入智能生成", "orange"),
                new RecordingCenterSummary.Metric("成功转 DSL", String.valueOf(converted), "可进入 DSL 设计器", "green"),
                new RecordingCenterSummary.Metric("失败", String.valueOf(failed), "保留失败原因与步骤", "red")
        );
    }

    private List<RecordingStep> mockSteps(String recordingId, String startUrl) {
        return Arrays.asList(
                step(recordingId, 1, "navigate", "打开页面", startUrl, "", "ok"),
                step(recordingId, 2, "input", "输入用户名", "#username", "admin", "ok"),
                step(recordingId, 3, "input", "输入密码", "#password", "******", "ok"),
                step(recordingId, 4, "click", "点击登录按钮", "#loginBtn", "", "warn"),
                step(recordingId, 5, "assert", "断言页面标题", "page_title", "首页", "ok")
        );
    }

    private RecordingStep step(String recordingId, int index, String actionType, String title, String target,
                               String value, String status) {
        String padded = index < 10 ? "0" + index : String.valueOf(index);
        return new RecordingStep(
                index,
                actionType,
                title,
                target,
                value,
                status,
                "screenshots/" + recordingId + "/step-" + padded + ".png",
                "dom/" + recordingId + "/step-" + padded + ".html"
        );
    }

    private String buildDslDraft(RecordingSession session) {
        StringBuilder builder = new StringBuilder();
        builder.append("{\n");
        builder.append("  \"scriptId\": \"").append("dsl_").append(session.getId()).append("\",\n");
        builder.append("  \"recordingId\": \"").append(session.getId()).append("\",\n");
        builder.append("  \"steps\": [\n");
        for (int i = 0; i < session.getSteps().size(); i++) {
            RecordingStep step = session.getSteps().get(i);
            builder.append("    {\"action\": \"").append(step.getActionType()).append("\", ")
                    .append("\"target\": \"").append(step.getTarget()).append("\", ")
                    .append("\"value\": \"").append(step.getValue()).append("\"}");
            if (i < session.getSteps().size() - 1) {
                builder.append(",");
            }
            builder.append("\n");
        }
        builder.append("  ]\n");
        builder.append("}");
        return builder.toString();
    }

    private String buildRawRecordingDraft(RecordingSession session) {
        StringBuilder builder = new StringBuilder();
        builder.append("// 原始录制稿：Playwright codegen captured before cleanup\n");
        builder.append("import { test, expect } from '@playwright/test';\n\n");
        builder.append("test('").append(jsString(session.getRecordingName())).append("', async ({ page }) => {\n");
        if (session.getSteps() == null || session.getSteps().isEmpty()) {
            builder.append("  await page.goto('").append(jsString(session.getStartUrl())).append("');\n");
        } else {
            for (RecordingStep step : session.getSteps()) {
                appendRawRecordingStep(builder, step);
            }
        }
        builder.append("});\n");
        return builder.toString();
    }

    private void appendRawRecordingStep(StringBuilder builder, RecordingStep step) {
        String actionType = step.getActionType();
        if ("navigate".equals(actionType)) {
            builder.append("  await page.goto('").append(jsString(step.getTarget())).append("');\n");
            return;
        }
        if ("input".equals(actionType)) {
            builder.append("  await page.locator('").append(jsString(step.getTarget())).append("').fill('")
                    .append(jsString(step.getValue())).append("');\n");
            return;
        }
        if ("click".equals(actionType)) {
            builder.append("  await page.locator('").append(jsString(step.getTarget())).append("').click();\n");
            return;
        }
        if ("assert".equals(actionType)) {
            if ("page_title".equals(step.getTarget())) {
                builder.append("  await expect(page).toHaveTitle('").append(jsString(step.getValue())).append("');\n");
            } else {
                builder.append("  await expect(page.locator('").append(jsString(step.getTarget()))
                        .append("')).toContainText('").append(jsString(step.getValue())).append("');\n");
            }
            return;
        }
        builder.append("  // Unsupported raw action: ").append(defaultText(actionType, "unknown")).append("\n");
    }

    private String buildPytestCode(RecordingSession session) {
        StringBuilder builder = new StringBuilder();
        builder.append("from playwright.sync_api import Page, expect\n\n\n");
        builder.append("def test_login_flow(page: Page):\n");
        if (session.getSteps() == null || session.getSteps().isEmpty()) {
            builder.append("    page.goto(\"").append(pyString(session.getStartUrl())).append("\")\n");
            return builder.toString();
        }
        for (RecordingStep step : session.getSteps()) {
            appendPytestStep(builder, step);
        }
        return builder.toString();
    }

    private void appendPytestStep(StringBuilder builder, RecordingStep step) {
        String actionType = step.getActionType();
        if ("navigate".equals(actionType)) {
            builder.append("    page.goto(\"").append(pyString(step.getTarget())).append("\")\n");
            return;
        }
        if ("input".equals(actionType)) {
            builder.append("    page.locator(\"").append(pyString(step.getTarget())).append("\").fill(\"")
                    .append(pyString(step.getValue())).append("\")\n");
            return;
        }
        if ("click".equals(actionType)) {
            builder.append("    page.locator(\"").append(pyString(step.getTarget())).append("\").click()\n");
            return;
        }
        if ("assert".equals(actionType)) {
            if ("page_title".equals(step.getTarget())) {
                builder.append("    expect(page).to_have_title(\"").append(pyString(step.getValue())).append("\")\n");
            } else {
                builder.append("    expect(page.locator(\"").append(pyString(step.getTarget()))
                        .append("\")).to_contain_text(\"").append(pyString(step.getValue())).append("\")\n");
            }
            return;
        }
        builder.append("    # Unsupported recorded action: ").append(defaultText(actionType, "unknown")).append("\n");
    }

    private String pyString(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String jsString(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("'", "\\'");
    }

    private void validateCreate(CreateRecordingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Create recording request is required");
        }
        if (!"manual".equals(defaultText(request.getRecordingMode(), "manual"))) {
            throw new IllegalArgumentException("Only manual recording is supported by this endpoint");
        }
        if (isBlank(request.getRecordingName())) {
            throw new IllegalArgumentException("recordingName is required");
        }
        if (isBlank(request.getAppId())) {
            throw new IllegalArgumentException("appId is required");
        }
        if (isBlank(request.getEnvId())) {
            throw new IllegalArgumentException("envId is required");
        }
        if (isBlank(request.getStartUrl()) || !isHttpUrl(request.getStartUrl())) {
            throw new IllegalArgumentException("startUrl must be HTTP or HTTPS");
        }
    }

    private void requireStatus(RecordingSession session, String... requiredStatuses) {
        for (String requiredStatus : requiredStatuses) {
            if (requiredStatus.equals(session.getStatus())) {
                return;
            }
        }
        String requiredStatusText = String.join(" or ", requiredStatuses);
        throw new IllegalStateException("Recording " + session.getId() + " must be " + requiredStatusText
                + " but was " + session.getStatus());
    }

    private boolean isHttpUrl(String value) {
        return value.startsWith("http://") || value.startsWith("https://");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private String resolveAppName(String appId) {
        if ("app_member".equals(appId)) {
            return "会员系统";
        }
        if ("app_admin".equals(appId)) {
            return "后台系统";
        }
        return "电商系统";
    }

    private String resolveEnvName(String envId) {
        if ("env_staging".equals(envId) || "staging".equals(envId)) {
            return "staging";
        }
        if ("env_prod".equals(envId) || "prod".equals(envId)) {
            return "prod";
        }
        return "test";
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }
}
