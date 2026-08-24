package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = AiTestPilotWorkbenchApplication.class,
        properties = "aitestpilot.ai.config.path=target/test-recording-controller-ai-config.json"
)
@AutoConfigureMockMvc
class RecordingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PlaywrightCodegenLauncher codegenLauncher;

    @MockBean
    private PlaywrightReplayLauncher replayLauncher;

    @MockBean
    private AuthStateService authStateService;

    @Test
    void unavailableAuthStateReturnsReadableConflictInsteadOfServerError() throws Exception {
        when(authStateService.requireAvailableArtifact("auth_expired", "app_001", "env_test"))
                .thenThrow(new IllegalStateException("登录态不可用，请重新获取并验证"));

        String body = "{"
                + "\"recordingMode\":\"manual\","
                + "\"appId\":\"app_001\","
                + "\"envId\":\"env_test\","
                + "\"recordingName\":\"登录态异常录制\","
                + "\"startUrl\":\"https://test.shop.com/orders\","
                + "\"browserType\":\"chromium\","
                + "\"authProfileId\":\"auth_expired\""
                + "}";

        mockMvc.perform(post("/api/recordings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("登录态不可用，请重新获取并验证"));
    }

    @Test
    void manualRecordingEndpointFlowMatchesMvpLoop() throws Exception {
        when(codegenLauncher.launch(any(RecordingSession.class)))
                .thenAnswer(invocation -> {
                    RecordingSession session = invocation.getArgument(0);
                    return CodegenLaunch.started(
                            "playwright-codegen://record/" + session.getId() + "?url=" + session.getStartUrl(),
                            "playwright codegen --browser " + session.getBrowserType() + " --target python-pytest --output target/test-codegen-output/" + session.getId() + ".py " + session.getStartUrl(),
                            "codegen popup requested",
                            "target/test-codegen-output/" + session.getId() + ".py"
                    );
                });

        String body = "{"
                + "\"recordingMode\":\"manual\","
                + "\"appId\":\"app_001\","
                + "\"envId\":\"env_test\","
                + "\"recordingName\":\"登录流程录制\","
                + "\"startUrl\":\"https://test.shop.com/login\","
                + "\"browserType\":\"chromium\","
                + "\"capturePolicy\":{\"screenshots\":\"key_only\",\"domSnapshots\":\"key_only\",\"fullVideo\":false}"
                + "}";

        String createResponse = mockMvc.perform(post("/api/recordings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("draft"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = createResponse.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/recordings/" + id + "/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("recording"))
                .andExpect(jsonPath("$.data.browserLaunchUrl").value(startsWith("playwright-codegen://record/")))
                .andExpect(jsonPath("$.data.codegenLaunchStatus").value("started"))
                .andExpect(jsonPath("$.data.codegenLaunchCommand").value(containsString("playwright codegen --browser chromium --target python-pytest --output")));

        mockMvc.perform(post("/api/recordings/" + id + "/stop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("script_review"))
                .andExpect(jsonPath("$.data.steps", hasSize(5)))
                .andExpect(jsonPath("$.data.steps[1].actionType").value("input"))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("原始录制稿")))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("from playwright.sync_api import Page, expect")))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("def test_example(page: Page) -> None:")))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("page.goto(\"https://test.shop.com/login\")")))
                .andExpect(jsonPath("$.data.pytestCode").value(containsString("def test_example(page: Page) -> None:")))
                .andExpect(jsonPath("$.data.scriptConfirmed").value(false));

        mockMvc.perform(post("/api/recordings/" + id + "/confirm-script"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("script_review"))
                .andExpect(jsonPath("$.data.scriptConfirmed").value(true))
                .andExpect(jsonPath("$.data.scriptConfirmedAt").isNotEmpty());

        mockMvc.perform(post("/api/recordings/" + id + "/convert-dsl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("converted"))
                .andExpect(jsonPath("$.data.dslScriptId").value(startsWith("dsl_")));

        mockMvc.perform(get("/api/recordings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordings[0].recordingName").value("登录流程录制"));
    }

    @Test
    void replayEndpointLaunchesSavedRawDraft() throws Exception {
        when(replayLauncher.launch(any(RecordingSession.class)))
                .thenAnswer(invocation -> {
                    RecordingSession session = invocation.getArgument(0);
                    return ReplayLaunch.started(
                            "python target/replay-" + session.getId() + ".py",
                            "browser playback requested",
                            "target/replay-" + session.getId() + ".py"
                    ).withFinalScreenshot(
                            "screenshots/" + session.getId() + "/validation-final.png",
                            "data:image/png;base64,ZmFrZS1wbmc="
                    ).withVideoPath(
                            "videos/" + session.getId() + "/validation_" + session.getId() + "_video.webm"
                    ).withLogText(
                            "[AITESTPILOT] headless chromium validation\n"
                                    + "[AITESTPILOT_STEP_START] 1|page.goto\n"
                                    + "[AITESTPILOT_STEP_PASS] 1|0.4s\n"
                    );
                });

        mockMvc.perform(post("/api/recordings/rec_901/replay"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.replayStatus").value("started"))
                .andExpect(jsonPath("$.data.replayMessage").value(containsString("后台")))
                .andExpect(jsonPath("$.data.replayMessage").value(not(containsString("弹出的浏览器窗口"))))
                .andExpect(jsonPath("$.data.replayCommand").value(containsString("python target/replay-rec_901.py")))
                .andExpect(jsonPath("$.data.replayCommand").value(not(containsString("--headed"))))
                .andExpect(jsonPath("$.data.replayCommand").value(not(containsString("--browser"))))
                .andExpect(jsonPath("$.data.validationLog").value(containsString("[AITESTPILOT_STEP_PASS] 1")))
                .andExpect(jsonPath("$.data.replayScriptPath").value(containsString("replay-rec_901.py")))
                .andExpect(jsonPath("$.data.validationStatus").value("passed"))
                .andExpect(jsonPath("$.data.validationResults", hasSize(5)))
                .andExpect(jsonPath("$.data.validationResults[0].status").value("passed"))
                .andExpect(jsonPath("$.data.validationVideoPath").value("videos/rec_901/validation_rec_901_video.webm"))
                .andExpect(jsonPath("$.data.validationVideoUrl").value("/artifacts/videos/rec_901/validation_rec_901_video.webm"))
                .andExpect(jsonPath("$.data.validationFinalScreenshot.ref").value("screenshots/rec_901/validation-final.png"))
                .andExpect(jsonPath("$.data.validationFinalScreenshot.dataUrl").value(startsWith("data:image/png;base64,")));
    }

    @Test
    void copyAndDeleteRecordingEndpointsManageAssets() throws Exception {
        mockMvc.perform(post("/api/recordings/rec_901/copy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(startsWith("rec_")))
                .andExpect(jsonPath("$.data.recordingName").value("登录流程录制 副本"))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("原始录制稿")))
                .andExpect(jsonPath("$.data.dslScriptId").value(startsWith("dsl_rec_")));

        mockMvc.perform(delete("/api/recordings/rec_901"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.recordings[*].id").isArray())
                .andExpect(jsonPath("$.data.recordings[?(@.id == 'rec_901')]").isEmpty());
    }

    @Test
    void importRecordingEndpointCreatesScriptReviewAsset() throws Exception {
        String body = "{"
                + "\"appId\":\"app_001\","
                + "\"envId\":\"env_test\","
                + "\"recordingName\":\"导入登录录制\","
                + "\"startUrl\":\"https://test.shop.com/login\","
                + "\"browserType\":\"chromium\","
                + "\"sourceFileName\":\"login.py\","
                + "\"rawRecordingDraft\":\"from playwright.sync_api import Page\\n\\ndef test_example(page: Page):\\n    page.goto(\\\"https://test.shop.com/login\\\")\\n\""
                + "}";

        mockMvc.perform(post("/api/recordings/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordingName").value("导入登录录制"))
                .andExpect(jsonPath("$.data.status").value("script_review"))
                .andExpect(jsonPath("$.data.sourceFileName").value("login.py"))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("def test_example")))
                .andExpect(jsonPath("$.data.scriptConfirmed").value(false));
    }

    @Test
    void scriptAssistantUsesConfiguredAiProviderAndAppliesPatchToRawDraft() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String response = "{\"choices\":[{\"message\":{\"content\":\"from playwright.sync_api import Page, expect\\n\\n"
                        + "def test_example(page: Page):\\n"
                        + "    page.goto(\\\"https://test.shop.com/login\\\")\\n"
                        + "    expect(page.get_by_text(\\\"Welcome\\\")).to_be_visible()\"}}]}";
                byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json;charset=UTF-8");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.close();
            }
        });
        server.start();
        try {
            String importResponse = mockMvc.perform(post("/api/recordings/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"appId\":\"app_001\","
                                + "\"envId\":\"env_test\","
                                + "\"recordingName\":\"script assistant target\","
                                + "\"startUrl\":\"https://test.shop.com/login\","
                                + "\"browserType\":\"chromium\","
                                + "\"rawRecordingDraft\":\"from playwright.sync_api import Page, expect\\n\\ndef test_example(page: Page):\\n    page.goto(\\\"https://test.shop.com/login\\\")\\n\""
                                + "}"))
                .andExpect(status().isOk())
                .andReturn()
                    .getResponse()
                    .getContentAsString();
            String recordingId = importResponse.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

            mockMvc.perform(put("/api/settings/ai-provider")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"apiEndpoint\":\"http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions\","
                                + "\"apiToken\":\"sk-config-secret\","
                                + "\"modelName\":\"gpt-4o-mini\","
                                + "\"timeoutSeconds\":30,"
                                + "\"visionEnabled\":true"
                                + "}"))
                    .andExpect(status().isOk());

            String suggestBody = "{"
                + "\"instruction\":\"add assertion for welcome text\","
                + "\"originalScript\":\"from playwright.sync_api import Page, expect\\n\\ndef test_example(page: Page):\\n    page.goto(\\\"https://test.shop.com/login\\\")\\n\","
                + "\"useSystemConfig\":true"
                    + "}";

            mockMvc.perform(post("/api/recordings/" + recordingId + "/script-assistant/suggest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(suggestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("suggested"))
                    .andExpect(jsonPath("$.data.apiEndpoint").value("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions"))
                    .andExpect(jsonPath("$.data.modelName").value("gpt-4o-mini"))
                    .andExpect(jsonPath("$.data.apiToken").value("******"))
                    .andExpect(jsonPath("$.data.patchedScript").value(containsString("expect(page.get_by_text(\"Welcome\")).to_be_visible()")))
                    .andExpect(jsonPath("$.data.diffText").value(containsString("+    expect(page.get_by_text(\"Welcome\"))")));

            String applyBody = "{"
                    + "\"patchedScript\":\"from playwright.sync_api import Page, expect\\n\\ndef test_example(page: Page):\\n    page.goto(\\\"https://test.shop.com/login\\\")\\n    expect(page.get_by_text(\\\"Welcome\\\")).to_be_visible()\""
                    + "}";

            mockMvc.perform(post("/api/recordings/" + recordingId + "/script-assistant/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("expect(page.get_by_text(\"Welcome\")).to_be_visible()")))
                    .andExpect(jsonPath("$.data.pytestCode").value(containsString("expect(page.get_by_text(\"Welcome\")).to_be_visible()")));
        } finally {
            server.stop(0);
        }
    }

}
