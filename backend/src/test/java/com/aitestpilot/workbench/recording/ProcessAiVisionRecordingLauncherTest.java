package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.settings.AiProviderConfigRequest;
import com.aitestpilot.workbench.settings.AiProviderConfigService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessAiVisionRecordingLauncherTest {

    @TempDir
    Path tempDir;

    @Test
    void pythonDriverUsesModelApiFromEnvironmentAndDoesNotPersistToken() {
        RecordingSession session = new RecordingSession();
        session.setId("rec_ai_1001");
        session.setStartUrl("https://test.shop.com/orders");
        session.setBrowserType("chromium");
        session.setNaturalLanguageScriptYaml(String.join("\n",
                "businessGoal: Query ticket order",
                "tasks:",
                "  - name: query order",
                "    flow:",
                "      - ai: fill ticket number: 11111",
                "      - ai: click search button"
        ));
        session.setAiApiEndpoint("https://api.example.com/v1/chat/completions");
        session.setAiApiToken("sk-test-token");

        AiProviderConfigService configService = new AiProviderConfigService(
                tempDir.resolve("python-driver-ai-config.json").toString());
        ProcessAiVisionRecordingLauncher launcher = new ProcessAiVisionRecordingLauncher(configService);

        String script = launcher.buildPythonDriverScript(session);
        List<String> command = launcher.buildCommand(new File("target/ai-recording-driver/rec_ai_1001.py"));

        assertThat(script).contains("AI_TESTPILOT_AI_API_ENDPOINT");
        assertThat(script).contains("AI_TESTPILOT_AI_API_TOKEN");
        assertThat(script).contains("urllib.request.Request");
        assertThat(script).contains("Authorization");
        assertThat(script).contains("page.get_by_role(\"button\", name=target)");
        assertThat(script).contains("fill ticket number: 11111");
        assertThat(script).doesNotContain("sk-test-token");
        assertThat(String.join(" ", command)).doesNotContain("sk-test-token");
    }

    @Test
    void launchEnvironmentFallsBackToSystemAiProviderConfigWhenSessionOmitsCredentials() {
        AiProviderConfigService configService = new AiProviderConfigService(
                tempDir.resolve("launcher-ai-config.json").toString());
        AiProviderConfigRequest request = new AiProviderConfigRequest();
        request.setApiEndpoint("https://api.config.example/v1/chat/completions");
        request.setApiToken("sk-config-token");
        request.setModelName("gpt-4o");
        request.setTimeoutSeconds(45);
        configService.update(request);

        RecordingSession session = new RecordingSession();
        session.setId("rec_ai_1002");
        session.setStartUrl("https://test.shop.com/orders");
        session.setBrowserType("chromium");
        session.setNaturalLanguageScriptYaml("tasks:\n  - ai: click search button\n");

        ProcessAiVisionRecordingLauncher launcher = new ProcessAiVisionRecordingLauncher(configService);

        Map<String, String> environment = launcher.buildAiEnvironment(session);

        assertThat(environment.get("AI_TESTPILOT_AI_API_ENDPOINT")).isEqualTo("https://api.config.example/v1/chat/completions");
        assertThat(environment.get("AI_TESTPILOT_AI_API_TOKEN")).isEqualTo("sk-config-token");
        assertThat(environment.get("AI_TESTPILOT_AI_MODEL")).isEqualTo("gpt-4o");
        assertThat(environment.get("AI_TESTPILOT_AI_REQUEST_TIMEOUT_SECONDS")).isEqualTo("45");
    }
}
