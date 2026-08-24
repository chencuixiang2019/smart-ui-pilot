package com.aitestpilot.workbench.recording;

import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class AiRecordingService {

    private final Map<String, AiRecordingTask> tasks = new LinkedHashMap<String, AiRecordingTask>();
    private final AtomicInteger sequence = new AtomicInteger(2000);
    private final RecordingService recordingService;

    public AiRecordingService(RecordingService recordingService) {
        this.recordingService = recordingService;
    }

    public synchronized AiRecordingTask create(CreateAiRecordingRequest request) {
        validateCreate(request);

        String aiTaskId = "ai_" + sequence.incrementAndGet();
        RecordingSession session = recordingService.createAiRecordingSession(request, aiTaskId);
        RecordingSession launchSession = session;
        if (shouldLaunchCodegen(request)) {
            launchSession = recordingService.start(session.getId());
            launchSession = recordingService.startAiAutomation(session.getId());
        }
        String createdAt = now();

        AiRecordingTask task = new AiRecordingTask();
        task.setAiTaskId(aiTaskId);
        task.setRecordingId(session.getId());
        task.setAppId(request.getAppId());
        task.setEnvId(request.getEnvId());
        task.setBusinessGoal(request.getBusinessGoal().trim());
        task.setStartUrl(request.getStartUrl().trim());
        task.setAuthProfileId(session.getAuthProfileId());
        task.setAuthProfileName(session.getAuthProfileName());
        task.setAuthProfileVersion(session.getAuthProfileVersion());
        task.setNaturalLanguageScript(defaultText(request.getNaturalLanguageScript(), request.getBusinessGoal()));
        task.setNaturalLanguageScriptYaml(defaultText(request.getNaturalLanguageScriptYaml(), ""));
        task.setExecutionMode(defaultText(request.getExecutionMode(), "ai"));
        task.setAiApiEndpoint(session.getAiApiEndpoint());
        task.setAiApiToken(session.rawAiApiToken());
        task.setBrowserLaunchUrl(launchSession.getBrowserLaunchUrl());
        task.setCodegenLaunchStatus(launchSession.getCodegenLaunchStatus());
        task.setCodegenLaunchCommand(launchSession.getCodegenLaunchCommand());
        task.setCodegenLaunchMessage(launchSession.getCodegenLaunchMessage());
        task.setCodegenOutputPath(launchSession.getCodegenOutputPath());
        task.setAiExecutionStatus(launchSession.getAiExecutionStatus());
        task.setAiExecutionCommand(launchSession.getAiExecutionCommand());
        task.setAiExecutionMessage(launchSession.getAiExecutionMessage());
        task.setAiExecutionScriptPath(launchSession.getAiExecutionScriptPath());
        task.setAiExecutionLogPath(launchSession.getAiExecutionLogPath());
        task.setAllowScope(normalizeScope(request));
        task.setDeniedActions(request.getDeniedActions() == null
                ? new ArrayList<String>()
                : new ArrayList<String>(request.getDeniedActions()));
        task.setAccountStrategy(defaultText(request.getAccountStrategy(), "account_pool"));
        task.setOutputFormat(defaultText(request.getOutputFormat(), "json_yaml"));
        task.setMinConfidence(request.getMinConfidence() == null ? 85 : request.getMinConfidence());
        task.setStatus("created");
        task.setElementCount(0);
        task.setTestPointCount(0);
        task.setCreatedAt(createdAt);
        task.setUpdatedAt(createdAt);
        tasks.put(aiTaskId, task);
        return task;
    }

    private boolean shouldLaunchCodegen(CreateAiRecordingRequest request) {
        return "ai".equalsIgnoreCase(defaultText(request.getExecutionMode(), "ai"));
    }

    public synchronized AiRecordingTask get(String aiTaskId) {
        AiRecordingTask task = tasks.get(aiTaskId);
        if (task == null) {
            throw new IllegalArgumentException("AI recording task not found: " + aiTaskId);
        }
        return task;
    }

    public synchronized AiRecordingTask scanElements(String aiTaskId) {
        AiRecordingTask task = get(aiTaskId);
        List<AiRecordingElement> elements = defaultElements();
        task.setElements(elements);
        task.setElementCount(elements.size());
        task.setStatus("elements_scanned");
        touch(task);
        return task;
    }

    public synchronized List<AiRecordingElement> elements(String aiTaskId) {
        AiRecordingTask task = get(aiTaskId);
        return task.getElements();
    }

    public synchronized AiRecordingTask generateTestPoints(String aiTaskId) {
        AiRecordingTask task = get(aiTaskId);
        if (task.getElements() == null || task.getElements().isEmpty()) {
            scanElements(aiTaskId);
        }
        task.setTestPointCount(4);
        task.setStatus("test_points_generated");
        touch(task);
        return task;
    }

    public synchronized AiRecordingTask reviewTestPoints(String aiTaskId, AiRecordingReviewRequest request) {
        AiRecordingTask task = get(aiTaskId);
        task.setReviewStatus(resolveReviewStatus(request));
        task.setStatus("test_points_reviewed");
        touch(task);
        return task;
    }

    public synchronized AiRecordingTask generateDsl(String aiTaskId, AiRecordingDslRequest request) {
        AiRecordingTask task = get(aiTaskId);
        task.setFormatType(request == null ? task.getOutputFormat() : defaultText(request.getFormatType(), task.getOutputFormat()));
        task.setDslScriptId("dsl_" + task.getRecordingId());
        task.setStatus("dsl_generated");
        touch(task);
        return task;
    }

    public synchronized AiRecordingTask dryRun(String aiTaskId) {
        AiRecordingTask task = get(aiTaskId);
        task.setDryRunStatus("passed");
        task.setStatus("dry_run_passed");
        touch(task);
        return task;
    }

    public synchronized AiRecordingTask reviewScript(String aiTaskId, AiRecordingReviewRequest request) {
        AiRecordingTask task = get(aiTaskId);
        task.setScriptReviewStatus(resolveReviewStatus(request));
        task.setStatus("script_reviewed");
        touch(task);
        return task;
    }

    public synchronized AiRecordingTask publish(String aiTaskId) {
        AiRecordingTask task = get(aiTaskId);
        if (isBlank(task.getDslScriptId())) {
            task.setDslScriptId("dsl_" + task.getRecordingId());
        }
        if (task.getTestPointCount() == 0) {
            task.setTestPointCount(4);
        }
        task.setPublishStatus("published");
        task.setStatus("published");
        touch(task);
        recordingService.publishAiRecording(task.getRecordingId(), task.getTestPointCount(), task.getDslScriptId());
        return task;
    }

    private List<AiRecordingElement> defaultElements() {
        return Arrays.asList(
                new AiRecordingElement("#username", "textbox", "用户名", "high"),
                new AiRecordingElement("#password", "textbox", "密码", "high"),
                new AiRecordingElement("#loginBtn", "button", "登录", "high"),
                new AiRecordingElement("#searchInput", "textbox", "商品搜索", "medium"),
                new AiRecordingElement("#cartButton", "button", "加入购物车", "medium")
        );
    }

    private List<String> normalizeScope(CreateAiRecordingRequest request) {
        if (request.getAllowScope() != null && !request.getAllowScope().isEmpty()) {
            return new ArrayList<String>(request.getAllowScope());
        }
        return Arrays.asList(request.getStartUrl().trim());
    }

    private String resolveReviewStatus(AiRecordingReviewRequest request) {
        return request == null ? "approved" : defaultText(request.getReviewStatus(), "approved");
    }

    private void validateCreate(CreateAiRecordingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("AI recording request is required");
        }
        if (isBlank(request.getBusinessGoal())) {
            throw new IllegalArgumentException("businessGoal is required");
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

    private void touch(AiRecordingTask task) {
        task.setUpdatedAt(now());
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

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }
}
