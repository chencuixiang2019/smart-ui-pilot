package com.aitestpilot.workbench.healing;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/healing-records")
public class HealingController {

    private final HealingService healingService;

    public HealingController(HealingService healingService) {
        this.healingService = healingService;
    }

    @GetMapping
    public ApiResponse<HealingCenterSummary> summary() {
        return ApiResponse.ok(healingService.summary());
    }

    @GetMapping("/{id}")
    public ApiResponse<HealingRecord> get(@PathVariable String id) {
        return ApiResponse.ok(healingService.get(id));
    }

    @PostMapping("/{id}/apply")
    public ApiResponse<HealingRecord> apply(@PathVariable String id, @RequestBody(required = false) HealingApplyRequest request) {
        return ApiResponse.ok(healingService.apply(id, request));
    }

    @PostMapping("/{id}/auto-repair")
    public ApiResponse<HealingRecord> autoRepair(@PathVariable String id, @RequestBody(required = false) HealingAutoRepairRequest request) {
        return ApiResponse.ok(healingService.autoRepair(id, request));
    }

    @PostMapping("/{id}/verify")
    public ApiResponse<HealingRecord> verify(@PathVariable String id, @RequestBody(required = false) HealingVerifyRequest request) {
        return ApiResponse.ok(healingService.verify(id, request));
    }
}
