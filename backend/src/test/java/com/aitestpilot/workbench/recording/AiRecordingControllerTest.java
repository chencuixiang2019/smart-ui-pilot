package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class AiRecordingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PlaywrightCodegenLauncher codegenLauncher;

    @MockBean
    private PlaywrightReplayLauncher replayLauncher;

    @MockBean
    private AiVisionRecordingLauncher aiVisionRecordingLauncher;

    @Test
    void aiRecordingEndpointFlowMatchesDetailedDesignLoop() throws Exception {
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
        when(aiVisionRecordingLauncher.launch(any(RecordingSession.class)))
                .thenAnswer(invocation -> {
                    RecordingSession session = invocation.getArgument(0);
                    return AiVisionLaunch.started(
                            "python target/ai-recording-driver/" + session.getId() + ".py",
                            "AI Playwright driver started",
                            "target/ai-recording-driver/" + session.getId() + ".py",
                            "target/ai-recording-driver/" + session.getId() + ".log"
                    );
                });

        String naturalLanguageYaml = "businessGoal: Login as buyer and search iPhone\\n"
                + "startUrl: https://test.shop.com/login\\n"
                + "allowScope:\\n"
                + "  - https://test.shop.com/*\\n"
                + "deniedActions:\\n"
                + "  - real payment\\n"
                + "tasks:\\n"
                + "  - name: query order\\n"
                + "    flow:\\n"
                + "      - ai: fill ticket number: 11111\\n"
                + "      - ai: click search button\\n";
        String body = "{"
                + "\"appId\":\"app_001\","
                + "\"envId\":\"env_test\","
                + "\"businessGoal\":\"以普通买家身份登录，搜索 iPhone，加入购物车并走到支付确认页，不提交真实支付。\","
                + "\"startUrl\":\"https://test.shop.com/login\","
                + "\"allowScope\":[\"https://test.shop.com/*\"],"
                + "\"deniedActions\":[\"真实支付\",\"删除数据\",\"修改权限\"],"
                + "\"naturalLanguageScript\":\"Login as buyer and search iPhone\","
                + "\"naturalLanguageScriptYaml\":\"" + naturalLanguageYaml + "\","
                + "\"executionMode\":\"ai\","
                + "\"aiApiEndpoint\":\"https://api.example.com/v1/chat/completions\","
                + "\"aiApiToken\":\"sk-test-token\","
                + "\"accountStrategy\":\"account_pool\","
                + "\"outputFormat\":\"json_yaml\","
                + "\"minConfidence\":85"
                + "}";

        String createResponse = mockMvc.perform(post("/api/ai-recordings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.aiTaskId").value(startsWith("ai_")))
                .andExpect(jsonPath("$.data.recordingId").value(startsWith("rec_")))
                .andExpect(jsonPath("$.data.status").value("created"))
                .andExpect(jsonPath("$.data.naturalLanguageScript").value("Login as buyer and search iPhone"))
                .andExpect(jsonPath("$.data.naturalLanguageScriptYaml").value(containsString("allowScope")))
                .andExpect(jsonPath("$.data.executionMode").value("ai"))
                .andExpect(jsonPath("$.data.aiApiEndpoint").value("https://api.example.com/v1/chat/completions"))
                .andExpect(jsonPath("$.data.aiApiToken").value("******"))
                .andExpect(jsonPath("$.data.browserLaunchUrl").value(startsWith("playwright-codegen://record/")))
                .andExpect(jsonPath("$.data.codegenLaunchStatus").value("started"))
                .andExpect(jsonPath("$.data.codegenLaunchCommand").value(containsString("playwright codegen --browser chromium --target python-pytest --output")))
                .andExpect(jsonPath("$.data.aiExecutionStatus").value("started"))
                .andExpect(jsonPath("$.data.aiExecutionCommand").value(containsString("python target/ai-recording-driver/")))
                .andExpect(jsonPath("$.data.aiExecutionMessage").value("AI Playwright driver started"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String aiTaskId = createResponse.replaceAll(".*\"aiTaskId\":\"([^\"]+)\".*", "$1");
        String recordingId = createResponse.replaceAll(".*\"recordingId\":\"([^\"]+)\".*", "$1");

        ArgumentCaptor<RecordingSession> aiDriverSession = ArgumentCaptor.forClass(RecordingSession.class);
        verify(aiVisionRecordingLauncher).launch(aiDriverSession.capture());
        assertThat(aiDriverSession.getValue().getNaturalLanguageScriptYaml()).contains("click search button");
        assertThat(aiDriverSession.getValue().getAiApiEndpoint()).isEqualTo("https://api.example.com/v1/chat/completions");
        assertThat(aiDriverSession.getValue().rawAiApiToken()).isEqualTo("sk-test-token");

        mockMvc.perform(post("/api/ai-recordings/" + aiTaskId + "/scan-elements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("elements_scanned"))
                .andExpect(jsonPath("$.data.elementCount").value(5));

        mockMvc.perform(get("/api/ai-recordings/" + aiTaskId + "/elements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].selector").value("#username"));

        mockMvc.perform(post("/api/ai-recordings/" + aiTaskId + "/generate-test-points"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("test_points_generated"))
                .andExpect(jsonPath("$.data.testPointCount").value(4));

        mockMvc.perform(post("/api/ai-recordings/" + aiTaskId + "/test-points/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewStatus\":\"approved\",\"comment\":\"测试点通过\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewStatus").value("approved"));

        mockMvc.perform(post("/api/ai-recordings/" + aiTaskId + "/generate-dsl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formatType\":\"json_yaml\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dslScriptId").value("dsl_" + recordingId));

        mockMvc.perform(post("/api/ai-recordings/" + aiTaskId + "/dry-run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dryRunStatus").value("passed"));

        mockMvc.perform(post("/api/ai-recordings/" + aiTaskId + "/script-review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewStatus\":\"approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scriptReviewStatus").value("approved"));

        mockMvc.perform(post("/api/ai-recordings/" + aiTaskId + "/publish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("published"))
                .andExpect(jsonPath("$.data.publishStatus").value("published"));

        mockMvc.perform(get("/api/recordings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordings[0].id").value(recordingId))
                .andExpect(jsonPath("$.data.recordings[0].recordingMode").value("ai"))
                .andExpect(jsonPath("$.data.recordings[0].status").value("converted"))
                .andExpect(jsonPath("$.data.recordings[0].testPointCount").value(4))
                .andExpect(jsonPath("$.data.recordings[0].naturalLanguageScriptYaml").value(containsString("businessGoal")))
                .andExpect(jsonPath("$.data.recordings[0].executionMode").value("ai"))
                .andExpect(jsonPath("$.data.recordings[0].aiApiEndpoint").value("https://api.example.com/v1/chat/completions"))
                .andExpect(jsonPath("$.data.recordings[0].codegenLaunchStatus").value("started"))
                .andExpect(jsonPath("$.data.recordings[0].aiExecutionStatus").value("started"))
                .andExpect(jsonPath("$.data.recordings[0].rawRecordingDraft").value(containsString("AI vision generated from natural language YAML")))
                .andExpect(jsonPath("$.data.recordings[0].rawRecordingDraft").value(containsString("page.goto(\"https://test.shop.com/login\")")))
                .andExpect(jsonPath("$.data.recordings[0].rawRecordingDraft").value(containsString("page.get_by_label(\"ticket number\").fill(\"11111\")")))
                .andExpect(jsonPath("$.data.recordings[0].rawRecordingDraft").value(containsString("page.get_by_role(\"button\", name=\"search\").click()")));
    }
}
