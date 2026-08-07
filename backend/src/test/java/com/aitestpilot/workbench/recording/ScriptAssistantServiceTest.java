package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.settings.AiProviderConfigRequest;
import com.aitestpilot.workbench.settings.AiProviderConfigService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScriptAssistantServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void suggestUsesConfiguredAiResponseAsTheEditablePythonPreview() throws Exception {
        final AtomicReference<String> authorization = new AtomicReference<String>();
        final AtomicReference<String> requestBody = new AtomicReference<String>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
                requestBody.set(readBody(exchange.getRequestBody()));
                String response = "{\"choices\":[{\"message\":{\"content\":\"```python\\n"
                        + "from playwright.sync_api import Page, expect\\n\\n"
                        + "def test_login(page: Page) -> None:\\n"
                        + "    page.goto(\\\"https://test.shop.com/login\\\")\\n"
                        + "    expect(page.get_by_role(\\\"button\\\", name=\\\"登录\\\")).to_be_visible()\\n"
                        + "```\"}}]}";
                byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json;charset=UTF-8");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.close();
            }
        });
        server.start();

        try {
            RecordingSession session = new RecordingSession();
            session.setId("rec_ai_assistant");
            session.setRawRecordingDraft("from playwright.sync_api import Page, expect\n\n"
                    + "def test_login(page: Page) -> None:\n"
                    + "    page.goto(\"https://test.shop.com/login\")\n");
            RecordingService recordingService = mock(RecordingService.class);
            when(recordingService.get("rec_ai_assistant")).thenReturn(session);

            AiProviderConfigService configService = new AiProviderConfigService(
                    tempDir.resolve("script-assistant-ai-config.json").toString());
            AiProviderConfigRequest config = new AiProviderConfigRequest();
            config.setApiEndpoint("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions");
            config.setApiToken("test-ai-token");
            config.setModelName("test-model");
            config.setTimeoutSeconds(10);
            configService.update(config);

            ScriptAssistantRequest request = new ScriptAssistantRequest();
            request.setInstruction("为登录按钮补充可见性断言");
            ScriptAssistantResponse response = new ScriptAssistantService(recordingService, configService)
                    .suggest("rec_ai_assistant", request);

            assertThat(authorization.get()).isEqualTo("Bearer test-ai-token");
            assertThat(requestBody.get()).contains("test-model", "为登录按钮补充可见性断言", "page.goto");
            assertThat(response.getPatchedScript()).isEqualTo(
                    "from playwright.sync_api import Page, expect\n\n"
                            + "def test_login(page: Page) -> None:\n"
                            + "    page.goto(\"https://test.shop.com/login\")\n"
                            + "    expect(page.get_by_role(\"button\", name=\"登录\")).to_be_visible()"
            );
            assertThat(response.getPatchedScript()).doesNotContain("AI assistant note", "```python");
            assertThat(response.getDiffText()).contains("+    expect(page.get_by_role");
        } finally {
            server.stop(0);
        }
    }

    private static String readBody(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int read;
        while ((read = input.read(buffer)) >= 0) {
            output.write(buffer, 0, read);
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }
}
