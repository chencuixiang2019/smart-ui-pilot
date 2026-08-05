package com.aitestpilot.workbench.security;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.aitestpilot.workbench.authstate.AuthStateProfile;
import com.aitestpilot.workbench.authstate.AuthStateProfileRequest;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.aitestpilot.workbench.execution.ExecutionService;
import com.aitestpilot.workbench.execution.ExecutionTask;
import com.aitestpilot.workbench.execution.ExecutionTaskRequest;
import com.aitestpilot.workbench.recording.AiRecordingService;
import com.aitestpilot.workbench.recording.AiRecordingTask;
import com.aitestpilot.workbench.recording.CreateAiRecordingRequest;
import com.aitestpilot.workbench.recording.CreateRecordingRequest;
import com.aitestpilot.workbench.recording.RecordingService;
import com.aitestpilot.workbench.recording.RecordingSession;
import com.aitestpilot.workbench.scenario.ScenarioDefinition;
import com.aitestpilot.workbench.scenario.ScenarioRequest;
import com.aitestpilot.workbench.scenario.ScenarioService;
import com.aitestpilot.workbench.usermanagement.PlatformUserRequest;
import com.aitestpilot.workbench.usermanagement.UserManagementService;
import com.aitestpilot.workbench.usermanagement.UserRole;
import com.aitestpilot.workbench.usermanagement.UserRoleRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = AiTestPilotWorkbenchApplication.class,
        properties = {
                "aitestpilot.security.enabled=true",
                "aitestpilot.user-management.persistence.enabled=false",
                "aitestpilot.recordings.persistence.enabled=false",
                "aitestpilot.auth-state.dir=target/test-auth-state-scope"
        })
@AutoConfigureMockMvc(print = MockMvcPrint.NONE, printOnlyOnFailure = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApplicationScopeIntegrationTest {
    private static final String ACCESS_DENIED_MESSAGE = "无权访问该应用数据";
    private static final String TEST_USERNAME = "scopeuser";
    private static final String TEST_PASSWORD = "Scope123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserManagementService userManagementService;
    @Autowired private RecordingService recordingService;
    @Autowired private AiRecordingService aiRecordingService;
    @Autowired private ScenarioService scenarioService;
    @Autowired private AuthStateService authStateService;
    @Autowired private ExecutionService executionService;

    private String authorizedRecordingId;
    private String unauthorizedRecordingId;
    private String unauthorizedAiRecordingId;
    private String authorizedAiRecordingId;
    private String authorizedScenarioId;
    private String unauthorizedScenarioId;
    private String authorizedAuthStateId;
    private String unauthorizedAuthStateId;
    private String authorizedExecutionId;
    private String unauthorizedExecutionId;

    @BeforeAll
    void seedScopedUserAndApplicationOwnedResources() {
        UserRoleRequest roleRequest = new UserRoleRequest();
        roleRequest.setName("Scope integration role");
        roleRequest.setDescription("Application scope integration tests");
        roleRequest.setDataScope("applications");
        roleRequest.setPermissionKeys(Arrays.asList(
                "menu.recording.view", "action.recording.manage",
                "menu.scenario.view", "action.scenario.manage",
                "menu.data.view", "action.data.manage",
                "menu.execution.view", "action.execution.run",
                "menu.report.view", "action.report.export"));
        UserRole role = userManagementService.createRole(roleRequest);

        PlatformUserRequest userRequest = new PlatformUserRequest();
        userRequest.setName("Scope User");
        userRequest.setUsername(TEST_USERNAME);
        userRequest.setEmail("scope.user@example.com");
        userRequest.setPassword(TEST_PASSWORD);
        userRequest.setRoleId(role.getId());
        userRequest.setScopeType("applications");
        userRequest.setApplicationIds(Arrays.asList("app_001"));
        userRequest.setStatus("enabled");
        userManagementService.createUser(userRequest);

        authorizedRecordingId = createRecording("app_001", "authorized recording").getId();
        unauthorizedRecordingId = createRecording("app_admin", "unauthorized recording").getId();
        authorizedAiRecordingId = createAiRecording("app_001").getAiTaskId();
        unauthorizedAiRecordingId = createAiRecording("app_admin").getAiTaskId();
        authorizedScenarioId = createScenario("app_001", "authorized scenario").getId();
        unauthorizedScenarioId = createScenario("app_admin", "unauthorized scenario").getId();
        authorizedAuthStateId = createAuthState("app_001", "authorized auth state").getId();
        unauthorizedAuthStateId = createAuthState("app_admin", "unauthorized auth state").getId();
        authorizedExecutionId = createExecution("app_001", "authorized execution").getId();
        unauthorizedExecutionId = createExecution("app_admin", "unauthorized execution").getId();
    }

    @Test
    void filtersApplicationOwnedListsAndOptionsBeforeSelectingDefaults() throws Exception {
        MockHttpSession session = login();

        MvcResult recordingResult = mockMvc.perform(get("/api/recordings").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordings[*].id", hasItem(authorizedRecordingId)))
                .andExpect(jsonPath("$.data.recordings[*].id", not(hasItem(unauthorizedRecordingId))))
                .andExpect(jsonPath("$.data.selectedRecording.appId").value("app_001"))
                .andReturn();
        assertMetricMatchesArraySize(recordingResult, "recordings", 0);
        MvcResult scenarioResult = mockMvc.perform(get("/api/scenarios").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenarios[*].id", hasItem(authorizedScenarioId)))
                .andExpect(jsonPath("$.data.scenarios[*].id", not(hasItem(unauthorizedScenarioId))))
                .andExpect(jsonPath("$.data.availableRecordings[*].appId", not(hasItem("app_admin"))))
                .andExpect(jsonPath("$.data.selectedScenario.appId").value("app_001"))
                .andReturn();
        assertMetricMatchesArraySize(scenarioResult, "scenarios", 0);
        mockMvc.perform(get("/api/auth-states").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(authorizedAuthStateId)))
                .andExpect(jsonPath("$.data[*].id", not(hasItem(unauthorizedAuthStateId))));
        mockMvc.perform(get("/api/execution-tasks").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tasks[*].id", hasItem(authorizedExecutionId)))
                .andExpect(jsonPath("$.data.tasks[*].id", not(hasItem(unauthorizedExecutionId))))
                .andExpect(jsonPath("$.data.appOptions[*].value", hasItem("app_001")))
                .andExpect(jsonPath("$.data.appOptions[*].value", not(hasItem("app_admin"))));
        mockMvc.perform(get("/api/test-applications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].value", hasItem("app_001")))
                .andExpect(jsonPath("$.data[*].value", not(hasItem("app_admin"))));
        MvcResult dataResult = mockMvc.perform(get("/api/data-management").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applications[*].value", not(hasItem("app_admin"))))
                .andReturn();
        assertMetricMatchesArraySize(dataResult, "applications", 0);
    }

    @Test
    void deniesUnauthorizedDetailAndMutationForEachResourceFamily() throws Exception {
        MockHttpSession session = login();

        assertForbidden(get("/api/recordings/" + unauthorizedRecordingId).session(session));
        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/start").session(session).with(csrf()));
        assertForbidden(get("/api/ai-recordings/" + unauthorizedAiRecordingId).session(session));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/scan-elements").session(session).with(csrf()));
        assertForbidden(get("/api/scenarios/" + unauthorizedScenarioId).session(session));
        assertForbidden(post("/api/scenarios/" + unauthorizedScenarioId + "/validate").session(session).with(csrf()));
        assertForbidden(post("/api/auth-states/" + unauthorizedAuthStateId + "/validate").session(session).with(csrf()));
        assertForbidden(get("/api/execution-tasks/" + unauthorizedExecutionId).session(session));
        assertForbidden(post("/api/execution-tasks/" + unauthorizedExecutionId + "/cancel")
                .session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"));

        mockMvc.perform(get("/api/recordings/" + authorizedRecordingId).session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/ai-recordings/" + authorizedAiRecordingId).session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/scenarios/" + authorizedScenarioId).session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/execution-tasks/" + authorizedExecutionId).session(session)).andExpect(status().isOk());
    }

    @Test
    void deniesEveryUnauthorizedIdActionBeforeMutation() throws Exception {
        MockHttpSession session = login();

        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/stop").session(session).with(csrf()));
        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/convert-dsl").session(session).with(csrf()));
        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/confirm-script").session(session).with(csrf()));
        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/replay").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/copy").session(session).with(csrf()));
        assertForbidden(delete("/api/recordings/" + unauthorizedRecordingId).session(session).with(csrf()));
        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/script-assistant/suggest")
                .session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/script-assistant/apply")
                .session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"patchedScript\":\"pass\"}"));

        assertForbidden(get("/api/ai-recordings/" + unauthorizedAiRecordingId + "/elements").session(session));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/generate-test-points")
                .session(session).with(csrf()));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/test-points/review")
                .session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/generate-dsl")
                .session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/dry-run")
                .session(session).with(csrf()));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/script-review")
                .session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/publish")
                .session(session).with(csrf()));

        assertForbidden(put("/api/scenarios/" + unauthorizedScenarioId).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(post("/api/scenarios/" + unauthorizedScenarioId + "/run").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(get("/api/scenarios/" + unauthorizedScenarioId + "/run-logs").session(session));
        assertForbidden(post("/api/scenarios/" + unauthorizedScenarioId + "/copy").session(session).with(csrf()));
        assertForbidden(delete("/api/scenarios/" + unauthorizedScenarioId).session(session).with(csrf()));
        assertForbidden(post("/api/scenarios/" + unauthorizedScenarioId + "/publish").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(get("/api/scenarios/" + unauthorizedScenarioId + "/versions").session(session));

        MockMultipartFile script = new MockMultipartFile("file", "login.py", "text/x-python", new byte[]{1});
        assertForbidden(multipart("/api/auth-states/" + unauthorizedAuthStateId + "/script").file(script)
                .session(session).with(csrf()));
        assertForbidden(post("/api/auth-states/" + unauthorizedAuthStateId + "/capture").session(session).with(csrf()));
        assertForbidden(put("/api/auth-states/" + unauthorizedAuthStateId + "/status").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"disabled\"}"));
        assertForbidden(delete("/api/auth-states/" + unauthorizedAuthStateId).session(session).with(csrf()));

        assertForbidden(post("/api/execution-tasks/" + unauthorizedExecutionId + "/rerun").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(get("/api/execution-tasks/" + unauthorizedExecutionId + "/logs").session(session));
        assertForbidden(put("/api/test-applications/app_admin").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\":\"app_admin\",\"label\":\"admin\"}"));
        assertForbidden(delete("/api/test-applications/app_admin").session(session).with(csrf()));
    }

    @Test
    void deniesUnauthorizedCreatesAndRequiresAllApplicationsForNewApplications() throws Exception {
        MockHttpSession session = login();

        assertForbidden(post("/api/recordings").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(recordingJson("app_admin")));
        assertForbidden(post("/api/ai-recordings").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(aiRecordingJson("app_admin")));
        assertForbidden(post("/api/scenarios").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(scenarioJson("app_admin")));
        assertForbidden(post("/api/auth-states").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(authStateJson("app_admin")));
        assertForbidden(post("/api/execution-tasks").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(executionJson("app_admin")));
        assertForbidden(post("/api/test-applications").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\":\"app_scope_new\",\"label\":\"scope new\"}"));

        mockMvc.perform(post("/api/recordings").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(recordingJson("app_001")))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsExplicitUnauthorizedReportApplicationAndFiltersReportOptions() throws Exception {
        MockHttpSession session = login();

        assertForbidden(get("/api/reports/overview").session(session).param("appId", "app_admin"));
        assertForbidden(post("/api/reports/export").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"format\":\"pdf\",\"appId\":\"app_admin\"}"));
        mockMvc.perform(get("/api/reports/overview").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.filterOptions.appOptions[*].value", not(hasItem("app_admin"))))
                .andExpect(jsonPath("$.data.filterOptions.appOptions[*].value", not(hasItem("app_member"))));
    }

    private void assertForbidden(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request)
            throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ACCESS_DENIED_MESSAGE));
    }

    private void assertMetricMatchesArraySize(MvcResult result, String arrayName, int metricIndex) throws Exception {
        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertEquals(data.path(arrayName).size(), data.path("metrics").path(metricIndex).path("value").asInt());
    }

    private MockHttpSession login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + TEST_USERNAME + "\",\"password\":\"" + TEST_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private RecordingSession createRecording(String appId, String name) {
        CreateRecordingRequest request = new CreateRecordingRequest();
        request.setRecordingMode("manual");
        request.setRecordingName(name);
        request.setAppId(appId);
        request.setEnvId("env_test");
        request.setStartUrl("https://example.test/login");
        return recordingService.createManual(request);
    }

    private AiRecordingTask createAiRecording(String appId) {
        CreateAiRecordingRequest request = new CreateAiRecordingRequest();
        request.setAppId(appId);
        request.setEnvId("env_test");
        request.setBusinessGoal("scope integration test");
        request.setStartUrl("https://example.test/login");
        request.setExecutionMode("review");
        return aiRecordingService.create(request);
    }

    private ScenarioDefinition createScenario(String appId, String name) {
        ScenarioRequest request = new ScenarioRequest();
        request.setName(name);
        request.setAppId(appId);
        request.setEnvId("env_test");
        return scenarioService.create(request);
    }

    private AuthStateProfile createAuthState(String appId, String name) {
        AuthStateProfileRequest request = new AuthStateProfileRequest();
        request.setName(name);
        request.setAppId(appId);
        request.setEnvId("env_test");
        request.setRole("tester");
        request.setLoginUrl("https://example.test/login");
        request.setValidateUrl("https://example.test/home");
        request.setCaptureMode("manual");
        return authStateService.create(request);
    }

    private ExecutionTask createExecution(String appId, String name) {
        ExecutionTaskRequest request = new ExecutionTaskRequest();
        request.setName(name);
        request.setAppId(appId);
        return executionService.create(request);
    }

    private String recordingJson(String appId) {
        return "{\"recordingMode\":\"manual\",\"recordingName\":\"scope create\",\"appId\":\""
                + appId + "\",\"envId\":\"env_test\",\"startUrl\":\"https://example.test/login\"}";
    }

    private String aiRecordingJson(String appId) {
        return "{\"appId\":\"" + appId + "\",\"envId\":\"env_test\",\"businessGoal\":\"scope create\","
                + "\"startUrl\":\"https://example.test/login\",\"executionMode\":\"review\"}";
    }

    private String scenarioJson(String appId) {
        return "{\"name\":\"scope create\",\"appId\":\"" + appId + "\",\"envId\":\"env_test\"}";
    }

    private String authStateJson(String appId) {
        return "{\"name\":\"scope create\",\"appId\":\"" + appId + "\",\"envId\":\"env_test\","
                + "\"role\":\"tester\",\"loginUrl\":\"https://example.test/login\","
                + "\"validateUrl\":\"https://example.test/home\",\"captureMode\":\"manual\"}";
    }

    private String executionJson(String appId) {
        return "{\"name\":\"scope create\",\"appId\":\"" + appId + "\"}";
    }
}
