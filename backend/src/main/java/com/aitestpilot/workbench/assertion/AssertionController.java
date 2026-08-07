package com.aitestpilot.workbench.assertion;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assertions")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class AssertionController {

    private final AssertionService assertionService;

    public AssertionController(AssertionService assertionService) {
        this.assertionService = assertionService;
    }

    @GetMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<AssertionCenterSummary> list() {
        return ApiResponse.ok(assertionService.summary());
    }

    @GetMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<AssertionRule> detail(@PathVariable String id) {
        return ApiResponse.ok(assertionService.get(id));
    }

    @PostMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<AssertionRule> create(@RequestBody AssertionRuleRequest request) {
        return ApiResponse.ok(assertionService.create(request));
    }

    @PutMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<AssertionRule> update(@PathVariable String id, @RequestBody AssertionRuleRequest request) {
        return ApiResponse.ok(assertionService.update(id, request));
    }

    @PostMapping(value = "/validate", produces = "application/json;charset=UTF-8")
    public ApiResponse<AssertionValidationResult> validate(@RequestBody AssertionValidationRequest request) {
        return ApiResponse.ok(assertionService.validate(request));
    }

    @GetMapping(value = "/{id}/references", produces = "application/json;charset=UTF-8")
    public ApiResponse<AssertionReferenceImpact> references(@PathVariable String id) {
        return ApiResponse.ok(assertionService.references(id));
    }

    @DeleteMapping(value = "/{id}", produces = "application/json;charset=UTF-8")
    public ApiResponse<AssertionDeleteResult> delete(@PathVariable String id) {
        return ApiResponse.ok(assertionService.delete(id));
    }
}
