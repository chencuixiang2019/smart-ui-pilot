package com.aitestpilot.workbench.scriptvariable;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class ScriptVariableController {

    private final ScriptVariableService service;

    public ScriptVariableController(ScriptVariableService service) {
        this.service = service;
    }

    @GetMapping(value = "/api/script-variables", produces = "application/json;charset=UTF-8")
    public ApiResponse<List<ScriptVariable>> list(
            @RequestParam(value = "scriptId", required = false) String scriptId,
            @RequestParam(value = "environmentId", required = false) String environmentId) {
        return ApiResponse.ok(service.list(scriptId, environmentId));
    }

    @PostMapping(value = "/api/script-variables", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScriptVariable> create(@RequestBody ScriptVariableRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping(value = "/api/script-variables/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScriptVariable> update(@PathVariable String id,
                                              @RequestBody ScriptVariableRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping(value = "/api/script-variables/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<Boolean> delete(@PathVariable String id) {
        return ApiResponse.ok(service.delete(id));
    }

    @PostMapping(value = "/api/script-variables/preflight", produces = "application/json;charset=UTF-8")
    public ApiResponse<ScriptVariablePreflightResult> preflight(@RequestBody ScriptVariablePreflightRequest request) {
        return ApiResponse.ok(service.preflight(request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> invalidRequest(IllegalArgumentException error) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }
}
