package com.aitestpilot.workbench.scenario;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.aitestpilot.workbench.authstate.AuthStateProfile;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.aitestpilot.workbench.recording.RecordingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.annotation.DirtiesContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ScenarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecordingService recordingService;

    @MockBean
    private AuthStateService authStateService;

    @Test
    void runReturnsConcreteValidationProblemsForDisconnectedScenario() throws Exception {
        String created = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"断线场景\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_search\",\"type\":\"recording\",\"name\":\"搜索工单\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_end\"}]}"))
                .andReturn().getResponse().getContentAsString();
        String id = created.replaceAll(".*?\\\"data\\\":\\{\\\"id\\\":\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("场景校验未通过")))
                .andExpect(jsonPath("$.message").value(containsString("搜索工单 是孤立节点")));
    }

    @Test
    void scenarioUsesOneAuthenticationPreconditionBeforeQueueingAllNodes() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        AuthStateProfile profile = authProfile("auth_buyer", "买家登录态", 3);
        when(authStateService.requireAvailableArtifact("auth_buyer", "app_001", "env_test"))
                .thenReturn(profile);
        when(authStateService.requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/login"))
                .thenReturn(profile);

        String createResponse = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"免登录购物场景\",\"appId\":\"app_001\","
                                + "\"envId\":\"env_test\",\"authProfileId\":\"auth_buyer\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_recording\",\"type\":\"recording\",\"name\":\"购买\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_recording\"},"
                                + "{\"id\":\"edge_2\",\"sourceNodeId\":\"node_recording\",\"targetNodeId\":\"node_end\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authProfileId").value("auth_buyer"))
                .andReturn().getResponse().getContentAsString();
        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/scenarios/" + id + "/validate")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("passed"))
                .andExpect(jsonPath("$.data.authProfileName").value("买家登录态"))
                .andExpect(jsonPath("$.data.authProfileVersion").value(3));

        String runResponse = mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("queued"))
                .andExpect(jsonPath("$.data.authPreconditionStatus").value("passed"))
                .andExpect(jsonPath("$.data.authPreconditionMessage").value(containsString("买家登录态")))
                .andExpect(jsonPath("$.data.runLogs", hasSize(4)))
                .andExpect(jsonPath("$.data.runLogs[0].nodeId").value("auth_precondition"))
                .andExpect(jsonPath("$.data.runLogs[0].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[1].nodeId").value("node_start"))
                .andReturn().getResponse().getContentAsString();

        String executionTaskId = runResponse.replaceAll(
                ".*?\"executionTaskId\":\"([^\"]+)\".*", "$1");
        mockMvc.perform(get("/api/execution-tasks/" + executionTaskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenarioId").value(id))
                .andExpect(jsonPath("$.data.envId").value("env_test"));

        verify(authStateService).requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/login");
    }

    @Test
    void failedAuthenticationPreconditionDoesNotCreateExecutionTask() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        AuthStateProfile profile = authProfile("auth_expired", "过期登录态", 2);
        when(authStateService.requireAvailableArtifact("auth_expired", "app_001", "env_test"))
                .thenReturn(profile);
        when(authStateService.requireUsableForTarget(
                "auth_expired", "app_001", "env_test", "https://test.shop.com/login"))
                .thenThrow(new IllegalStateException(
                        "登录态已失效，token=super-secret cookie=session-value storageState=raw"));

        String created = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"失效登录态场景\",\"appId\":\"app_001\","
                                + "\"envId\":\"env_test\",\"authProfileId\":\"auth_expired\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_recording\",\"type\":\"recording\",\"name\":\"购买\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_recording\"},"
                                + "{\"id\":\"edge_2\",\"sourceNodeId\":\"node_recording\",\"targetNodeId\":\"node_end\"}]}"))
                .andReturn().getResponse().getContentAsString();
        String id = created.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");
        mockMvc.perform(post("/api/scenarios/" + id + "/validate")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("登录态已失效"));

        mockMvc.perform(get("/api/scenarios/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("precondition_failed"))
                .andExpect(jsonPath("$.data.executionTaskId").isEmpty())
                .andExpect(jsonPath("$.data.runLogs", hasSize(1)))
                .andExpect(jsonPath("$.data.runLogs[0].nodeId").value("auth_precondition"))
                .andExpect(jsonPath("$.data.runLogs[0].status").value("failed"))
                .andExpect(jsonPath("$.data.runLogs[0].message").value("登录态已失效"));
    }

    @Test
    void authenticationPreconditionRejectsDifferentRunEnvironment() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        AuthStateProfile profile = authProfile("auth_buyer", "买家登录态", 3);
        when(authStateService.requireAvailableArtifact("auth_buyer", "app_001", "env_test"))
                .thenReturn(profile);

        String created = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"环境隔离场景\",\"appId\":\"app_001\","
                                + "\"envId\":\"env_test\",\"authProfileId\":\"auth_buyer\"}"))
                .andReturn().getResponse().getContentAsString();
        String id = created.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");
        mockMvc.perform(post("/api/scenarios/" + id + "/validate")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("passed"));

        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"envId\":\"env_staging\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("运行环境与登录态绑定环境不一致")));

        mockMvc.perform(get("/api/scenarios/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("precondition_failed"))
                .andExpect(jsonPath("$.data.executionTaskId").isEmpty())
                .andExpect(jsonPath("$.data.runLogs", hasSize(1)));
        verify(authStateService, never()).requireUsableForTarget(
                "auth_buyer", "app_001", "env_staging", "https://test.shop.com/login");
    }

    @Test
    void authenticationTargetUsesFirstRecordingOnConnectedExecutionPath() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        recordingService.get("rec_901").setStartUrl("https://test.shop.com/main");
        recordingService.get("rec_902").setDemoData(false);
        recordingService.get("rec_902").setScriptConfirmed(true);
        recordingService.get("rec_902").setStartUrl("https://test.shop.com/search");
        AuthStateProfile profile = authProfile("auth_buyer", "买家登录态", 3);
        when(authStateService.requireAvailableArtifact("auth_buyer", "app_001", "env_test"))
                .thenReturn(profile);
        when(authStateService.requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/main"))
                .thenReturn(profile);

        String created = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"拓扑顺序场景\",\"appId\":\"app_001\","
                                + "\"envId\":\"env_test\",\"authProfileId\":\"auth_buyer\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_second\",\"type\":\"recording\",\"name\":\"后续录制\",\"config\":{\"recordingId\":\"rec_902\"}},"
                                + "{\"id\":\"node_first\",\"type\":\"recording\",\"name\":\"首个录制\",\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_first\"},"
                                + "{\"id\":\"edge_2\",\"sourceNodeId\":\"node_first\",\"targetNodeId\":\"node_second\"},"
                                + "{\"id\":\"edge_3\",\"sourceNodeId\":\"node_second\",\"targetNodeId\":\"node_end\"}]}"))
                .andReturn().getResponse().getContentAsString();
        String id = created.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");
        mockMvc.perform(post("/api/scenarios/" + id + "/validate")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("passed"));
        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isOk());

        verify(authStateService).requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/main");
    }

    @Test
    void authenticationPreconditionDoesNotExposeTechnicalPaths() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        AuthStateProfile profile = authProfile("auth_buyer", "买家登录态", 3);
        when(authStateService.requireAvailableArtifact("auth_buyer", "app_001", "env_test"))
                .thenReturn(profile);
        when(authStateService.requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/login"))
                .thenThrow(new IllegalStateException(
                        "无法读取登录态: E:\\AI_test\\.aitestpilot\\auth-states\\auth_secret.json"));

        String created = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"错误脱敏场景\",\"appId\":\"app_001\","
                                + "\"envId\":\"env_test\",\"authProfileId\":\"auth_buyer\"}"))
                .andReturn().getResponse().getContentAsString();
        String id = created.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");
        mockMvc.perform(post("/api/scenarios/" + id + "/validate")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("登录态前置器验证失败，请前往数据管理重新验证"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(containsString("AI_test"))));

        mockMvc.perform(get("/api/scenarios/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runLogs[0].message")
                        .value("登录态前置器验证失败，请前往数据管理重新验证"));
    }

    @Test
    void scenarioAssetsExcludeSeededDemoRecordings() throws Exception {
        mockMvc.perform(get("/api/scenarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.availableRecordings", hasSize(0)));
    }

    @Test
    void confirmedRecordingRemainsEligibleWhenLatestValidationDidNotPass() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        recordingService.get("rec_901").setValidationStatus("failed");

        mockMvc.perform(post("/api/scenarios/scn_order_checkout/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("passed"))
                .andExpect(jsonPath("$.data.validationErrors", hasSize(0)));
    }

    @Test
    void createsAndReturnsScenarioModules() throws Exception {
        mockMvc.perform(get("/api/scenarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.modules", hasSize(2)))
                .andExpect(jsonPath("$.data.modules[0].id").value("automation"));

        mockMvc.perform(post("/api/scenarios/modules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"订单售后\",\"description\":\"退款与退货场景\",\"tone\":\"pink\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("module_")))
                .andExpect(jsonPath("$.data.label").value("订单售后"))
                .andExpect(jsonPath("$.data.description").value("退款与退货场景"))
                .andExpect(jsonPath("$.data.tone").value("pink"));
    }

    @Test
    void createsImportedScriptScenarioWithProvidedNodes() throws Exception {
        String payload = "{"
                + "\"name\":\"checkout_flow\","
                + "\"moduleId\":\"automation\","
                + "\"nodes\":["
                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"x\":160,\"y\":80,\"config\":{}},"
                + "{\"id\":\"node_script\",\"type\":\"script\",\"name\":\"checkout_flow.py\",\"x\":160,\"y\":190,\"config\":{\"language\":\"python\",\"script\":\"print('checkout')\",\"sourceFileName\":\"checkout_flow.py\"}},"
                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"x\":160,\"y\":320,\"config\":{}}"
                + "],"
                + "\"edges\":["
                + "{\"id\":\"edge_start_script\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_script\"},"
                + "{\"id\":\"edge_script_end\",\"sourceNodeId\":\"node_script\",\"targetNodeId\":\"node_end\"}"
                + "]} ";

        mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nodes", hasSize(3)))
                .andExpect(jsonPath("$.data.nodes[1].type").value("script"))
                .andExpect(jsonPath("$.data.nodes[1].config.sourceFileName").value("checkout_flow.py"))
                .andExpect(jsonPath("$.data.edges", hasSize(2)));
    }

    @Test
    void scenarioWritesAllowLocalViteFallbackPorts() throws Exception {
        mockMvc.perform(options("/api/scenarios/scn_order_checkout")
                        .header("Origin", "http://127.0.0.1:5174")
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5174"));
    }

    @Test
    void scenarioDesignerEndpointFlowMatchesDetailedDesign() throws Exception {
        recordingService.get("rec_901").setDemoData(false);

        mockMvc.perform(get("/api/scenarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.scenarios", hasSize(3)))
                .andExpect(jsonPath("$.data.selectedScenario.id").value("scn_order_checkout"))
                .andExpect(jsonPath("$.data.selectedScenario.nodes", hasSize(5)))
                .andExpect(jsonPath("$.data.selectedScenario.edges", hasSize(5)))
                .andExpect(jsonPath("$.data.nodeLibrary", hasSize(6)))
                .andExpect(jsonPath("$.data.nodeLibrary[0].type").value("recording"))
                .andExpect(jsonPath("$.data.availableDslScripts[0].id").value("dsl_rec_901"))
                .andExpect(jsonPath("$.data.availableRecordings", hasSize(1)))
                .andExpect(jsonPath("$.data.availableRecordings[0].id").value("rec_901"))
                .andExpect(jsonPath("$.data.availableRecordings[0].scriptConfirmed").value(true))
                .andExpect(jsonPath("$.data.availableRecordings[0].validationStatus").value("passed"));

        mockMvc.perform(get("/api/scenarios/scn_order_checkout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("用户登录到下单场景"))
                .andExpect(jsonPath("$.data.nodes[1].config.recordingId").value("rec_901"))
                .andExpect(jsonPath("$.data.edges[2].conditionExpression").value("${node_login.status} == 'passed'"));

        String createResponse = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"购物车冒烟场景\",\"description\":\"组合登录和购物车 DSL\",\"envId\":\"env_test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("scn_")))
                .andExpect(jsonPath("$.data.status").value("draft"))
                .andExpect(jsonPath("$.data.nodes[0].type").value("start"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        String updatePayload = "{"
                + "\"name\":\"购物车冒烟场景\","
                + "\"description\":\"登录后加入购物车\","
                + "\"moduleId\":\"automation\","
                + "\"envId\":\"env_test\","
                + "\"retryOnFailure\":true,"
                + "\"debugLogging\":true,"
                + "\"initialVariables\":{\"tenant\":\"shop\",\"locale\":\"zh-CN\"},"
                + "\"nodes\":["
                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"x\":100,\"y\":40,\"config\":{}},"
                + "{\"id\":\"node_login\",\"type\":\"recording\",\"name\":\"登录\",\"x\":100,\"y\":140,\"config\":{\"recordingId\":\"rec_901\",\"recordingVersion\":\"2026-06-18 10:30\",\"timeoutMs\":30000}},"
                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"x\":100,\"y\":260,\"config\":{}}"
                + "],"
                + "\"edges\":["
                + "{\"id\":\"edge_start_login\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_login\",\"label\":\"开始\"},"
                + "{\"id\":\"edge_login_end\",\"sourceNodeId\":\"node_login\",\"targetNodeId\":\"node_end\",\"label\":\"成功\"}"
                + "]"
                + "}";

        mockMvc.perform(put("/api/scenarios/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nodes", hasSize(3)))
                .andExpect(jsonPath("$.data.edges", hasSize(2)))
                .andExpect(jsonPath("$.data.moduleId").value("automation"))
                .andExpect(jsonPath("$.data.retryOnFailure").value(true))
                .andExpect(jsonPath("$.data.debugLogging").value(true))
                .andExpect(jsonPath("$.data.initialVariables.tenant").value("shop"))
                .andExpect(jsonPath("$.data.initialVariables.locale").value("zh-CN"))
                .andExpect(jsonPath("$.data.status").value("draft"));

        mockMvc.perform(post("/api/scenarios/" + id + "/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("passed"))
                .andExpect(jsonPath("$.data.validationErrors", hasSize(0)))
                .andExpect(jsonPath("$.data.validationSummary").value(containsString("3 个节点")));

        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\",\"datasetId\":\"loginData\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("queued"))
                .andExpect(jsonPath("$.data.executionTaskId").value(startsWith("exec_")))
                .andExpect(jsonPath("$.data.executionCenterPath").value("/execution"))
                .andExpect(jsonPath("$.data.runLogs", hasSize(3)))
                .andExpect(jsonPath("$.data.runLogs[0].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[1].status").value("queued"));

        mockMvc.perform(get("/api/scenarios/" + id + "/run-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)))
                .andExpect(jsonPath("$.data[1].nodeName").value("登录"));

        String copyResponse = mockMvc.perform(post("/api/scenarios/" + id + "/copy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("scn_")))
                .andExpect(jsonPath("$.data.name").value(containsString("副本")))
                .andExpect(jsonPath("$.data.moduleId").value("automation"))
                .andExpect(jsonPath("$.data.retryOnFailure").value(true))
                .andExpect(jsonPath("$.data.debugLogging").value(true))
                .andExpect(jsonPath("$.data.initialVariables.tenant").value("shop"))
                .andExpect(jsonPath("$.data.status").value("draft"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String copiedId = copyResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(delete("/api/scenarios/" + copiedId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenarios", hasSize(4)));

        mockMvc.perform(post("/api/scenarios/" + id + "/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"场景校验通过\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("published"))
                .andExpect(jsonPath("$.data.publishStatus").value("published"))
                .andExpect(jsonPath("$.data.currentVersion").value("v1"));

        mockMvc.perform(get("/api/scenarios/" + id + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].versionNo").value("v1"));
    }

    private AuthStateProfile authProfile(String id, String name, int version) {
        AuthStateProfile profile = new AuthStateProfile();
        profile.setId(id);
        profile.setName(name);
        profile.setAppId("app_001");
        profile.setEnvId("env_test");
        profile.setStatus("valid");
        profile.setStateAvailable(true);
        profile.setVersion(version);
        return profile;
    }
}
