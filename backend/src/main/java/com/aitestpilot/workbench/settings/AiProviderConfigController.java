package com.aitestpilot.workbench.settings;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings/ai-provider")
@CrossOrigin(originPatterns = {"http://127.0.0.1:*", "http://localhost:*"})
public class AiProviderConfigController {

    private final AiProviderConfigService configService;

    public AiProviderConfigController(AiProviderConfigService configService) {
        this.configService = configService;
    }

    @GetMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<AiProviderConfig> get() {
        return ApiResponse.ok(configService.get());
    }

    @PutMapping(produces = "application/json;charset=UTF-8")
    public ApiResponse<AiProviderConfig> update(@RequestBody AiProviderConfigRequest request) {
        return ApiResponse.ok(configService.update(request));
    }
}
