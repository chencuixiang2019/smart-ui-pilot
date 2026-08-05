package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai-recordings")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class AiRecordingController {

    private final AiRecordingService aiRecordingService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public AiRecordingController(AiRecordingService aiRecordingService,
                                 ApplicationScopeGuard applicationScopeGuard) {
        this.aiRecordingService = aiRecordingService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @PostMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> create(@RequestBody CreateAiRecordingRequest request) {
        applicationScopeGuard.requireAccess(request == null ? null : request.getAppId());
        return ApiResponse.ok(aiRecordingService.create(request));
    }

    @GetMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> detail(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.get(id));
    }

    @PostMapping(value = "/{id}/scan-elements", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> scanElements(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.scanElements(id));
    }

    @GetMapping(value = "/{id}/elements", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<AiRecordingElement>> elements(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.elements(id));
    }

    @PostMapping(value = "/{id}/generate-test-points", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> generateTestPoints(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.generateTestPoints(id));
    }

    @PostMapping(value = "/{id}/test-points/review", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> reviewTestPoints(@PathVariable String id,
                                                         @RequestBody AiRecordingReviewRequest request) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.reviewTestPoints(id, request));
    }

    @PostMapping(value = "/{id}/generate-dsl", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> generateDsl(@PathVariable String id,
                                                    @RequestBody AiRecordingDslRequest request) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.generateDsl(id, request));
    }

    @PostMapping(value = "/{id}/dry-run", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> dryRun(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.dryRun(id));
    }

    @PostMapping(value = "/{id}/script-review", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> reviewScript(@PathVariable String id,
                                                     @RequestBody AiRecordingReviewRequest request) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.reviewScript(id, request));
    }

    @PostMapping(value = "/{id}/publish", produces = "application/json;charset=UTF-8")
    public ApiResponse<AiRecordingTask> publish(@PathVariable String id) {
        requireTask(id);
        return ApiResponse.ok(aiRecordingService.publish(id));
    }

    private AiRecordingTask requireTask(String id) {
        AiRecordingTask task = aiRecordingService.get(id);
        applicationScopeGuard.requireAccess(task.getAppId());
        return task;
    }
}
