package com.aitestpilot.workbench.security;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.aitestpilot.workbench.usermanagement.UserManagementStore;
import com.aitestpilot.workbench.usermanagement.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = AiTestPilotWorkbenchApplication.class,
        properties = {
                "aitestpilot.security.enabled=true",
                "aitestpilot.user-management.persistence.enabled=false"
        })
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthenticationService authenticationService;

    @BeforeEach
    void keepSyntheticPlatformPrincipalDuringRouteAuthorizationTests() {
        when(authenticationService.refresh(anyString())).thenAnswer(invocation -> {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            return principal instanceof AuthenticatedUser ? (AuthenticatedUser) principal : null;
        });
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.dashboard.view")
    void dashboardReaderCanReadWorkbench() throws Exception {
        mockMvc.perform(get("/api/workbench/summary"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.recording.view")
    void recordingReaderCanListButCannotManageManualOrAiRecordings() throws Exception {
        mockMvc.perform(get("/api/recordings"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/recordings").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/ai-recordings").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "action.recording.manage")
    void recordingWriteAuthorityAloneDoesNotGrantMenuRead() throws Exception {
        mockMvc.perform(get("/api/recordings"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.scenario.view")
    void scenarioReaderCanReadButCannotRun() throws Exception {
        mockMvc.perform(get("/api/scenarios"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/scenarios/scenario_demo/run").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "action.scenario.manage")
    void scenarioManagementAuthorityDoesNotGrantRunAuthority() throws Exception {
        mockMvc.perform(post("/api/scenarios/scenario_demo/run").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.data.view")
    void dataReaderCanReadButCannotManageData() throws Exception {
        mockMvc.perform(get("/api/data-management"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/test-applications").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.execution.view")
    void executionReaderCanReadButCannotRunTasks() throws Exception {
        mockMvc.perform(get("/api/execution-tasks"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/execution-tasks").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.report.view")
    void reportReaderCanReadButCannotExport() throws Exception {
        mockMvc.perform(get("/api/reports/overview"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/reports/export").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.users.view")
    void userReaderCanReadButCannotManageUsers() throws Exception {
        mockMvc.perform(get("/api/platform-users"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/platform-users").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.recording.view")
    void recordingReaderCanReadMaskedAiProviderButCannotUpdateIt() throws Exception {
        mockMvc.perform(get("/api/settings/ai-provider"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/settings/ai-provider").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.settings.view")
    void settingsReaderCanReadAiProviderButCannotUpdateIt() throws Exception {
        mockMvc.perform(get("/api/settings/ai-provider"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/settings/ai-provider").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.recording.view")
    void dslApiUsesRecordingPermissions() throws Exception {
        mockMvc.perform(get("/api/dsl-scripts"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/dsl-scripts").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.scenario.view")
    void assertionApiUsesScenarioPermissions() throws Exception {
        mockMvc.perform(get("/api/assertions"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/assertions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockPlatformUser(authorities = "menu.execution.view")
    void healingApiUsesExecutionPermissions() throws Exception {
        mockMvc.perform(get("/api/healing-records"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/healing-records/healing_demo/apply").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void artifactAndUnmatchedApiRequireAuthentication() throws Exception {
        mockMvc.perform(get("/artifacts/videos/missing.webm"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/not-mapped"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void headRequestsRequireTheSameMenuAuthorityAsGet() throws Exception {
        assertHeadRequiresMenuAuthority("/api/workbench/summary", "menu.dashboard.view", "action.recording.manage");
        assertHeadRequiresMenuAuthority("/api/recordings", "menu.recording.view", "action.recording.manage");
        assertHeadRequiresMenuAuthority("/api/dsl-scripts", "menu.recording.view", "action.recording.manage");
        assertHeadRequiresMenuAuthority("/api/scenarios", "menu.scenario.view", "action.scenario.manage");
        assertHeadRequiresMenuAuthority("/api/assertions", "menu.scenario.view", "action.scenario.manage");
        assertHeadRequiresMenuAuthority("/api/data-management", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/test-applications", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/execution-environments", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/test-accounts", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/environments/env_test/variables", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/datasets", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/mock-rules", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/auth-states", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/script-variables", "menu.data.view", "action.data.manage");
        assertHeadRequiresMenuAuthority("/api/execution-tasks", "menu.execution.view", "action.execution.run");
        assertHeadRequiresMenuAuthority("/api/healing-records", "menu.execution.view", "action.execution.run");
        assertHeadRequiresMenuAuthority("/api/reports/overview", "menu.report.view", "action.report.export");
        assertHeadRequiresMenuAuthority("/api/platform-users", "menu.users.view", "action.users.manage");
        assertHeadRequiresMenuAuthority("/api/settings/ai-provider", "menu.settings.view", "action.settings.manage");
    }

    @Test
    void actionAuthoritiesReachSafeFailuresWithoutMutatingData() throws Exception {
        assertSafeActionFailure(post("/api/recordings"), "action.recording.manage", "not-json");
        assertSafeActionFailure(post("/api/scenarios"), "action.scenario.manage", "not-json");
        assertSafeActionFailure(post("/api/test-applications"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/execution-tasks"), "action.execution.run", "not-json");
        assertSafeActionFailure(post("/api/reports/export"), "action.report.export", "not-json");
        assertSafeActionFailure(post("/api/platform-users"), "action.users.manage", "not-json");
        assertSafeActionFailure(put("/api/settings/ai-provider"), "action.settings.manage", "not-json");
    }

    @Test
    void dataActionAuthorityCoversEveryConsolidatedDataSubfamily() throws Exception {
        assertSafeActionFailure(post("/api/test-applications"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/execution-environments"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/test-accounts"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/environments/env_test/variables"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/datasets"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/mock-rules"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/auth-states"), "action.data.manage", "not-json");
        assertSafeActionFailure(post("/api/script-variables"), "action.data.manage", "not-json");
    }

    @Test
    void dataMenuReaderCannotWriteAnyConsolidatedDataSubfamily() throws Exception {
        assertDataMenuReaderCannotWrite("/api/test-applications");
        assertDataMenuReaderCannotWrite("/api/execution-environments");
        assertDataMenuReaderCannotWrite("/api/test-accounts");
        assertDataMenuReaderCannotWrite("/api/environments/env_test/variables");
        assertDataMenuReaderCannotWrite("/api/datasets");
        assertDataMenuReaderCannotWrite("/api/mock-rules");
        assertDataMenuReaderCannotWrite("/api/auth-states");
        assertDataMenuReaderCannotWrite("/api/script-variables");
    }

    private void assertHeadRequiresMenuAuthority(String path, String menuAuthority, String nonMenuAuthority)
            throws Exception {
        mockMvc.perform(head(path).with(platformUser(nonMenuAuthority)))
                .andExpect(status().isForbidden());
        mockMvc.perform(head(path).with(platformUser(menuAuthority)))
                .andExpect(status().isOk());
    }

    private void assertSafeActionFailure(MockHttpServletRequestBuilder request, String authority, String body)
            throws Exception {
        mockMvc.perform(request.with(platformUser(authority))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(result -> {
                    int responseStatus = result.getResponse().getStatus();
                    assertTrue(responseStatus == HttpStatus.BAD_REQUEST.value()
                                    || responseStatus == HttpStatus.NOT_FOUND.value()
                                    || responseStatus == HttpStatus.CONFLICT.value(),
                            "Action authority must reach a safe validation or not-found failure");
                });
    }

    private void assertDataMenuReaderCannotWrite(String path) throws Exception {
        mockMvc.perform(post(path).with(platformUser("menu.data.view"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not-json"))
                .andExpect(result -> assertTrue(result.getResponse().getStatus() == HttpStatus.FORBIDDEN.value(),
                        "Data write route must reject menu.data.view: " + path));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor platformUser(String... authorities) {
        AuthenticatedUser principal = principal(authorities);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, "n/a", principal.getAuthorities()));
    }

    private static AuthenticatedUser principal(String... authorities) {
        UserManagementStore.StoredUser user = new UserManagementStore.StoredUser();
        user.setId("user_security_test");
        user.setName("Security Test");
        user.setUsername("security_test");
        user.setRoleId("role_security_test");
        user.setScopeType("all");
        user.setApplicationIds(Collections.<String>emptyList());

        UserRole role = new UserRole();
        role.setId("role_security_test");
        role.setName("Security Test Role");
        role.setDataScope("all");
        role.setPermissionKeys(Arrays.asList(authorities));
        return AuthenticatedUser.from(user, role);
    }

    @Retention(RetentionPolicy.RUNTIME)
    @WithSecurityContext(factory = WithMockPlatformUserFactory.class)
    private @interface WithMockPlatformUser {
        String[] authorities();
    }

    public static class WithMockPlatformUserFactory implements WithSecurityContextFactory<WithMockPlatformUser> {
        @Override
        public SecurityContext createSecurityContext(WithMockPlatformUser annotation) {
            AuthenticatedUser principal = principal(annotation.authorities());
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(new UsernamePasswordAuthenticationToken(
                    principal, "n/a", principal.getAuthorities()));
            return context;
        }
    }
}
