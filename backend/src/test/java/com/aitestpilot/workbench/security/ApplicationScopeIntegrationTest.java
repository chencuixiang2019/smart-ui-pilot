package com.aitestpilot.workbench.security;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.aitestpilot.workbench.authstate.AuthStateProfile;
import com.aitestpilot.workbench.authstate.AuthStateProfileRequest;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.aitestpilot.workbench.authstate.AuthStateStatusRequest;
import com.aitestpilot.workbench.data.DataManagementService;
import com.aitestpilot.workbench.data.TestApplication;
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
import java.io.File;
import java.nio.file.Files;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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
    private static final String CURRENT_APPLICATION_SCOPE = "\u5f53\u524d\u5e94\u7528\u8303\u56f4";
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
    @Autowired private DataManagementService dataManagementService;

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
                "menu.dashboard.view",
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
        userRequest.setApplicationIds(Arrays.asList("app_001", "app_member"));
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
                .andExpect(jsonPath("$.data.filterOptions.appOptions[*].value", hasItem("app_member")));
    }

    @Test
    void aggregatesReportsAcrossOnlyTheAuthorizedApplicationSet() throws Exception {
        MockHttpSession session = login();

        mockMvc.perform(get("/api/reports/overview").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTasks").value(16))
                .andExpect(jsonPath("$.data.totalCases").value(216))
                .andExpect(jsonPath("$.data.passRate").value(89.35));
        mockMvc.perform(get("/api/reports/overview").session(session).param("appId", "all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTasks").value(16))
                .andExpect(jsonPath("$.data.totalCases").value(216));
        mockMvc.perform(get("/api/reports/overview").session(session).param("appId", "app_001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTasks").value(8))
                .andExpect(jsonPath("$.data.totalCases").value(100));
        mockMvc.perform(get("/api/reports/trends").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.points[0].total").value(24))
                .andExpect(jsonPath("$.data.points[0].passed").value(21));
        mockMvc.perform(get("/api/reports/failures").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalFailures").value(23))
                .andExpect(jsonPath("$.data.items", hasSize(2)));
    }

    @Test
    void doesNotLeakGlobalReportMetricDetails() throws Exception {
        MockHttpSession session = login();

        mockMvc.perform(get("/api/reports/overview").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.metrics[0].detail").value(CURRENT_APPLICATION_SCOPE))
                .andExpect(jsonPath("$.data.metrics[1].detail").value(CURRENT_APPLICATION_SCOPE))
                .andExpect(jsonPath("$.data.metrics[2].detail").value(CURRENT_APPLICATION_SCOPE))
                .andExpect(jsonPath("$.data.metrics[3].detail").value(CURRENT_APPLICATION_SCOPE))
                .andExpect(jsonPath("$.data.metrics[4].detail").value(CURRENT_APPLICATION_SCOPE));
    }

    @Test
    void validatesReportScopeBeforeAllocatingAnExportId() throws Exception {
        MockHttpSession session = login();
        String firstId = objectMapper.readTree(mockMvc.perform(post("/api/reports/export").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"format\":\"pdf\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .path("data").path("exportId").asText();

        assertForbidden(post("/api/reports/export").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"format\":\"pdf\",\"appId\":\"app_admin\"}"));

        String secondId = objectMapper.readTree(mockMvc.perform(post("/api/reports/export").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"format\":\"pdf\",\"appId\":\"all\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .path("data").path("exportId").asText();
        assertEquals(exportSequence(firstId) + 1, exportSequence(secondId));
    }

    @Test
    void rejectsBlankAndAllReportsForANonPlatformPrincipal() throws Exception {
        UsernamePasswordAuthenticationToken principal = new UsernamePasswordAuthenticationToken(
                "legacy-principal", null, Arrays.asList(
                new SimpleGrantedAuthority("menu.report.view"),
                new SimpleGrantedAuthority("action.report.export")));

        assertForbidden(get("/api/reports/overview").with(authentication(principal)));
        assertForbidden(get("/api/reports/overview").param("appId", "all").with(authentication(principal)));
        assertForbidden(post("/api/reports/export").with(authentication(principal)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"format\":\"pdf\"}"));
    }

    @Test
    void returnsOnlyScopedWorkbenchValuesAndOwnedQueueEntries() throws Exception {
        MockHttpSession session = login();
        int recordingCount = countAuthorizedRecordings();
        int validDslCount = countAuthorizedValidDsl();
        int scenarioCount = countAuthorizedScenarios();
        List<ExecutionTask> authorizedExecutions = authorizedExecutions();
        int failedExecutions = 0;
        for (ExecutionTask task : authorizedExecutions) {
            if ("failed".equals(task.getStatus())) failedExecutions++;
        }

        mockMvc.perform(get("/api/workbench/summary").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.metrics[0].value").value(String.valueOf(recordingCount)))
                .andExpect(jsonPath("$.data.metrics[1].value").value(String.valueOf(validDslCount)))
                .andExpect(jsonPath("$.data.metrics[2].value").value(String.valueOf(scenarioCount)))
                .andExpect(jsonPath("$.data.metrics[3].value").value(String.valueOf(failedExecutions)))
                .andExpect(jsonPath("$.data.executionQueue", hasSize(authorizedExecutions.size())))
                .andExpect(jsonPath("$.data.executionQueue[*].appId", not(hasItem("app_admin"))))
                .andExpect(jsonPath("$.data.executionQueue[*].appId", not(hasItem("app_shop"))))
                .andExpect(jsonPath("$.data.qualityRisk.failureTop5", hasSize(0)))
                .andExpect(jsonPath("$.data.qualityRisk.pendingReview").value(0));
    }

    @Test
    void doesNotLeakGlobalWorkbenchMetricDetails() throws Exception {
        MockHttpSession session = login();
        int aiRecordingCount = countAuthorizedAiRecordings();

        mockMvc.perform(get("/api/workbench/summary").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.metrics[0].detail").value(
                        "\u542b " + aiRecordingCount + " \u6761 AI \u5f55\u5236"))
                .andExpect(jsonPath("$.data.metrics[1].detail").value(CURRENT_APPLICATION_SCOPE))
                .andExpect(jsonPath("$.data.metrics[2].detail").value(CURRENT_APPLICATION_SCOPE))
                .andExpect(jsonPath("$.data.metrics[3].detail").value(CURRENT_APPLICATION_SCOPE))
                .andExpect(jsonPath("$.data.metrics[4].detail").value(CURRENT_APPLICATION_SCOPE));
    }

    @Test
    void returnsOnlyScopedNavigationCounts() throws Exception {
        MockHttpSession session = login();
        int recordingCount = countAuthorizedRecordings();
        int validDslCount = countAuthorizedValidDsl();
        int scenarioCount = countAuthorizedScenarios();
        List<ExecutionTask> authorizedExecutions = authorizedExecutions();
        int failedExecutions = 0;
        for (ExecutionTask task : authorizedExecutions) {
            if ("failed".equals(task.getStatus())) failedExecutions++;
        }

        MvcResult result = mockMvc.perform(get("/api/workbench/summary").session(session))
                .andExpect(status().isOk())
                .andReturn();
        assertScopedNavigationCounts(result, recordingCount, validDslCount, scenarioCount,
                authorizedExecutions.size(), failedExecutions);
    }

    @Test
    void allowsAuthorizedMutationPathsForEveryApplicationResourceFamily() throws Exception {
        MockHttpSession session = login();
        RecordingSession recording = createRecording("app_001", "authorized copy source");
        AiRecordingTask aiRecording = createAiRecording("app_001");
        ScenarioDefinition scenario = createScenario("app_001", "authorized scenario update source");
        AuthStateProfile authState = createAuthState("app_001", "authorized status update source");
        ExecutionTask execution = createExecution("app_001", "authorized cancel source");

        mockMvc.perform(post("/api/recordings/" + recording.getId() + "/copy").session(session).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.appId").value("app_001"));
        mockMvc.perform(post("/api/ai-recordings/" + aiRecording.getAiTaskId() + "/scan-elements")
                        .session(session).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("elements_scanned"));
        mockMvc.perform(put("/api/scenarios/" + scenario.getId()).session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"authorized scenario updated\",\"appId\":\"app_001\",\"envId\":\"env_test\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("authorized scenario updated"));
        mockMvc.perform(put("/api/auth-states/" + authState.getId() + "/status").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"disabled\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("disabled"));
        mockMvc.perform(post("/api/execution-tasks/" + execution.getId() + "/cancel").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("canceled"));
        mockMvc.perform(put("/api/test-applications/app_member").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"app_member\",\"label\":\"member authorized update\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.value").value("app_member"));
    }

    @Test
    void rejectsApplicationIdTransferAndLeavesTheApplicationUnchanged() throws Exception {
        MockHttpSession session = login();
        TestApplication before = application("app_member");

        assertForbidden(put("/api/test-applications/app_member").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\":\"app_transferred\",\"label\":\"transferred\"}"));

        TestApplication after = application("app_member");
        assertEquals(before.getValue(), after.getValue());
        assertEquals(before.getLabel(), after.getLabel());
    }

    @Test
    void leavesEveryUnauthorizedResourceUnchanged() throws Exception {
        MockHttpSession session = login();
        int recordingsBefore = recordingService.getCenterSummary().getRecordings().size();
        String aiStatusBefore = aiRecordingService.get(unauthorizedAiRecordingId).getStatus();
        String scenarioNameBefore = scenarioService.get(unauthorizedScenarioId).getName();
        String executionStatusBefore = executionService.get(unauthorizedExecutionId).getStatus();
        TestApplication applicationBefore = application("app_admin");

        assertForbidden(post("/api/recordings/" + unauthorizedRecordingId + "/copy").session(session).with(csrf()));
        assertForbidden(post("/api/ai-recordings/" + unauthorizedAiRecordingId + "/scan-elements")
                .session(session).with(csrf()));
        assertForbidden(put("/api/scenarios/" + unauthorizedScenarioId).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"must not change\",\"appId\":\"app_admin\",\"envId\":\"env_test\"}"));
        assertForbidden(post("/api/execution-tasks/" + unauthorizedExecutionId + "/cancel")
                .session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"));
        assertForbidden(put("/api/test-applications/app_admin").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\":\"app_admin\",\"label\":\"must not change\"}"));

        assertEquals(recordingsBefore, recordingService.getCenterSummary().getRecordings().size());
        assertEquals(aiStatusBefore, aiRecordingService.get(unauthorizedAiRecordingId).getStatus());
        assertEquals(scenarioNameBefore, scenarioService.get(unauthorizedScenarioId).getName());
        assertEquals(executionStatusBefore, executionService.get(unauthorizedExecutionId).getStatus());
        assertEquals(applicationBefore.getLabel(), application("app_admin").getLabel());
    }

    @Test
    void checksAuthStateOwnershipWithoutRefreshingOrMutatingUnauthorizedProfiles() throws Exception {
        MockHttpSession session = login();
        String captureId = createPreparedUnauthorizedAuthState("capture");
        String validateId = createPreparedUnauthorizedAuthState("validate");
        String statusId = createPreparedUnauthorizedAuthState("status");
        String deleteId = createPreparedUnauthorizedAuthState("delete");

        assertForbidden(post("/api/auth-states/" + captureId + "/capture").session(session).with(csrf()));
        assertForbidden(post("/api/auth-states/" + validateId + "/validate").session(session).with(csrf()));
        assertForbidden(put("/api/auth-states/" + statusId + "/status").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"disabled\"}"));
        assertForbidden(delete("/api/auth-states/" + deleteId).session(session).with(csrf()));

        writeValidState(captureId);
        writeValidState(validateId);
        writeValidState(statusId);
        writeValidState(deleteId);
        List<AuthStateProfile> profiles = authStateService.list();
        assertAuthStateStillValid(profiles, captureId);
        assertAuthStateStillValid(profiles, validateId);
        assertAuthStateStillValid(profiles, statusId);
        assertAuthStateStillValid(profiles, deleteId);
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

    private int exportSequence(String exportId) {
        return Integer.parseInt(exportId.substring(exportId.lastIndexOf('_') + 1));
    }

    private int countAuthorizedRecordings() {
        int count = 0;
        for (RecordingSession recording : recordingService.getCenterSummary().getRecordings()) {
            if (isAuthorized(recording.getAppId())) count++;
        }
        return count;
    }

    private int countAuthorizedAiRecordings() {
        int count = 0;
        for (RecordingSession recording : recordingService.getCenterSummary().getRecordings()) {
            if (isAuthorized(recording.getAppId()) && "ai".equals(recording.getRecordingMode())) count++;
        }
        return count;
    }

    private int countAuthorizedValidDsl() {
        int count = 0;
        for (RecordingSession recording : recordingService.getCenterSummary().getRecordings()) {
            if (!isAuthorized(recording.getAppId())) continue;
            if ("converted".equals(recording.getStatus()) || !isBlank(recording.getDslScriptId())) count++;
        }
        return count;
    }

    private void assertScopedNavigationCounts(MvcResult result, int recordingCount, int validDslCount,
                                              int scenarioCount, int executionCount, int failedExecutionCount)
            throws Exception {
        JsonNode navItems = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("navItems");
        for (JsonNode item : navItems) {
            String key = item.path("key").asText();
            int expected = 0;
            if ("recording".equals(key)) expected = recordingCount;
            else if ("dsl".equals(key)) expected = validDslCount;
            else if ("scenario".equals(key)) expected = scenarioCount;
            else if ("execution".equals(key)) expected = executionCount;
            else if ("healing".equals(key)) expected = failedExecutionCount;
            assertEquals(expected, item.path("count").asInt(), "Scoped navigation count leaked for " + key);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private int countAuthorizedScenarios() {
        int count = 0;
        for (ScenarioDefinition scenario : scenarioService.summary().getScenarios()) {
            if (isAuthorized(scenario.getAppId())) count++;
        }
        return count;
    }

    private List<ExecutionTask> authorizedExecutions() {
        java.util.ArrayList<ExecutionTask> result = new java.util.ArrayList<ExecutionTask>();
        for (ExecutionTask task : executionService.tasks()) {
            if (isAuthorized(task.getAppId())) result.add(task);
        }
        return result;
    }

    private boolean isAuthorized(String appId) {
        return "app_001".equals(appId) || "app_member".equals(appId);
    }

    private TestApplication application(String id) {
        for (TestApplication application : dataManagementService.applications()) {
            if (id.equals(application.getId())) return application;
        }
        throw new AssertionError("Application not found: " + id);
    }

    private String createPreparedUnauthorizedAuthState(String suffix) throws Exception {
        AuthStateProfile profile = createAuthState("app_admin", "unauthorized auth state " + suffix);
        writeValidState(profile.getId());
        AuthStateStatusRequest request = new AuthStateStatusRequest();
        request.setStatus("enabled");
        assertEquals("valid", authStateService.updateStatus(profile.getId(), request).getStatus());
        assertTrue(Files.deleteIfExists(authStateService.stateFile(profile.getId()).toPath()));
        return profile.getId();
    }

    private void assertAuthStateStillValid(List<AuthStateProfile> profiles, String id) {
        AuthStateProfile profile = null;
        for (AuthStateProfile candidate : profiles) {
            if (id.equals(candidate.getId())) profile = candidate;
        }
        assertTrue(profile != null);
        assertEquals("valid", profile.getStatus());
    }

    private void writeValidState(String id) throws Exception {
        File stateFile = authStateService.stateFile(id);
        objectMapper.writeValue(stateFile, objectMapper.readTree(
                "{\"cookies\":[{\"name\":\"sid\",\"value\":\"1\",\"domain\":\"example.test\",\"path\":\"/\"}],\"origins\":[]}"));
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
