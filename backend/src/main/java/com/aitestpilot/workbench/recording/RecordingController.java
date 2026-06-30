package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recordings")
@CrossOrigin(origins = {"http://127.0.0.1:5173", "http://localhost:5173"})
public class RecordingController {

    private final RecordingService recordingService;

    public RecordingController(RecordingService recordingService) {
        this.recordingService = recordingService;
    }

    @GetMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingCenterSummary> list() {
        return ApiResponse.ok(recordingService.getCenterSummary());
    }

    @GetMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> detail(@PathVariable String id) {
        return ApiResponse.ok(recordingService.get(id));
    }

    @PostMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> create(@RequestBody CreateRecordingRequest request) {
        return ApiResponse.ok(recordingService.createManual(request));
    }

    @PostMapping(value = "/{id}/start", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> start(@PathVariable String id) {
        return ApiResponse.ok(recordingService.start(id));
    }

    @PostMapping(value = "/{id}/stop", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> stop(@PathVariable String id) {
        return ApiResponse.ok(recordingService.stop(id));
    }

    @PostMapping(value = "/{id}/convert-dsl", produces = "application/json;charset=UTF-8")
    public ApiResponse<RecordingSession> convertDsl(@PathVariable String id) {
        return ApiResponse.ok(recordingService.convertDsl(id));
    }
}
