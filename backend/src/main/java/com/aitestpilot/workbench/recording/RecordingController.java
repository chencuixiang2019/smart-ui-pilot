package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

@RestController
@RequestMapping("/api/recordings")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class RecordingController {

    private final RecordingService recordingService;
    private final ScriptAssistantService scriptAssistantService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public RecordingController(RecordingService recordingService, ScriptAssistantService scriptAssistantService,
                               ApplicationScopeGuard applicationScopeGuard) {
        this.recordingService = recordingService;
        this.scriptAssistantService = scriptAssistantService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @GetMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingCenterSummary> list() {
        return ApiResponse.ok(scopedSummary(recordingService.getCenterSummary()));
    }

    @GetMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> detail(@PathVariable String id) {
        requireRecording(id);
        return ApiResponse.ok(recordingService.get(id));
    }

    @PostMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> create(@RequestBody CreateRecordingRequest request) {
        applicationScopeGuard.requireAccess(request == null ? null : request.getAppId());
        return ApiResponse.ok(recordingService.createManual(request));
    }

    @PostMapping(value = "/import", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> importRecording(@RequestBody ImportRecordingRequest request) {
        applicationScopeGuard.requireAccess(request == null ? null : request.getAppId());
        return ApiResponse.ok(recordingService.importDraft(request));
    }

    @PostMapping(value = "/{id}/start", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> start(@PathVariable String id) {
        requireRecording(id);
        return ApiResponse.ok(recordingService.start(id));
    }

    @PostMapping(value = "/{id}/stop", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> stop(@PathVariable String id) {
        requireRecording(id);
        return ApiResponse.ok(recordingService.stop(id));
    }

    @PostMapping(value = "/{id}/convert-dsl", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> convertDsl(@PathVariable String id) {
        requireRecording(id);
        return ApiResponse.ok(recordingService.convertDsl(id));
    }

    @PostMapping(value = "/{id}/confirm-script", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> confirmScript(@PathVariable String id) {
        requireRecording(id);
        return ApiResponse.ok(recordingService.confirmScript(id));
    }

    @PostMapping(value = "/{id}/replay", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> replay(
            @PathVariable String id,
            @RequestBody(required = false) ReplayRecordingRequest request) {
        requireRecording(id);
        return ApiResponse.ok(recordingService.replay(
                id,
                request == null ? null : request.getRuntimeValues(),
                request == null || request.isUseAuthPrecondition()
        ));
    }

    @PostMapping(value = "/{id}/copy", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> copy(@PathVariable String id) {
        requireRecording(id);
        return ApiResponse.ok(recordingService.copy(id));
    }

    @DeleteMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingCenterSummary> delete(@PathVariable String id) {
        requireRecording(id);
        return ApiResponse.ok(scopedSummary(recordingService.delete(id)));
    }

    @PostMapping(value = "/{id}/script-assistant/suggest", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScriptAssistantResponse> suggestScriptPatch(@PathVariable String id,
                                                                   @RequestBody ScriptAssistantRequest request) {
        requireRecording(id);
        return ApiResponse.ok(scriptAssistantService.suggest(id, request));
    }

    @PostMapping(value = "/{id}/script-assistant/apply", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> applyScriptPatch(@PathVariable String id,
                                                          @RequestBody ScriptAssistantRequest request) {
        requireRecording(id);
        return ApiResponse.ok(scriptAssistantService.apply(id, request));
    }

    private RecordingSession requireRecording(String id) {
        RecordingSession recording = recordingService.get(id);
        applicationScopeGuard.requireAccess(recording.getAppId());
        return recording;
    }

    private RecordingCenterSummary scopedSummary(RecordingCenterSummary summary) {
        List<RecordingSession> recordings = applicationScopeGuard.filter(
                summary.getRecordings(), RecordingSession::getAppId);
        summary.setRecordings(recordings);
        summary.setSelectedRecording(recordings.isEmpty() ? null : recordings.get(0));
        int manual = 0;
        int ai = 0;
        int converted = 0;
        int failed = 0;
        for (RecordingSession recording : recordings) {
            if ("manual".equals(recording.getRecordingMode())) manual++;
            if ("ai".equals(recording.getRecordingMode())) ai++;
            if ("converted".equals(recording.getStatus())) converted++;
            if ("failed".equals(recording.getStatus())) failed++;
        }
        int[] values = {recordings.size(), manual, ai, converted, failed};
        if (summary.getMetrics() != null) {
            for (int index = 0; index < summary.getMetrics().size() && index < values.length; index++) {
                summary.getMetrics().get(index).setValue(String.valueOf(values[index]));
            }
        }
        return summary;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> conflict(IllegalStateException error) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> invalidRequest(IllegalArgumentException error) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }
}
