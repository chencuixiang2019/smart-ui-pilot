package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class RecordingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PlaywrightCodegenLauncher codegenLauncher;

    @Test
    void manualRecordingEndpointFlowMatchesMvpLoop() throws Exception {
        when(codegenLauncher.launch(any(RecordingSession.class)))
                .thenAnswer(invocation -> {
                    RecordingSession session = invocation.getArgument(0);
                    return CodegenLaunch.started(
                            "playwright-codegen://record/" + session.getId() + "?url=" + session.getStartUrl(),
                            "playwright codegen --browser " + session.getBrowserType() + " " + session.getStartUrl(),
                            "codegen popup requested"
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
                .andExpect(jsonPath("$.data.codegenLaunchCommand").value(containsString("playwright codegen --browser chromium")));

        mockMvc.perform(post("/api/recordings/" + id + "/stop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("script_review"))
                .andExpect(jsonPath("$.data.steps", hasSize(5)))
                .andExpect(jsonPath("$.data.steps[1].actionType").value("input"))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("原始录制稿")))
                .andExpect(jsonPath("$.data.rawRecordingDraft").value(containsString("await page.goto('https://test.shop.com/login')")))
                .andExpect(jsonPath("$.data.pytestCode").value(containsString("def test_login_flow")));

        mockMvc.perform(post("/api/recordings/" + id + "/convert-dsl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("converted"))
                .andExpect(jsonPath("$.data.dslScriptId").value(startsWith("dsl_")));

        mockMvc.perform(get("/api/recordings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordings[0].recordingName").value("登录流程录制"));
    }
}
