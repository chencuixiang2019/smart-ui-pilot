package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.authstate.AuthStateProfile;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.aitestpilot.workbench.data.DataManagementService;
import com.aitestpilot.workbench.scriptvariable.ScriptVariableService;
import com.aitestpilot.workbench.settings.AiProviderConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class RecordingService {

    private static final String REPLAY_STARTED_MESSAGE = "已在后台发起 Playwright 无头执行验证，请查看左侧控制台日志和右侧最终状态截图。";

    private final Map<String, RecordingSession> sessions = new LinkedHashMap<String, RecordingSession>();
    private final AtomicInteger sequence = new AtomicInteger(1000);
    private final PlaywrightCodegenLauncher codegenLauncher;
    private final PlaywrightReplayLauncher replayLauncher;
    private final DataManagementService dataManagementService;
    private final AiVisionRecordingLauncher aiVisionRecordingLauncher;
    private final AiProviderConfigService aiProviderConfigService;
    private final AuthStateService authStateService;
    private final ScriptVariableService scriptVariableService;
    private final RecordingSessionStore recordingSessionStore;

    @Autowired
    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher,
                            DataManagementService dataManagementService,
                            AiVisionRecordingLauncher aiVisionRecordingLauncher,
                            AiProviderConfigService aiProviderConfigService,
                            AuthStateService authStateService,
                            ScriptVariableService scriptVariableService,
                            RecordingSessionStore recordingSessionStore) {
        this.codegenLauncher = codegenLauncher;
        this.replayLauncher = replayLauncher;
        this.dataManagementService = dataManagementService;
        this.aiVisionRecordingLauncher = aiVisionRecordingLauncher;
        this.aiProviderConfigService = aiProviderConfigService;
        this.authStateService = authStateService;
        this.scriptVariableService = scriptVariableService;
        this.recordingSessionStore = recordingSessionStore;
        seed();
        restorePersistedSessions();
        persistSessions();
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher,
                            DataManagementService dataManagementService,
                            AiVisionRecordingLauncher aiVisionRecordingLauncher,
                            AiProviderConfigService aiProviderConfigService,
                            AuthStateService authStateService,
                            ScriptVariableService scriptVariableService) {
        this(codegenLauncher, replayLauncher, dataManagementService, aiVisionRecordingLauncher,
                aiProviderConfigService, authStateService, scriptVariableService,
                RecordingSessionStore.disabled());
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher,
                            DataManagementService dataManagementService,
                            AiVisionRecordingLauncher aiVisionRecordingLauncher,
                            AiProviderConfigService aiProviderConfigService,
                            AuthStateService authStateService) {
        this(codegenLauncher, replayLauncher, dataManagementService, aiVisionRecordingLauncher,
                aiProviderConfigService, authStateService, new ScriptVariableService(dataManagementService));
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher,
                            DataManagementService dataManagementService,
                            AiVisionRecordingLauncher aiVisionRecordingLauncher,
                            AiProviderConfigService aiProviderConfigService) {
        this(codegenLauncher, replayLauncher, dataManagementService, aiVisionRecordingLauncher,
                aiProviderConfigService, null);
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher,
                            DataManagementService dataManagementService,
                            AiVisionRecordingLauncher aiVisionRecordingLauncher) {
        this(codegenLauncher, replayLauncher, dataManagementService, aiVisionRecordingLauncher,
                new AiProviderConfigService());
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher,
                            DataManagementService dataManagementService) {
        this(codegenLauncher, replayLauncher, dataManagementService, new NoopAiVisionRecordingLauncher());
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher,
                            DataManagementService dataManagementService,
                            ScriptVariableService scriptVariableService) {
        this(codegenLauncher, replayLauncher, dataManagementService, new NoopAiVisionRecordingLauncher(),
                new AiProviderConfigService(), null, scriptVariableService);
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher, PlaywrightReplayLauncher replayLauncher) {
        this(codegenLauncher, replayLauncher, new DataManagementService());
    }

    public RecordingService(PlaywrightCodegenLauncher codegenLauncher) {
        this(codegenLauncher, new ProcessPlaywrightReplayLauncher());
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
        session.setAppName(dataManagementService.applicationLabel(request.getAppId()));
        session.setEnvId(request.getEnvId());
        session.setEnvName(dataManagementService.environmentLabel(request.getEnvId()));
        session.setStartUrl(request.getStartUrl().trim());
        session.setBrowserType(defaultText(request.getBrowserType(), "chromium").toLowerCase());
        bindAuthProfile(request.getAuthProfileId(), session);
        session.setCapturePolicy(CapturePolicy.fullVideoOnly());
        session.setStatus("draft");
        session.setStatusTone("gray");
        clearScriptConfirmation(session);
        clearAiExecutionState(session);
        markRecordingVideoPending(session);
        session.setStepCount(0);
        session.setTestPointCount(0);
        session.setCreatedAt(now());
        session.setUpdatedAt(session.getCreatedAt());
        sessions.put(session.getId(), session);
        persistSessions();
        return session;
    }

    public synchronized RecordingSession importDraft(ImportRecordingRequest request) {
        validateImport(request);

        RecordingSession session = new RecordingSession();
        session.setId("rec_" + sequence.incrementAndGet());
        session.setRecordingMode("manual");
        session.setRecordingName(request.getRecordingName().trim());
        session.setAppId(request.getAppId());
        session.setAppName(dataManagementService.applicationLabel(request.getAppId()));
        session.setEnvId(request.getEnvId());
        session.setEnvName(dataManagementService.environmentLabel(request.getEnvId()));
        session.setStartUrl(request.getStartUrl().trim());
        session.setBrowserType(defaultText(request.getBrowserType(), "chromium").toLowerCase());
        session.setCapturePolicy(CapturePolicy.keyScreenshotAndDom());
        session.setStatus("script_review");
        session.setStatusTone("warn");
        session.setSourceFileName(sanitizeSourceFileName(request.getSourceFileName()));
        clearScriptConfirmation(session);
        session.setSteps(mockSteps(session.getId(), session.getStartUrl()));
        session.setStepCount(session.getSteps().size());
        session.setTestPointCount(0);
        session.setRawRecordingDraft(request.getRawRecordingDraft());
        session.setPytestCode(isPythonPytestDraft(request.getRawRecordingDraft())
                ? request.getRawRecordingDraft()
                : buildPytestCode(session));
        markRecordingVideoUnavailable(session);
        clearReplayState(session);
        session.setCreatedAt(now());
        session.setUpdatedAt(session.getCreatedAt());
        sessions.put(session.getId(), session);
        persistSessions();
        return session;
    }

    public synchronized RecordingSession createAiRecordingSession(CreateAiRecordingRequest request, String aiTaskId) {
        validateAiCreate(request);

        RecordingSession session = new RecordingSession();
        session.setId("rec_" + sequence.incrementAndGet());
        session.setRecordingMode("ai");
        session.setAiTaskId(aiTaskId);
        session.setNaturalLanguageScript(defaultText(request.getNaturalLanguageScript(), request.getBusinessGoal()));
        session.setNaturalLanguageScriptYaml(defaultText(request.getNaturalLanguageScriptYaml(), ""));
        session.setExecutionMode(defaultText(request.getExecutionMode(), "ai"));
        session.setAiApiEndpoint(aiProviderConfigService.resolveApiEndpoint(request.getAiApiEndpoint()));
        session.setAiApiToken(aiProviderConfigService.resolveRawApiToken(request.getAiApiToken()));
        session.setRecordingName(buildAiRecordingName(request.getBusinessGoal()));
        session.setAppId(request.getAppId());
        session.setAppName(dataManagementService.applicationLabel(request.getAppId()));
        session.setEnvId(request.getEnvId());
        session.setEnvName(dataManagementService.environmentLabel(request.getEnvId()));
        session.setStartUrl(request.getStartUrl().trim());
        session.setBrowserType("chromium");
        bindAuthProfile(request.getAuthProfileId(), session);
        session.setCapturePolicy(CapturePolicy.fullVideoOnly());
        session.setStatus("draft");
        session.setStatusTone("gray");
        clearScriptConfirmation(session);
        markRecordingVideoPending(session);
        session.setStepCount(0);
        session.setTestPointCount(0);
        session.setCreatedAt(now());
        session.setUpdatedAt(session.getCreatedAt());
        sessions.put(session.getId(), session);
        persistSessions();
        return session;
    }

    public synchronized RecordingSession publishAiRecording(String recordingId, int testPointCount, String dslScriptId) {
        RecordingSession session = get(recordingId);
        if (!"ai".equals(session.getRecordingMode())) {
            throw new IllegalStateException("Recording " + session.getId() + " is not an AI recording");
        }

        List<RecordingStep> aiSteps = buildNaturalLanguageRecordingSteps(session);
        session.setSteps(aiSteps.isEmpty() ? mockSteps(session.getId(), session.getStartUrl()) : aiSteps);
        session.setStepCount(session.getSteps().size());
        session.setTestPointCount(testPointCount);
        String rawRecordingDraft = isBlank(session.getNaturalLanguageScriptYaml())
                ? buildRawRecordingDraft(session)
                : buildAiVisionRawRecordingDraft(session);
        session.setRawRecordingDraft(rawRecordingDraft);
        session.setPytestCode(isPythonPytestDraft(rawRecordingDraft) ? rawRecordingDraft : buildPytestCode(session));
        markRecordingVideoReady(session);
        session.setScriptConfirmed(true);
        session.setScriptConfirmedAt(now());
        session.setDslScriptId(defaultText(dslScriptId, "dsl_" + session.getId()));
        session.setDslDraft(buildDslDraft(session));
        session.setStatus("converted");
        session.setStatusTone("ok");
        clearReplayState(session);
        session.setUpdatedAt(session.getScriptConfirmedAt());
        persistSessions();
        return session;
    }

    public synchronized RecordingSession start(String id) {
        RecordingSession session = get(id);
        requireStatus(session, "draft", "failed");
        refreshAuthProfile(session);
        CodegenLaunch launch = codegenLauncher.launch(session);
        session.setSteps(new ArrayList<RecordingStep>());
        session.setStepCount(0);
        session.setTestPointCount(0);
        session.setDslScriptId(null);
        session.setDslDraft(null);
        session.setRawRecordingDraft(null);
        session.setPytestCode(null);
        markRecordingVideoRecording(session);
        clearScriptConfirmation(session);
        session.setFailureReason(null);
        session.setStatus("recording");
        session.setStatusTone("run");
        session.setBrowserLaunchUrl(launch.getLaunchUrl());
        session.setCodegenLaunchStatus(launch.getStatus());
        session.setCodegenLaunchCommand(launch.getCommand());
        session.setCodegenLaunchMessage(launch.getMessage());
        session.setCodegenOutputPath(launch.getOutputPath());
        clearAiExecutionState(session);
        clearReplayState(session);
        session.setUpdatedAt(now());
        persistSessions();
        return session;
    }

    public synchronized RecordingSession startAiAutomation(String id) {
        RecordingSession session = get(id);
        if (!"ai".equals(session.getRecordingMode())) {
            throw new IllegalStateException("Recording " + session.getId() + " is not an AI recording");
        }
        requireStatus(session, "recording");

        AiVisionLaunch launch = aiVisionRecordingLauncher.launch(session);
        session.setAiExecutionStatus(launch.getStatus());
        session.setAiExecutionCommand(launch.getCommand());
        session.setAiExecutionMessage(launch.getMessage());
        session.setAiExecutionScriptPath(launch.getScriptPath());
        session.setAiExecutionLogPath(launch.getLogPath());
        session.setUpdatedAt(now());
        persistSessions();
        return session;
    }

    public synchronized RecordingSession stop(String id) {
        RecordingSession session = get(id);
        requireStatus(session, "recording");
        session.setSteps(mockSteps(session.getId(), session.getStartUrl()));
        session.setStepCount(session.getSteps().size());
        String rawRecordingDraft = readCodegenOutputDraft(session);
        codegenLauncher.stop(session);
        if (isBlank(rawRecordingDraft)) {
            rawRecordingDraft = readCodegenOutputDraft(session);
        }
        if (isBlank(rawRecordingDraft)) {
            rawRecordingDraft = buildRawRecordingDraft(session);
        }
        session.setRawRecordingDraft(rawRecordingDraft);
        session.setPytestCode(isPythonPytestDraft(rawRecordingDraft) ? rawRecordingDraft : buildPytestCode(session));
        markRecordingVideoReady(session);
        clearScriptConfirmation(session);
        session.setStatus("script_review");
        session.setStatusTone("warn");
        session.setUpdatedAt(now());
        persistSessions();
        return session;
    }

    public synchronized RecordingSession confirmScript(String id) {
        RecordingSession session = get(id);
        requireStatus(session, "script_review");
        if (isBlank(session.getRawRecordingDraft())) {
            throw new IllegalStateException("Recording " + session.getId() + " must have rawRecordingDraft before script confirmation");
        }
        String confirmedAt = now();
        session.setScriptConfirmed(true);
        session.setScriptConfirmedAt(confirmedAt);
        session.setStatusTone("ok");
        session.setUpdatedAt(confirmedAt);
        persistSessions();
        return session;
    }

    public synchronized RecordingSession convertDsl(String id) {
        RecordingSession session = get(id);
        requireStatus(session, "script_review");
        if (!session.isScriptConfirmed()) {
            throw new IllegalStateException("Recording " + session.getId() + " must be confirmed before converting to DSL");
        }
        session.setDslScriptId("dsl_" + session.getId());
        session.setDslDraft(buildDslDraft(session));
        session.setStatus("converted");
        session.setStatusTone("ok");
        session.setUpdatedAt(now());
        persistSessions();
        return session;
    }

    public RecordingSession replay(String id) {
        return replay(id, Collections.<String, String>emptyMap(), true);
    }

    public synchronized RecordingSession replay(String id, Map<String, String> runtimeValues) {
        return replay(id, runtimeValues, true);
    }

    public synchronized RecordingSession replay(String id, Map<String, String> runtimeValues,
                                                boolean useAuthPrecondition) {
        return replay(id, runtimeValues, useAuthPrecondition, null);
    }

    public synchronized RecordingSession replay(String id, Map<String, String> runtimeValues,
                                                boolean useAuthPrecondition, String authProfileOverrideId) {
        return replayInternal(id, runtimeValues, useAuthPrecondition, authProfileOverrideId, null);
    }

    public synchronized RecordingSession replay(String id, Map<String, String> runtimeValues,
                                                AuthStateProfile authProfileOverride) {
        return replayInternal(id, runtimeValues, true, null, authProfileOverride);
    }

    private RecordingSession replayInternal(String id, Map<String, String> runtimeValues,
                                            boolean useAuthPrecondition, String authProfileOverrideId,
                                            AuthStateProfile authProfileOverride) {
        RecordingSession session = get(id);
        if (isBlank(session.getRawRecordingDraft())) {
            throw new IllegalStateException("Recording " + session.getId() + " must have rawRecordingDraft before replay");
        }

        RecordingSession replaySource = session;
        boolean shouldRefreshAuthProfile = useAuthPrecondition;
        if (authProfileOverride != null) {
            replaySource = replaySourceWithAuthOverride(session, authProfileOverride);
            shouldRefreshAuthProfile = false;
        } else if (!isBlank(authProfileOverrideId)) {
            replaySource = replaySourceWithAuthOverride(session, authProfileOverrideId.trim());
        }
        if (shouldRefreshAuthProfile) {
            refreshAuthProfile(replaySource);
        }
        Map<String, String> executionValues = runtimeValues == null
                ? Collections.<String, String>emptyMap() : runtimeValues;
        ScriptVariableService.ExecutionSnapshot executionSnapshot = scriptVariableService.resolveExecution(
                session.getId(), session.getEnvId(), session.getRawRecordingDraft(),
                executionValues);
        ReplayLaunch launch = replayLauncher.launch(replaySnapshot(
                replaySource, executionSnapshot.getResolvedScript(), useAuthPrecondition));
        String replayStartedAt = now();
        session.setReplayStatus(launch.getStatus());
        session.setReplayCommand(launch.getCommand());
        session.setReplayMessage(REPLAY_STARTED_MESSAGE);
        session.setReplayScriptPath(launch.getScriptPath());
        session.setReplayStartedAt(replayStartedAt);
        List<RecordingValidationResult> validationResults = buildValidationResults(session, launch);
        session.setValidationStatus(resolveValidationStatus(launch, validationResults));
        session.setValidationMessage(executionSnapshot.redact(
                resolveValidationMessage(launch, validationResults)));
        session.setValidationLog(executionSnapshot.redact(
                buildValidationLog(session, launch, validationResults)));
        session.setValidationExecutedAt(replayStartedAt);
        String validationVideoPath = defaultText(launch.getVideoPath(), "");
        session.setValidationVideoPath(validationVideoPath);
        session.setValidationVideoUrl(isBlank(validationVideoPath) ? "" : "/artifacts/" + validationVideoPath);
        session.setValidationResults(validationResults);
        session.setValidationFinalScreenshot(buildValidationFinalScreenshot(session, validationResults, launch, replayStartedAt));
        session.setUpdatedAt(replayStartedAt);
        persistSessions();
        return session;
    }

    private RecordingSession replaySourceWithAuthOverride(RecordingSession session, String authProfileId) {
        RecordingSession override = baseReplaySource(session);
        override.setAuthProfileId(authProfileId);
        return override;
    }

    private RecordingSession replaySourceWithAuthOverride(RecordingSession session, AuthStateProfile authProfile) {
        RecordingSession override = baseReplaySource(session);
        applyAuthProfile(authProfile, override);
        return override;
    }

    private RecordingSession baseReplaySource(RecordingSession session) {
        RecordingSession override = new RecordingSession();
        override.setId(session.getId());
        override.setRecordingName(session.getRecordingName());
        override.setSourceFileName(session.getSourceFileName());
        override.setAppId(session.getAppId());
        override.setEnvId(session.getEnvId());
        override.setStartUrl(session.getStartUrl());
        override.setBrowserType(session.getBrowserType());
        override.setRawRecordingDraft(session.getRawRecordingDraft());
        return override;
    }

    private RecordingSession replaySnapshot(RecordingSession source, String resolvedDraft,
                                            boolean useAuthPrecondition) {
        RecordingSession snapshot = new RecordingSession();
        snapshot.setId(source.getId());
        snapshot.setRecordingName(source.getRecordingName());
        snapshot.setSourceFileName(source.getSourceFileName());
        snapshot.setStartUrl(source.getStartUrl());
        snapshot.setBrowserType(source.getBrowserType());
        if (useAuthPrecondition) {
            snapshot.setAuthProfileId(source.getAuthProfileId());
            snapshot.setAuthProfileName(source.getAuthProfileName());
            snapshot.setAuthProfileVersion(source.getAuthProfileVersion());
            snapshot.setAuthStatePath(source.rawAuthStatePath());
            snapshot.setAuthSessionStatePath(source.rawAuthSessionStatePath());
        }
        snapshot.setRawRecordingDraft(resolvedDraft);
        return snapshot;
    }

    private String resolveValidationStatus(ReplayLaunch launch, List<RecordingValidationResult> validationResults) {
        if (hasBlockingFailedValidationStep(validationResults)
                || isFinalScreenshotMissing(launch)
                || "failed".equals(launch.getStatus())) {
            return "failed";
        }
        if ("passed".equals(launch.getStatus()) || !isBlank(launch.getFinalScreenshotDataUrl())) {
            return "passed";
        }
        return defaultText(launch.getStatus(), "started");
    }

    private String resolveValidationMessage(ReplayLaunch launch, List<RecordingValidationResult> validationResults) {
        if (isFinalScreenshotMissing(launch)) {
            return "Playwright headless validation finished but the final screenshot was not generated. Check AITESTPILOT_SCREENSHOT_FAILED in the replay log.";
        }
        if (hasBlockingFailedValidationStep(validationResults)) {
            return "Playwright headless validation stopped after a failed step; following steps were marked failed.";
        }
        if (hasFailedValidationStep(validationResults)) {
            return "Playwright headless validation completed; assertion failures were recorded and execution continued.";
        }
        if ("passed".equals(resolveValidationStatus(launch, validationResults))) {
            return "Playwright headless validation completed and captured the final browser screenshot.";
        }
        if (!isBlank(launch.getMessage())) {
            return launch.getMessage();
        }
        return REPLAY_STARTED_MESSAGE;
    }

    private String buildValidationLog(RecordingSession session, ReplayLaunch launch,
                                      List<RecordingValidationResult> validationResults) {
        StringBuilder builder = new StringBuilder();
        builder.append("[AITESTPILOT] headless chromium validation\n");
        builder.append("[AITESTPILOT] recording=").append(session.getId()).append("\n");
        builder.append("[AITESTPILOT] command=").append(defaultText(launch.getCommand(), "-")).append("\n");
        if (!isBlank(launch.getLogText())) {
            builder.append(launch.getLogText().trim()).append("\n");
        }
        if (isFinalScreenshotMissing(launch) && !defaultText(launch.getLogText(), "").contains("AITESTPILOT_SCREENSHOT_FAILED")) {
            builder.append("[AITESTPILOT_SCREENSHOT_FAILED] final screenshot data is empty\n");
        }
        for (RecordingValidationResult result : validationResults) {
            builder.append("[AITESTPILOT_STEP_")
                    .append("failed".equals(result.getStatus()) ? "FAIL" : "PASS")
                    .append("] ")
                    .append(result.getIndex())
                    .append("|")
                    .append(defaultText(result.getActionType(), "step"))
                    .append("|")
                    .append(defaultText(result.getTitle(), "step"))
                    .append("|")
                    .append(defaultText(result.getDuration(), "-"))
                    .append("\n");
        }
        RecordingValidationResult finalResult = validationResults.isEmpty()
                ? null
                : validationResults.get(validationResults.size() - 1);
        builder.append("[AITESTPILOT] finalScreenshot=")
                .append(defaultText(launch.getFinalScreenshotRef(),
                        finalResult == null ? "" : finalResult.getScreenshotRef()))
                .append("\n");
        return builder.toString().trim();
    }

    private boolean hasFailedValidationStep(List<RecordingValidationResult> validationResults) {
        if (validationResults == null) {
            return false;
        }
        for (RecordingValidationResult result : validationResults) {
            if (result != null && "failed".equals(result.getStatus())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBlockingFailedValidationStep(List<RecordingValidationResult> validationResults) {
        if (validationResults == null) {
            return false;
        }
        for (RecordingValidationResult result : validationResults) {
            if (result != null && "failed".equals(result.getStatus())
                    && !"assert".equals(defaultText(result.getActionType(), ""))) {
                return true;
            }
        }
        return false;
    }

    private List<RecordingValidationResult> buildValidationResults(RecordingSession session, ReplayLaunch launch) {
        List<RecordingValidationResult> results = new ArrayList<RecordingValidationResult>();
        List<RecordingStep> sourceSteps = validationSourceSteps(session);
        boolean replayFailed = "failed".equals(launch.getStatus()) || isFinalScreenshotMissing(launch);
        int firstFailedStep = firstFailedReplayStep(launch.getLogText());
        java.util.Set<Integer> softFailedSteps = softFailedReplaySteps(launch.getLogText());
        if (firstFailedStep <= 0 && "started".equals(launch.getStatus())) {
            firstFailedStep = lastUncompletedStartedReplayStep(launch.getLogText());
        }
        for (int i = 0; i < sourceSteps.size(); i++) {
            RecordingStep step = sourceSteps.get(i);
            int resultIndex = step.getStepIndex() == 0 ? i + 1 : step.getStepIndex();
            boolean failed = (firstFailedStep > 0 && resultIndex >= firstFailedStep)
                    || (firstFailedStep <= 0 && replayFailed && i == sourceSteps.size() - 1);
            failed = failed || softFailedSteps.contains(resultIndex);
            boolean softFailed = softFailedSteps.contains(resultIndex) && firstFailedStep != resultIndex;
            boolean warning = "warn".equals(step.getStatus());
            String status = failed || "bad".equals(step.getStatus()) ? "failed" : "passed";
            String statusText = failed || "bad".equals(step.getStatus())
                    ? "失败"
                    : warning ? "通过（需关注）" : "通过";
            if (softFailed) {
                statusText = "断言失败（不中断）";
            }
            String screenshotRef = step.getScreenshotRef();
            if (i == sourceSteps.size() - 1 && !isBlank(launch.getFinalScreenshotRef())) {
                screenshotRef = launch.getFinalScreenshotRef();
            }
            results.add(new RecordingValidationResult(
                    resultIndex,
                    defaultText(step.getActionType(), "step"),
                    defaultText(step.getTitle(), "录制步骤 " + (i + 1)),
                    defaultText(step.getTarget(), session.getStartUrl()),
                    defaultText(step.getValue(), ""),
                    status,
                    statusText,
                    defaultText(screenshotRef, "Playwright 回放截图"),
                    defaultText(screenshotRef, ""),
                    String.format(Locale.ENGLISH, "%.1fs", 0.4 + i * 0.2)
            ));
        }
        return results;
    }

    private int firstFailedReplayStep(String logText) {
        if (isBlank(logText)) {
            return -1;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?m)\\[AITESTPILOT_STEP_FAIL\\]\\s*(\\d+)(?:\\||\\s|$)")
                .matcher(logText);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    private java.util.Set<Integer> softFailedReplaySteps(String logText) {
        java.util.Set<Integer> steps = new java.util.HashSet<Integer>();
        if (isBlank(logText)) {
            return steps;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?m)\\[AITESTPILOT_STEP_SOFT_FAIL\\]\\s*(\\d+)(?:\\||\\s|$)")
                .matcher(logText);
        while (matcher.find()) {
            steps.add(Integer.parseInt(matcher.group(1)));
        }
        return steps;
    }

    private int lastUncompletedStartedReplayStep(String logText) {
        if (isBlank(logText)) {
            return -1;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?m)\\[AITESTPILOT_STEP_(START|PASS|FAIL)\\]\\s*(\\d+)(?:\\||\\s|$)")
                .matcher(logText);
        int lastStartedStep = -1;
        java.util.Set<Integer> completedSteps = new java.util.HashSet<Integer>();
        while (matcher.find()) {
            int stepIndex = Integer.parseInt(matcher.group(2));
            if ("START".equals(matcher.group(1))) {
                lastStartedStep = stepIndex;
            } else {
                completedSteps.add(stepIndex);
            }
        }
        return lastStartedStep > 0 && !completedSteps.contains(lastStartedStep) ? lastStartedStep : -1;
    }

    private List<RecordingStep> validationSourceSteps(RecordingSession session) {
        List<RecordingStep> draftSteps = parseRawDraftValidationSteps(session);
        if (!draftSteps.isEmpty()) {
            return draftSteps;
        }
        List<RecordingStep> sourceSteps = session.getSteps() == null ? Collections.<RecordingStep>emptyList() : session.getSteps();
        return sourceSteps.isEmpty() ? mockSteps(session.getId(), session.getStartUrl()) : sourceSteps;
    }

    private List<RecordingStep> parseRawDraftValidationSteps(RecordingSession session) {
        String rawDraft = defaultText(session.getRawRecordingDraft(), "");
        if (isBlank(rawDraft)) {
            return Collections.emptyList();
        }
        List<RecordingStep> steps = new ArrayList<RecordingStep>();
        int inputIndex = 0;
        for (String rawLine : rawDraft.split("\\r?\\n")) {
            String line = rawLine.trim();
            if (isBlank(line) || line.startsWith("#")) {
                continue;
            }
            int stepIndex = steps.size() + 1;
            if ("assert".equals(PlaywrightReplayDrafts.replayActionType(line))
                    && !isBlank(PlaywrightReplayDrafts.softAssertionLabel(line))) {
                String label = PlaywrightReplayDrafts.softAssertionLabel(line);
                steps.add(step(session.getId(), stepIndex, "assert", "断言元素可见：" + label,
                        label, "", "ok"));
                continue;
            }
            if (line.contains("page.goto(")) {
                steps.add(step(session.getId(), stepIndex, "navigate", "打开页面",
                        defaultText(extractFirstQuotedValue(line), session.getStartUrl()), "", "ok"));
            } else if (line.contains(".fill(")) {
                inputIndex++;
                steps.add(step(session.getId(), stepIndex, "input", inputStepTitle(line, inputIndex),
                        compactPlaywrightTarget(line), extractFillValue(line), "ok"));
            } else if (line.contains(".click(")) {
                steps.add(step(session.getId(), stepIndex, "click", clickStepTitle(line),
                        compactPlaywrightTarget(line), "", "ok"));
            } else if (line.startsWith("expect(") || line.contains("expect(")) {
                steps.add(step(session.getId(), stepIndex, "assert", "断言页面标题",
                        compactPlaywrightTarget(line), extractFirstQuotedValue(line), "ok"));
            }
        }
        return steps;
    }

    private String inputStepTitle(String line, int inputIndex) {
        String clue = (extractNameValue(line) + " " + compactPlaywrightTarget(line)).toLowerCase(Locale.ROOT);
        if (clue.contains("用户名") || clue.contains("username") || clue.contains("账号") || clue.contains("account")) {
            return "输入用户名";
        }
        if (clue.contains("密码") || clue.contains("password")) {
            return "输入密码";
        }
        if (inputIndex == 1) {
            return "输入用户名";
        }
        if (inputIndex == 2) {
            return "输入密码";
        }
        if (clue.contains("验证码") || clue.contains("captcha") || clue.contains("code") || inputIndex == 3) {
            return "输入验证码";
        }
        return "输入内容";
    }

    private String clickStepTitle(String line) {
        String name = extractNameValue(line);
        return isBlank(name) ? "点击按钮" : "点击" + name + "按钮";
    }

    private String compactPlaywrightTarget(String line) {
        String name = extractNameValue(line);
        if (!isBlank(name)) {
            return name;
        }
        String quoted = extractFirstQuotedValue(line);
        if (!isBlank(quoted)) {
            return quoted;
        }
        return line.length() > 80 ? line.substring(0, 80) : line;
    }

    private String extractFillValue(String line) {
        int index = line.indexOf(".fill(");
        if (index < 0) {
            return "";
        }
        return defaultText(extractFirstQuotedValue(line.substring(index)), "");
    }

    private String extractNameValue(String line) {
        Matcher matcher = Pattern.compile("name\\s*=\\s*[\"']([^\"']*)[\"']").matcher(line);
        return matcher.find() ? matcher.group(1) : "";
    }

    private String extractFirstQuotedValue(String line) {
        Matcher matcher = Pattern.compile("[\"']([^\"']*)[\"']").matcher(defaultText(line, ""));
        return matcher.find() ? matcher.group(1) : "";
    }

    private boolean isFinalScreenshotMissing(ReplayLaunch launch) {
        return !isBlank(launch.getFinalScreenshotRef()) && isBlank(launch.getFinalScreenshotDataUrl());
    }

    private RecordingValidationScreenshot buildValidationFinalScreenshot(RecordingSession session,
                                                                         List<RecordingValidationResult> results,
                                                                         ReplayLaunch launch,
                                                                         String capturedAt) {
        RecordingValidationResult finalResult = results.isEmpty() ? null : results.get(results.size() - 1);
        String ref = defaultText(launch.getFinalScreenshotRef(), finalResult == null ? "" : finalResult.getScreenshotRef());
        String target = finalResult == null ? session.getStartUrl() : defaultText(finalResult.getTarget(), session.getStartUrl());
        String status = finalResult == null ? resolveValidationStatus(launch, results) : finalResult.getStatus();
        return new RecordingValidationScreenshot(
                "原始回放最终截图",
                target,
                ref,
                status,
                capturedAt,
                launch.getFinalScreenshotDataUrl()
        );
    }

    private String buildValidationVideoPath(RecordingSession session) {
        return "videos/" + session.getId() + "/validation_" + session.getId() + "_video.webm";
    }

    public synchronized RecordingSession copy(String id) {
        RecordingSession source = get(id);
        RecordingSession copied = new RecordingSession();
        String copiedId = "rec_" + sequence.incrementAndGet();
        String copiedAt = now();

        copied.setId(copiedId);
        copied.setRecordingMode(source.getRecordingMode());
        copied.setRecordingName(source.getRecordingName() + " 副本");
        copied.setAppId(source.getAppId());
        copied.setAppName(source.getAppName());
        copied.setEnvId(source.getEnvId());
        copied.setEnvName(source.getEnvName());
        copied.setStartUrl(source.getStartUrl());
        copied.setBrowserType(source.getBrowserType());
        copied.setCapturePolicy(copyCapturePolicy(source.getCapturePolicy()));
        copied.setStatus(source.getStatus());
        copied.setStatusTone(source.getStatusTone());
        copied.setStepCount(source.getStepCount());
        copied.setTestPointCount(source.getTestPointCount());
        copied.setDslScriptId(source.getDslScriptId() == null ? null : "dsl_" + copiedId);
        copied.setSourceFileName(source.getSourceFileName());
        copied.setRawRecordingDraft(source.getRawRecordingDraft());
        copied.setPytestCode(source.getPytestCode());
        copied.setAiTaskId(source.getAiTaskId());
        copied.setNaturalLanguageScript(source.getNaturalLanguageScript());
        copied.setNaturalLanguageScriptYaml(source.getNaturalLanguageScriptYaml());
        copied.setExecutionMode(source.getExecutionMode());
        copied.setAiApiEndpoint(source.getAiApiEndpoint());
        copied.setAiApiToken(source.rawAiApiToken());
        copied.setAuthProfileId(source.getAuthProfileId());
        copied.setAuthProfileName(source.getAuthProfileName());
        copied.setAuthProfileVersion(source.getAuthProfileVersion());
        copied.setAuthStatePath(source.rawAuthStatePath());
        copied.setAuthSessionStatePath(source.rawAuthSessionStatePath());
        copied.setScriptConfirmed(source.isScriptConfirmed());
        copied.setScriptConfirmedAt(source.getScriptConfirmedAt());
        copied.setFailureReason(source.getFailureReason());
        copied.setBrowserLaunchUrl(null);
        copied.setCodegenLaunchStatus(null);
        copied.setCodegenLaunchCommand(null);
        copied.setCodegenLaunchMessage(null);
        copied.setCodegenOutputPath(null);
        copied.setRecordingVideoStatus(source.getRecordingVideoStatus());
        copied.setRecordingVideoPath(source.getRecordingVideoPath());
        clearAiExecutionState(copied);
        clearReplayState(copied);
        copied.setCreatedAt(copiedAt);
        copied.setUpdatedAt(copiedAt);
        copied.setSteps(copySteps(source.getSteps(), source.getId(), copiedId));
        copied.setDslDraft(source.getDslDraft() == null ? null : buildDslDraft(copied));

        sessions.put(copied.getId(), copied);
        persistSessions();
        return copied;
    }

    public synchronized RecordingCenterSummary delete(String id) {
        RecordingSession removed = sessions.remove(id);
        if (removed == null) {
            throw new IllegalArgumentException("Recording not found: " + id);
        }
        persistSessions();
        return getCenterSummary();
    }

    public synchronized RecordingSession updateRawRecordingDraft(String id, String rawRecordingDraft) {
        RecordingSession session = get(id);
        if (isBlank(rawRecordingDraft)) {
            throw new IllegalArgumentException("rawRecordingDraft is required");
        }
        session.setRawRecordingDraft(rawRecordingDraft);
        session.setPytestCode(rawRecordingDraft);
        session.setUpdatedAt(now());
        persistSessions();
        return session;
    }

    private void restorePersistedSessions() {
        List<RecordingSession> persisted = recordingSessionStore.load();
        if (persisted.isEmpty()) {
            return;
        }
        sessions.clear();
        int highestSequence = 1000;
        for (RecordingSession session : persisted) {
            if (session == null || isBlank(session.getId())) {
                continue;
            }
            normalizePersistedSession(session);
            sessions.put(session.getId(), session);
            highestSequence = Math.max(highestSequence, recordingSequence(session.getId()));
        }
        sequence.set(highestSequence);
    }

    private int recordingSequence(String recordingId) {
        Matcher matcher = Pattern.compile("^rec_(\\d+)$").matcher(defaultText(recordingId, ""));
        if (!matcher.matches()) {
            return 1000;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ignored) {
            return 1000;
        }
    }

    private void persistSessions() {
        recordingSessionStore.save(new ArrayList<RecordingSession>(sessions.values()));
    }

    private void normalizePersistedSession(RecordingSession session) {
        if (isBlank(session.getSourceFileName())
                && "manual".equals(session.getRecordingMode())
                && isBlank(session.getDslScriptId())
                && defaultText(session.getRecordingName(), "").contains("导入登录录制")) {
            session.setSourceFileName("login.py");
        }
    }

    private void seed() {
        if (!sessions.isEmpty()) {
            return;
        }

        RecordingSession login = seedSession("rec_901", "登录流程录制", "app_001", "env_test", "converted", "ok", 5);
        login.setDslScriptId("dsl_rec_901");
        login.setDslDraft(buildDslDraft(login));
        login.setValidationStatus("passed");
        login.setValidationMessage("最近一次执行验证通过");
        login.setValidationExecutedAt("2026-06-18 10:30");
        sessions.put(login.getId(), login);

        RecordingSession search = seedSession("rec_902", "搜索商品录制", "app_001", "env_test", "failed", "bad", 3);
        search.setFailureReason("元素定位失败：#searchInput 不稳定");
        sessions.put(search.getId(), search);
    }

    private RecordingSession seedSession(String id, String name, String appId, String envId, String status,
                                         String statusTone, int stepCount) {
        RecordingSession session = new RecordingSession();
        session.setId(id);
        session.setDemoData(true);
        session.setRecordingMode("manual");
        session.setRecordingName(name);
        session.setAppId(appId);
        session.setAppName(dataManagementService.applicationLabel(appId));
        session.setEnvId(envId);
        session.setEnvName(dataManagementService.environmentLabel(envId));
        session.setStartUrl("https://test.shop.com/login");
        session.setBrowserType("chromium");
        session.setCapturePolicy(CapturePolicy.fullVideoOnly());
        session.setStatus(status);
        session.setStatusTone(statusTone);
        session.setCreatedAt("2026-06-18 10:30");
        session.setUpdatedAt(session.getCreatedAt());
        session.setScriptConfirmed("converted".equals(status));
        session.setScriptConfirmedAt("converted".equals(status) ? session.getUpdatedAt() : null);
        session.setSteps(mockSteps(id, session.getStartUrl()).subList(0, stepCount));
        session.setStepCount(session.getSteps().size());
        session.setRawRecordingDraft(buildRawRecordingDraft(session));
        session.setPytestCode(buildPytestCode(session));
        markRecordingVideoReady(session);
        return session;
    }

    private List<RecordingSession> listNewestFirst() {
        List<RecordingSession> recordings = new ArrayList<RecordingSession>(sessions.values());
        Collections.reverse(recordings);
        return recordings;
    }

    private void clearReplayState(RecordingSession session) {
        session.setReplayStatus(null);
        session.setReplayCommand(null);
        session.setReplayMessage(null);
        session.setReplayScriptPath(null);
        session.setReplayStartedAt(null);
        session.setValidationStatus(null);
        session.setValidationMessage(null);
        session.setValidationLog(null);
        session.setValidationExecutedAt(null);
        session.setValidationVideoPath(null);
        session.setValidationVideoUrl(null);
        session.setValidationFinalScreenshot(null);
        session.setValidationResults(new ArrayList<RecordingValidationResult>());
    }

    private void markRecordingVideoPending(RecordingSession session) {
        session.setRecordingVideoStatus("pending");
        session.setRecordingVideoPath(null);
    }

    private void markRecordingVideoRecording(RecordingSession session) {
        session.setRecordingVideoStatus("recording");
        session.setRecordingVideoPath(null);
    }

    private void markRecordingVideoReady(RecordingSession session) {
        if (session.getCapturePolicy() != null && session.getCapturePolicy().isFullVideo()) {
            session.setRecordingVideoStatus("ready");
            session.setRecordingVideoPath("videos/" + session.getId() + "/full-video.webm");
        } else {
            markRecordingVideoUnavailable(session);
        }
    }

    private void markRecordingVideoUnavailable(RecordingSession session) {
        session.setRecordingVideoStatus("unavailable");
        session.setRecordingVideoPath(null);
    }

    private void clearAiExecutionState(RecordingSession session) {
        session.setAiExecutionStatus(null);
        session.setAiExecutionCommand(null);
        session.setAiExecutionMessage(null);
        session.setAiExecutionScriptPath(null);
        session.setAiExecutionLogPath(null);
    }

    private void clearScriptConfirmation(RecordingSession session) {
        session.setScriptConfirmed(false);
        session.setScriptConfirmedAt(null);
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

    private CapturePolicy copyCapturePolicy(CapturePolicy source) {
        if (source == null) {
            return null;
        }
        return new CapturePolicy(source.getScreenshots(), source.getDomSnapshots(), source.isFullVideo());
    }

    private List<RecordingStep> copySteps(List<RecordingStep> sourceSteps, String sourceId, String copiedId) {
        List<RecordingStep> copiedSteps = new ArrayList<RecordingStep>();
        if (sourceSteps == null) {
            return copiedSteps;
        }
        for (RecordingStep sourceStep : sourceSteps) {
            copiedSteps.add(new RecordingStep(
                    sourceStep.getStepIndex(),
                    sourceStep.getActionType(),
                    sourceStep.getTitle(),
                    sourceStep.getTarget(),
                    sourceStep.getValue(),
                    sourceStep.getStatus(),
                    replaceRecordingId(sourceStep.getScreenshotRef(), sourceId, copiedId),
                    replaceRecordingId(sourceStep.getDomSnapshotRef(), sourceId, copiedId)
            ));
        }
        return copiedSteps;
    }

    private String replaceRecordingId(String value, String sourceId, String copiedId) {
        if (value == null) {
            return null;
        }
        return value.replace(sourceId, copiedId);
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
        builder.append("# 原始录制稿：Playwright codegen Python/Pytest captured before cleanup\n");
        builder.append("from playwright.sync_api import Page, expect\n\n\n");
        builder.append("def test_example(page: Page) -> None:\n");
        if (session.getSteps() == null || session.getSteps().isEmpty()) {
            builder.append("    page.goto(\"").append(pyString(session.getStartUrl())).append("\")\n");
        } else {
            for (RecordingStep step : session.getSteps()) {
                appendRawRecordingStep(builder, step);
            }
        }
        return builder.toString();
    }

    private String buildAiVisionRawRecordingDraft(RecordingSession session) {
        StringBuilder builder = new StringBuilder();
        builder.append("# AI vision generated from natural language YAML\n");
        if (!isBlank(session.getNaturalLanguageScript())) {
            builder.append("# Business goal: ").append(session.getNaturalLanguageScript()).append("\n");
        }
        if (!isBlank(session.getAiApiEndpoint())) {
            builder.append("# AI API: ").append(session.getAiApiEndpoint()).append("\n");
        }
        builder.append("# Natural language YAML:\n");
        String yaml = defaultText(session.getNaturalLanguageScriptYaml(), "");
        if (isBlank(yaml)) {
            builder.append("#   <empty>\n");
        } else {
            for (String line : yaml.split("\\r?\\n")) {
                builder.append("#   ").append(line).append("\n");
            }
        }
        builder.append("from playwright.sync_api import Page, expect\n\n\n");
        builder.append("def test_ai_vision_recording(page: Page) -> None:\n");
        List<NaturalLanguageAction> actions = naturalLanguageActions(session);
        if (!actions.isEmpty()) {
            if (!hasNavigateAction(actions)) {
                builder.append("    page.goto(\"").append(pyString(session.getStartUrl())).append("\")\n");
            }
            for (NaturalLanguageAction action : actions) {
                appendNaturalLanguageRawAction(builder, action);
            }
        } else if (session.getSteps() == null || session.getSteps().isEmpty()) {
            builder.append("    page.goto(\"").append(pyString(session.getStartUrl())).append("\")\n");
        } else {
            for (RecordingStep step : session.getSteps()) {
                appendRawRecordingStep(builder, step);
            }
        }
        return builder.toString();
    }

    private List<RecordingStep> buildNaturalLanguageRecordingSteps(RecordingSession session) {
        List<NaturalLanguageAction> actions = naturalLanguageActions(session);
        if (actions.isEmpty()) {
            return Collections.emptyList();
        }

        List<RecordingStep> steps = new ArrayList<RecordingStep>();
        int stepIndex = 1;
        if (!hasNavigateAction(actions)) {
            steps.add(step(session.getId(), stepIndex++, "navigate", "AI open start URL", session.getStartUrl(), "", "ok"));
        }
        for (NaturalLanguageAction action : actions) {
            if ("navigate".equals(action.getActionType())) {
                steps.add(step(session.getId(), stepIndex++, "navigate", action.getSourceText(), action.getTarget(), "", "ok"));
            } else if ("input".equals(action.getActionType())) {
                steps.add(step(session.getId(), stepIndex++, "input", action.getSourceText(),
                        "label=" + action.getTarget(), action.getValue(), "ok"));
            } else if ("click".equals(action.getActionType())) {
                steps.add(step(session.getId(), stepIndex++, "click", action.getSourceText(),
                        "role=button[name=\"" + action.getTarget() + "\"]", "", "ok"));
            } else if ("assert".equals(action.getActionType())) {
                steps.add(step(session.getId(), stepIndex++, "assert", action.getSourceText(),
                        "text=" + action.getTarget(), action.getValue(), "ok"));
            }
        }
        return steps;
    }

    private List<NaturalLanguageAction> naturalLanguageActions(RecordingSession session) {
        String yaml = defaultText(session.getNaturalLanguageScriptYaml(), "");
        if (isBlank(yaml)) {
            return Collections.emptyList();
        }

        List<NaturalLanguageAction> actions = new ArrayList<NaturalLanguageAction>();
        for (String line : yaml.split("\\r?\\n")) {
            String item = stripYamlListMarker(line.trim());
            if (item.startsWith("ai:")) {
                NaturalLanguageAction action = parseNaturalLanguageAction(item.substring("ai:".length()));
                if (action != null) {
                    actions.add(action);
                }
            }
        }
        return actions;
    }

    private NaturalLanguageAction parseNaturalLanguageAction(String rawText) {
        String text = unquote(defaultText(rawText, ""));
        if (isBlank(text)) {
            return null;
        }

        if (startsWithAny(text, "goto ", "go to ", "open ", "navigate to ", "\u6253\u5f00", "\u8bbf\u95ee")) {
            String target = removeLeadingSeparators(removePrefix(text,
                    "goto ", "go to ", "open ", "navigate to ", "\u6253\u5f00", "\u8bbf\u95ee"));
            return new NaturalLanguageAction("navigate", extractHttpUrl(target), "", text);
        }
        if (startsWithAny(text, "fill ", "input ", "enter ", "type ", "\u8f93\u5165", "\u586b\u5199", "\u5f55\u5165")) {
            String content = removeLeadingSeparators(removePrefix(text,
                    "fill ", "input ", "enter ", "type ", "\u8f93\u5165", "\u586b\u5199", "\u5f55\u5165"));
            int separator = firstValueSeparator(content);
            String target = separator >= 0 ? content.substring(0, separator) : content;
            String value = separator >= 0 ? content.substring(separator + 1) : "";
            return new NaturalLanguageAction("input", cleanInputTarget(target), unquote(value.trim()), text);
        }
        if (startsWithAny(text, "click ", "press ", "tap ", "\u70b9\u51fb", "\u5355\u51fb")) {
            String target = removeLeadingSeparators(removePrefix(text,
                    "click ", "press ", "tap ", "\u70b9\u51fb", "\u5355\u51fb"));
            return new NaturalLanguageAction("click", cleanClickTarget(target), "", text);
        }
        if (startsWithAny(text, "assert ", "expect ", "verify ", "\u65ad\u8a00", "\u6821\u9a8c", "\u9a8c\u8bc1")) {
            String content = removeLeadingSeparators(removePrefix(text,
                    "assert ", "expect ", "verify ", "\u65ad\u8a00", "\u6821\u9a8c", "\u9a8c\u8bc1"));
            int separator = firstValueSeparator(content);
            String target = separator >= 0 ? content.substring(0, separator) : content;
            String value = separator >= 0 ? content.substring(separator + 1) : "";
            return new NaturalLanguageAction("assert", cleanInputTarget(target), unquote(value.trim()), text);
        }
        return new NaturalLanguageAction("comment", text, "", text);
    }

    private void appendNaturalLanguageRawAction(StringBuilder builder, NaturalLanguageAction action) {
        if (isBlank(action.getActionType())) {
            return;
        }
        builder.append("    # AI step: ").append(action.getSourceText()).append("\n");
        if ("navigate".equals(action.getActionType())) {
            builder.append("    page.goto(\"").append(pyString(action.getTarget())).append("\")\n");
            return;
        }
        if ("input".equals(action.getActionType())) {
            builder.append("    page.get_by_label(\"").append(pyString(action.getTarget())).append("\").fill(\"")
                    .append(pyString(action.getValue())).append("\")\n");
            return;
        }
        if ("click".equals(action.getActionType())) {
            builder.append("    page.get_by_role(\"button\", name=\"").append(pyString(action.getTarget()))
                    .append("\").click()\n");
            return;
        }
        if ("assert".equals(action.getActionType())) {
            builder.append("    expect(page.get_by_text(\"").append(pyString(action.getTarget()))
                    .append("\")).to_be_visible()\n");
            return;
        }
        builder.append("    # Unsupported AI natural language step\n");
    }

    private boolean hasNavigateAction(List<NaturalLanguageAction> actions) {
        for (NaturalLanguageAction action : actions) {
            if ("navigate".equals(action.getActionType())) {
                return true;
            }
        }
        return false;
    }

    private String stripYamlListMarker(String value) {
        String result = defaultText(value, "");
        while (result.startsWith("-")) {
            result = result.substring(1).trim();
        }
        return result;
    }

    private boolean startsWithAny(String value, String... prefixes) {
        for (String prefix : prefixes) {
            if (startsWithIgnoreCase(value, prefix)) {
                return true;
            }
        }
        return false;
    }

    private boolean startsWithIgnoreCase(String value, String prefix) {
        return value != null
                && prefix != null
                && value.length() >= prefix.length()
                && value.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private String removePrefix(String value, String... prefixes) {
        for (String prefix : prefixes) {
            if (startsWithIgnoreCase(value, prefix)) {
                return value.substring(prefix.length()).trim();
            }
        }
        return value;
    }

    private int firstValueSeparator(String value) {
        int colon = value.indexOf(':');
        int fullWidthColon = value.indexOf('\uff1a');
        if (colon < 0) {
            return fullWidthColon;
        }
        if (fullWidthColon < 0) {
            return colon;
        }
        return Math.min(colon, fullWidthColon);
    }

    private String removeLeadingSeparators(String value) {
        String result = defaultText(value, "");
        while (result.startsWith(":") || result.startsWith("\uff1a")) {
            result = result.substring(1).trim();
        }
        return result;
    }

    private String cleanInputTarget(String value) {
        String result = unquote(defaultText(value, ""));
        result = removeLeadingArticle(result);
        result = removeSuffixIgnoreCase(result, " field");
        result = removeSuffixIgnoreCase(result, " input");
        result = removeSuffix(result, "\u8f93\u5165\u6846");
        result = removeSuffix(result, "\u5b57\u6bb5");
        return result.trim();
    }

    private String cleanClickTarget(String value) {
        String result = unquote(defaultText(value, ""));
        result = removeLeadingArticle(result);
        result = removeSuffixIgnoreCase(result, " button");
        result = removeSuffixIgnoreCase(result, " link");
        result = removeSuffix(result, "\u6309\u94ae");
        result = removeSuffix(result, "\u94fe\u63a5");
        return result.trim();
    }

    private String removeLeadingArticle(String value) {
        String result = defaultText(value, "");
        if (result.toLowerCase(Locale.ROOT).startsWith("the ")) {
            return result.substring(4).trim();
        }
        return result;
    }

    private String removeSuffixIgnoreCase(String value, String suffix) {
        String result = defaultText(value, "");
        if (result.toLowerCase(Locale.ROOT).endsWith(suffix)) {
            return result.substring(0, result.length() - suffix.length()).trim();
        }
        return result;
    }

    private String removeSuffix(String value, String suffix) {
        String result = defaultText(value, "");
        if (result.endsWith(suffix)) {
            return result.substring(0, result.length() - suffix.length()).trim();
        }
        return result;
    }

    private String extractHttpUrl(String value) {
        String result = defaultText(value, "");
        int httpIndex = result.indexOf("http://");
        int httpsIndex = result.indexOf("https://");
        int startIndex;
        if (httpIndex < 0) {
            startIndex = httpsIndex;
        } else if (httpsIndex < 0) {
            startIndex = httpIndex;
        } else {
            startIndex = Math.min(httpIndex, httpsIndex);
        }
        if (startIndex < 0) {
            return result;
        }
        int endIndex = result.length();
        for (int i = startIndex; i < result.length(); i++) {
            if (Character.isWhitespace(result.charAt(i))) {
                endIndex = i;
                break;
            }
        }
        return result.substring(startIndex, endIndex);
    }

    private String unquote(String value) {
        String result = defaultText(value, "");
        if (result.length() >= 2
                && ((result.startsWith("\"") && result.endsWith("\""))
                || (result.startsWith("'") && result.endsWith("'")))) {
            return result.substring(1, result.length() - 1).trim();
        }
        return result;
    }

    private static class NaturalLanguageAction {
        private final String actionType;
        private final String target;
        private final String value;
        private final String sourceText;

        private NaturalLanguageAction(String actionType, String target, String value, String sourceText) {
            this.actionType = actionType;
            this.target = target;
            this.value = value;
            this.sourceText = sourceText;
        }

        private String getActionType() {
            return actionType;
        }

        private String getTarget() {
            return target;
        }

        private String getValue() {
            return value;
        }

        private String getSourceText() {
            return sourceText;
        }
    }

    private String readCodegenOutputDraft(RecordingSession session) {
        if (isBlank(session.getCodegenOutputPath())) {
            return null;
        }
        for (int attempt = 0; attempt < 15; attempt++) {
            try {
                byte[] bytes = Files.readAllBytes(Paths.get(session.getCodegenOutputPath()));
                String draft = new String(bytes, StandardCharsets.UTF_8);
                if (!isBlank(draft)) {
                    return draft;
                }
            } catch (IOException error) {
                // Playwright writes the output file asynchronously; retry briefly before using fallback.
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    private boolean isPythonPytestDraft(String value) {
        return value != null
                && value.contains("from playwright.sync_api import Page")
                && value.contains("def test_");
    }

    private void appendRawRecordingStep(StringBuilder builder, RecordingStep step) {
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
        builder.append("    # Unsupported raw action: ").append(defaultText(actionType, "unknown")).append("\n");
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

    private void bindAuthProfile(String authProfileId, RecordingSession session) {
        if (isBlank(authProfileId)) {
            session.setAuthProfileId(null);
            session.setAuthProfileName(null);
            session.setAuthProfileVersion(0);
            session.setAuthStatePath(null);
            session.setAuthSessionStatePath(null);
            return;
        }
        if (authStateService == null) {
            throw new IllegalStateException("登录态服务不可用");
        }
        AuthStateProfile profile = authStateService.requireAvailableArtifact(
                authProfileId.trim(), session.getAppId(), session.getEnvId());
        applyAuthProfile(profile, session);
    }

    private void refreshAuthProfile(RecordingSession session) {
        if (isBlank(session.getAuthProfileId())) {
            return;
        }
        if (authStateService == null) {
            if (isBlank(session.rawAuthStatePath())) {
                throw new IllegalStateException("登录态服务不可用");
            }
            return;
        }
        AuthStateProfile profile = authStateService.requireUsableForTarget(
                session.getAuthProfileId(), session.getAppId(), session.getEnvId(), session.getStartUrl());
        applyAuthProfile(profile, session);
    }

    private void applyAuthProfile(AuthStateProfile profile, RecordingSession session) {
        session.setAuthProfileId(profile.getId());
        session.setAuthProfileName(profile.getName());
        session.setAuthProfileVersion(profile.getVersion());
        session.setAuthStatePath(profile.getStatePath());
        session.setAuthSessionStatePath(profile.getSessionStatePath());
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

    private void validateImport(ImportRecordingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Import recording request is required");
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
        if (isBlank(request.getRawRecordingDraft())) {
            throw new IllegalArgumentException("rawRecordingDraft is required");
        }
    }

    private void validateAiCreate(CreateAiRecordingRequest request) {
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

    private String buildAiRecordingName(String businessGoal) {
        String normalizedGoal = defaultText(businessGoal, "AI 录制任务");
        String shortGoal = normalizedGoal.length() > 24 ? normalizedGoal.substring(0, 24) : normalizedGoal;
        return "AI 录制-" + shortGoal;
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

    private String sanitizeSourceFileName(String value) {
        String normalized = defaultText(value, "");
        if (normalized.isEmpty()) {
            return "";
        }
        normalized = normalized.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        if (lastSlash >= 0) {
            normalized = normalized.substring(lastSlash + 1);
        }
        return normalized.replaceAll("[\\r\\n\\t]", "").trim();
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
