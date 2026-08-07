package com.aitestpilot.workbench.dsl;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dsl-scripts")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class DslScriptController {

    private final DslScriptService dslScriptService;

    public DslScriptController(DslScriptService dslScriptService) {
        this.dslScriptService = dslScriptService;
    }

    @GetMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<DslDesignerSummary> list() {
        return ApiResponse.ok(dslScriptService.summary());
    }

    @GetMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<DslScript> detail(@PathVariable String id) {
        return ApiResponse.ok(dslScriptService.get(id));
    }

    @PostMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<DslScript> create(@RequestBody DslScriptRequest request) {
        return ApiResponse.ok(dslScriptService.create(request));
    }

    @PutMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<DslScript> update(@PathVariable String id, @RequestBody DslScriptRequest request) {
        return ApiResponse.ok(dslScriptService.update(id, request));
    }

    @PostMapping(value = "/{id}/format", produces = "application/json;charset=UTF-8")
    public ApiResponse<DslScript> format(@PathVariable String id, @RequestBody DslScriptRequest request) {
        return ApiResponse.ok(dslScriptService.format(id, request));
    }

    @PostMapping(value = "/{id}/validate", produces = "application/json;charset=UTF-8")
    public ApiResponse<DslScript> validate(@PathVariable String id, @RequestBody DslScriptRequest request) {
        return ApiResponse.ok(dslScriptService.validate(id, request));
    }

    @PostMapping(value = "/{id}/debug", produces = "application/json;charset=UTF-8")
    public ApiResponse<DslScript> debug(@PathVariable String id, @RequestBody DslDebugRequest request) {
        return ApiResponse.ok(dslScriptService.debug(id, request));
    }

    @PostMapping(value = "/{id}/publish", produces = "application/json;charset=UTF-8")
    public ApiResponse<DslScript> publish(@PathVariable String id, @RequestBody DslPublishRequest request) {
        return ApiResponse.ok(dslScriptService.publish(id, request));
    }

    @GetMapping(value = "/{id}/versions", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<DslScriptVersion>> versions(@PathVariable String id) {
        return ApiResponse.ok(dslScriptService.versions(id));
    }
}
