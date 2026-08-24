package com.aitestpilot.workbench.scenario;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.aitestpilot.workbench.authstate.AuthStateProfile;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.aitestpilot.workbench.recording.PlaywrightReplayLauncher;
import com.aitestpilot.workbench.recording.RecordingService;
import com.aitestpilot.workbench.recording.RecordingSession;
import com.aitestpilot.workbench.recording.ReplayLaunch;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.annotation.DirtiesContext;

import java.lang.reflect.Method;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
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

@SpringBootTest(
        classes = AiTestPilotWorkbenchApplication.class,
        properties = "aitestpilot.recordings.persistence.enabled=false"
)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ScenarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecordingService recordingService;

    @Autowired
    private ScenarioService scenarioService;

    @MockBean
    private AuthStateService authStateService;

    @MockBean
    private PlaywrightReplayLauncher replayLauncher;

    private ReplayLaunch replayPassed(RecordingSession session) {
        return ReplayLaunch.started("pytest " + session.getId(), "回放通过", "run/" + session.getId() + ".py")
                .withFinalScreenshot("screenshots/" + session.getId() + "/final.png",
                        "data:image/png;base64,ZmFrZQ==")
                .withVideoPath("videos/" + session.getId() + "/validation.webm")
                .withLogText("[AITESTPILOT_STEP_PASS] 1|navigate|打开页面|0.4s");
    }

    private ReplayLaunch replayFailed(RecordingSession session) {
        return ReplayLaunch.started("pytest " + session.getId(), "回放失败", "run/" + session.getId() + ".py")
                .withFinalScreenshot("screenshots/" + session.getId() + "/failed.png",
                        "data:image/png;base64,ZmFrZQ==")
                .withVideoPath("videos/" + session.getId() + "/validation-failed.webm")
                .withLogText("[AITESTPILOT_STEP_FAIL] 1|navigate|打开页面|0.4s");
    }

    @Test
    void runExecutesDisconnectedCaseNodesAsSerialSuiteItems() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation ->
                replayPassed(invocation.getArgument(0)));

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
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("success"))
                .andExpect(jsonPath("$.data.runLogs", hasSize(3)))
                .andExpect(jsonPath("$.data.runLogs[0].nodeId").value("node_start"))
                .andExpect(jsonPath("$.data.runLogs[1].nodeId").value("node_search"))
                .andExpect(jsonPath("$.data.runLogs[2].nodeId").value("node_end"));
    }

    @Test
    void scenarioUsesOneAuthenticationPreconditionBeforeQueueingAllNodes() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation ->
                replayPassed(invocation.getArgument(0)));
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
                .andExpect(jsonPath("$.data.runStatus").value("success"))
                .andExpect(jsonPath("$.data.authPreconditionStatus").value("passed"))
                .andExpect(jsonPath("$.data.authPreconditionMessage").value(containsString("买家登录态")))
                .andExpect(jsonPath("$.data.runLogs", hasSize(4)))
                .andExpect(jsonPath("$.data.runLogs[0].nodeId").value("auth_precondition"))
                .andExpect(jsonPath("$.data.runLogs[0].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[1].nodeId").value("node_start"))
                .andExpect(jsonPath("$.data.runLogs[2].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[3].status").value("passed"))
                .andReturn().getResponse().getContentAsString();

        String executionTaskId = runResponse.replaceAll(
                ".*?\"executionTaskId\":\"([^\"]+)\".*", "$1");
        mockMvc.perform(get("/api/execution-tasks/" + executionTaskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenarioId").value(id))
                .andExpect(jsonPath("$.data.envId").value("env_test"))
                .andExpect(jsonPath("$.data.status").value("success"))
                .andExpect(jsonPath("$.data.steps", hasSize(4)))
                .andExpect(jsonPath("$.data.steps[0].id").value("auth_precondition"))
                .andExpect(jsonPath("$.data.steps[0].stepNo").value(1))
                .andExpect(jsonPath("$.data.steps[1].stepNo").value(2))
                .andExpect(jsonPath("$.data.steps[2].stepNo").value(3))
                .andExpect(jsonPath("$.data.steps[2].action").value("recording(rec_901)"))
                .andExpect(jsonPath("$.data.screenshot").value("screenshots/rec_901/final.png"))
                .andExpect(jsonPath("$.data.videoPath").value("videos/rec_901/validation.webm"));

        verify(authStateService).requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/login");
    }

    @Test
    void runScenarioExecutesRecordingNodesAndUpdatesExecutionTaskArtifacts() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation ->
                replayPassed(invocation.getArgument(0)));

        String createResponse = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"真实执行购物场景\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_recording\",\"type\":\"recording\",\"name\":\"登录购买\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_recording\"},"
                                + "{\"id\":\"edge_2\",\"sourceNodeId\":\"node_recording\",\"targetNodeId\":\"node_end\"}]}"))
                .andReturn().getResponse().getContentAsString();
        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        String runResponse = mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\",\"datasetId\":\"loginData\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("success"))
                .andExpect(jsonPath("$.data.runLogs", hasSize(3)))
                .andExpect(jsonPath("$.data.runLogs[0].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[1].nodeName").value("登录购买"))
                .andExpect(jsonPath("$.data.runLogs[1].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[2].status").value("passed"))
                .andReturn().getResponse().getContentAsString();
        String executionTaskId = runResponse.replaceAll(
                ".*?\"executionTaskId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/execution-tasks/" + executionTaskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("success"))
                .andExpect(jsonPath("$.data.progress").value(100))
                .andExpect(jsonPath("$.data.currentStepName").value("结束"))
                .andExpect(jsonPath("$.data.steps", hasSize(3)))
                .andExpect(jsonPath("$.data.steps[1].name").value("登录购买"))
                .andExpect(jsonPath("$.data.steps[1].action").value("recording(rec_901)"))
                .andExpect(jsonPath("$.data.steps[1].status").value("passed"))
                .andExpect(jsonPath("$.data.logs", hasSize(3)))
                .andExpect(jsonPath("$.data.screenshot").value("screenshots/rec_901/final.png"))
                .andExpect(jsonPath("$.data.videoPath").value("videos/rec_901/validation.webm"))
                .andExpect(jsonPath("$.data.reportId").value(startsWith("report_")));
    }

    @Test
    void recordingNodeReplayUsesLatestBoundAuthenticationState() throws Exception {
        RecordingSession recording = recordingService.get("rec_901");
        recording.setDemoData(false);
        recording.setAuthProfileId("auth_buyer");
        recording.setAuthProfileName("旧登录态");
        recording.setAuthProfileVersion(1);
        setRawAuthStatePath(recording, "target/auth/old-state.json");
        setRawAuthSessionStatePath(recording, "target/auth/old-session.json");

        AuthStateProfile latestProfile = authProfile("auth_buyer", "买家登录态", 4);
        latestProfile.setStatePath("target/auth/latest-state.json");
        latestProfile.setSessionStatePath("target/auth/latest-session.json");
        when(authStateService.requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/login"))
                .thenReturn(latestProfile);
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation -> {
            RecordingSession replaySession = invocation.getArgument(0);
            assertEquals("auth_buyer", replaySession.getAuthProfileId());
            assertEquals("买家登录态", replaySession.getAuthProfileName());
            assertEquals(4, replaySession.getAuthProfileVersion());
            assertEquals("target/auth/latest-state.json", rawAuthStatePath(replaySession));
            assertEquals("target/auth/latest-session.json", rawAuthSessionStatePath(replaySession));
            return replayPassed(replaySession);
        });

        ScenarioNode node = new ScenarioNode();
        node.setId("node_recording");
        node.setType("recording");
        node.setName("登录后购票");
        java.util.Map<String, Object> config = new java.util.LinkedHashMap<String, Object>();
        config.put("recordingId", "rec_901");
        node.setConfig(config);

        Method runNode = ScenarioService.class.getDeclaredMethod("runNode", ScenarioNode.class);
        runNode.setAccessible(true);
        Object outcome = runNode.invoke(scenarioService, node);

        assertNotNull(outcome);
        assertEquals(4, recording.getAuthProfileVersion());
        verify(authStateService).requireUsableForTarget(
                "auth_buyer", "app_001", "env_test", "https://test.shop.com/login");
    }

    @Test
    void scenarioRunDoesNotUseRecordingBoundAuthenticationPrecondition() throws Exception {
        RecordingSession recording = recordingService.get("rec_901");
        recording.setDemoData(false);
        recording.setAuthProfileId("auth_expired");
        recording.setAuthProfileName("失效登录态");
        recording.setAuthProfileVersion(2);
        setRawAuthStatePath(recording, "target/auth/expired-recording-state.json");
        when(authStateService.requireUsableForTarget(
                "auth_expired", "app_001", "env_test", "https://test.shop.com/login"))
                .thenThrow(new IllegalStateException("登录态已失效，已阻止启动录制"));
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation -> {
            RecordingSession replaySession = invocation.getArgument(0);
            assertEquals(null, replaySession.getAuthProfileId());
            assertEquals(null, rawAuthStatePath(replaySession));
            return replayPassed(replaySession);
        });

        String createResponse = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"登录脚本已在场景中执行\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_recording\",\"type\":\"recording\",\"name\":\"业务脚本\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_recording\"},"
                                + "{\"id\":\"edge_2\",\"sourceNodeId\":\"node_recording\",\"targetNodeId\":\"node_end\"}]}"))
                .andReturn().getResponse().getContentAsString();
        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("success"))
                .andExpect(jsonPath("$.data.runLogs", hasSize(3)))
                .andExpect(jsonPath("$.data.runLogs[1].status").value("passed"));

        verify(authStateService, never()).requireUsableForTarget(
                "auth_expired", "app_001", "env_test", "https://test.shop.com/login");
    }

    @Test
    void scenarioRecordingNodesReuseScenarioAuthenticationState() throws Exception {
        RecordingSession recording = recordingService.get("rec_901");
        recording.setDemoData(false);
        recording.setAuthProfileId("auth_old");
        recording.setAuthProfileName("旧录制登录态");
        recording.setAuthProfileVersion(1);
        setRawAuthStatePath(recording, "target/auth/old-recording-state.json");

        AuthStateProfile scenarioProfile = authProfile("auth_scene", "场景统一登录态", 6);
        scenarioProfile.setStatePath("target/auth/latest-scenario-state.json");
        scenarioProfile.setSessionStatePath("target/auth/latest-scenario-session.json");
        when(authStateService.requireAvailableArtifact("auth_scene", "app_001", "env_test"))
                .thenReturn(scenarioProfile);
        when(authStateService.requireUsableForTarget(
                "auth_scene", "app_001", "env_test", "https://test.shop.com/login"))
                .thenReturn(scenarioProfile);
        int[] replayCount = new int[] { 0 };
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation -> {
            replayCount[0]++;
            RecordingSession replaySession = invocation.getArgument(0);
            assertEquals("auth_scene", replaySession.getAuthProfileId());
            assertEquals("场景统一登录态", replaySession.getAuthProfileName());
            assertEquals(6, replaySession.getAuthProfileVersion());
            assertEquals("target/auth/latest-scenario-state.json", rawAuthStatePath(replaySession));
            assertEquals("target/auth/latest-scenario-session.json", rawAuthSessionStatePath(replaySession));
            return replayPassed(replaySession);
        });

        String createResponse = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"使用场景登录态运行\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"authProfileId\":\"auth_scene\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_recording_1\",\"type\":\"recording\",\"name\":\"进入业务页\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_recording_2\",\"type\":\"recording\",\"name\":\"查询工单\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_recording_1\"},"
                                + "{\"id\":\"edge_2\",\"sourceNodeId\":\"node_recording_1\",\"targetNodeId\":\"node_recording_2\"},"
                                + "{\"id\":\"edge_3\",\"sourceNodeId\":\"node_recording_2\",\"targetNodeId\":\"node_end\"}]}"))
                .andReturn().getResponse().getContentAsString();
        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("success"))
                .andExpect(jsonPath("$.data.authProfileVersion").value(6));

        assertEquals("auth_old", recording.getAuthProfileId());
        assertEquals(1, recording.getAuthProfileVersion());
        assertEquals(2, replayCount[0]);
        verify(authStateService).requireUsableForTarget(
                "auth_scene", "app_001", "env_test", "https://test.shop.com/login");
    }

    @Test
    void failedRecordingNodeStopsScenarioAndMarksFollowingNodesFailed() throws Exception {
        recordingService.get("rec_901").setDemoData(false);
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation ->
                replayFailed(invocation.getArgument(0)));

        String createResponse = mockMvc.perform(post("/api/scenarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"失败停止场景\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"nodes\":["
                                + "{\"id\":\"node_start\",\"type\":\"start\",\"name\":\"开始\",\"config\":{}},"
                                + "{\"id\":\"node_recording\",\"type\":\"recording\",\"name\":\"失败录制\","
                                + "\"config\":{\"recordingId\":\"rec_901\"}},"
                                + "{\"id\":\"node_end\",\"type\":\"end\",\"name\":\"结束\",\"config\":{}}],"
                                + "\"edges\":["
                                + "{\"id\":\"edge_1\",\"sourceNodeId\":\"node_start\",\"targetNodeId\":\"node_recording\"},"
                                + "{\"id\":\"edge_2\",\"sourceNodeId\":\"node_recording\",\"targetNodeId\":\"node_end\"}]}"))
                .andReturn().getResponse().getContentAsString();
        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        String runResponse = mockMvc.perform(post("/api/scenarios/" + id + "/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runStatus").value("failed"))
                .andExpect(jsonPath("$.data.runLogs[1].status").value("failed"))
                .andExpect(jsonPath("$.data.runLogs[2].status").value("failed"))
                .andReturn().getResponse().getContentAsString();
        String executionTaskId = runResponse.replaceAll(
                ".*?\"executionTaskId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/execution-tasks/" + executionTaskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("failed"))
                .andExpect(jsonPath("$.data.failureReason").value(containsString("失败录制")))
                .andExpect(jsonPath("$.data.steps[1].status").value("failed"))
                .andExpect(jsonPath("$.data.steps[2].status").value("failed"))
                .andExpect(jsonPath("$.data.screenshot").value("screenshots/rec_901/failed.png"))
                .andExpect(jsonPath("$.data.videoPath").value("videos/rec_901/validation-failed.webm"));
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
        when(replayLauncher.launch(any(RecordingSession.class))).thenAnswer(invocation ->
                replayPassed(invocation.getArgument(0)));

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
                .andExpect(jsonPath("$.data.runStatus").value("success"))
                .andExpect(jsonPath("$.data.executionTaskId").value(startsWith("exec_")))
                .andExpect(jsonPath("$.data.executionCenterPath").value("/execution"))
                .andExpect(jsonPath("$.data.runLogs", hasSize(3)))
                .andExpect(jsonPath("$.data.runLogs[0].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[1].status").value("passed"))
                .andExpect(jsonPath("$.data.runLogs[2].status").value("passed"));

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

    private String rawAuthStatePath(RecordingSession session) throws Exception {
        Method method = RecordingSession.class.getDeclaredMethod("rawAuthStatePath");
        method.setAccessible(true);
        return (String) method.invoke(session);
    }

    private String rawAuthSessionStatePath(RecordingSession session) throws Exception {
        Method method = RecordingSession.class.getDeclaredMethod("rawAuthSessionStatePath");
        method.setAccessible(true);
        return (String) method.invoke(session);
    }

    private void setRawAuthStatePath(RecordingSession session, String path) throws Exception {
        Method method = RecordingSession.class.getDeclaredMethod("setAuthStatePath", String.class);
        method.setAccessible(true);
        method.invoke(session, path);
    }

    private void setRawAuthSessionStatePath(RecordingSession session, String path) throws Exception {
        Method method = RecordingSession.class.getDeclaredMethod("setAuthSessionStatePath", String.class);
        method.setAccessible(true);
        method.invoke(session, path);
    }
}
