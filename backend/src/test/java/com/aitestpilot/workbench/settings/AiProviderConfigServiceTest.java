package com.aitestpilot.workbench.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class AiProviderConfigServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void savedConfigurationSurvivesServiceRecreation() {
        String previousPath = System.getProperty("aitestpilot.ai.config.path");
        Path configFile = tempDir.resolve("ai-provider-config.json");
        System.setProperty("aitestpilot.ai.config.path", configFile.toString());
        try {
            AiProviderConfigRequest request = new AiProviderConfigRequest();
            request.setApiEndpoint("http://foxhis.asuscomm.com:18080");
            request.setApiToken("saved-secret-token");
            request.setModelName("gpt-4o-mini");
            request.setTimeoutSeconds(75);
            request.setVisionEnabled(false);

            new AiProviderConfigService().update(request);
            AiProviderConfigService recreated = new AiProviderConfigService();

            assertThat(configFile).exists();
            assertThat(recreated.resolveApiEndpoint()).isEqualTo("http://foxhis.asuscomm.com:18080");
            assertThat(recreated.rawApiToken()).isEqualTo("saved-secret-token");
            assertThat(recreated.resolveModelName()).isEqualTo("gpt-4o-mini");
            assertThat(recreated.resolveTimeoutSeconds()).isEqualTo(75);
            assertThat(recreated.isVisionEnabled()).isFalse();
        } finally {
            if (previousPath == null) {
                System.clearProperty("aitestpilot.ai.config.path");
            } else {
                System.setProperty("aitestpilot.ai.config.path", previousPath);
            }
        }
    }
}
