package com.aitestpilot.workbench.usermanagement;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.aitestpilot.workbench.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = AiTestPilotWorkbenchApplication.class,
        properties = "aitestpilot.user-management.persistence.enabled=false")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class UserManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserManagementService userManagementService;

    @Test
    void summarySeedsPresetRolesPermissionsAndUsersWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/user-management"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tabs", hasSize(3)))
                .andExpect(jsonPath("$.data.metrics", hasSize(4)))
                .andExpect(jsonPath("$.data.users", hasSize(4)))
                .andExpect(jsonPath("$.data.roles", hasSize(4)))
                .andExpect(jsonPath("$.data.roles[0].id").value("role_system_admin"))
                .andExpect(jsonPath("$.data.permissions[*].key", hasItem("action.users.manage")))
                .andExpect(jsonPath("$.data.users[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.data.users[0].password").doesNotExist());
    }

    @Test
    void userRoleScopeStatusPasswordAndAuditLifecycleIsManagedSafely() throws Exception {
        String roleResponse = mockMvc.perform(post("/api/platform-roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"自动化负责人\",\"description\":\"维护录制和执行\",\"permissionKeys\":[\"menu.recording.view\",\"action.recording.manage\"],\"dataScope\":\"applications\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("role_")))
                .andExpect(jsonPath("$.data.preset").value(false))
                .andReturn().getResponse().getContentAsString();
        String roleId = roleResponse.replaceAll(".*?\\\"data\\\":\\{\\\"id\\\":\\\"([^\\\"]+)\\\".*", "$1");

        String userBody = "{\"name\":\"李测试\",\"username\":\"li.qa\",\"email\":\"li.qa@example.com\","
                + "\"phone\":\"13800138000\",\"password\":\"Strong123!\",\"roleId\":\"" + roleId + "\","
                + "\"scopeType\":\"applications\",\"applicationIds\":[\"app_001\",\"app_member\"],"
                + "\"status\":\"enabled\",\"mustChangePassword\":false}";
        String userResponse = mockMvc.perform(post("/api/platform-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("user_")))
                .andExpect(jsonPath("$.data.roleId").value(roleId))
                .andExpect(jsonPath("$.data.applicationIds", hasSize(2)))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String userId = userResponse.replaceAll(".*?\\\"data\\\":\\{\\\"id\\\":\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(post("/api/platform-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("username already exists"));

        mockMvc.perform(post("/api/platform-users/" + userId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"disabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("disabled"));

        mockMvc.perform(post("/api/platform-users/" + userId + "/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.temporaryPassword").isNotEmpty())
                .andExpect(jsonPath("$.data.mustChangePassword").value(true))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        mockMvc.perform(delete("/api/platform-roles/" + roleId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("role is assigned to users"));

        mockMvc.perform(put("/api/platform-users/" + userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"李测试\",\"username\":\"li.qa\",\"email\":\"li.qa@example.com\","
                                + "\"roleId\":\"role_test_engineer\",\"scopeType\":\"applications\","
                                + "\"applicationIds\":[\"app_001\"],\"status\":\"enabled\",\"mustChangePassword\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleName").value("测试工程师"));

        mockMvc.perform(delete("/api/platform-roles/" + roleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(delete("/api/platform-roles/role_system_admin"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("preset role cannot be deleted"));

        mockMvc.perform(delete("/api/platform-users/user_admin"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("the last enabled system administrator cannot be deleted"));

        mockMvc.perform(delete("/api/platform-users/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(get("/api/user-management/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].action", hasItem("user_created")))
                .andExpect(jsonPath("$.data[*].action", hasItem("password_reset")))
                .andExpect(jsonPath("$.data[*].action", hasItem("user_deleted")))
                .andExpect(jsonPath("$.data[*].detail", not(hasItem("Strong123!"))));
    }

    @Test
    void presetRoleAllowsPermissionEditingButKeepsItsIdentityProtected() throws Exception {
        mockMvc.perform(put("/api/platform-roles/role_qa_lead")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"QA 负责人\",\"description\":\"测试资产、执行和报告管理\","
                                + "\"permissionKeys\":[\"menu.dashboard.view\",\"menu.report.view\",\"action.report.export\"],"
                                + "\"dataScope\":\"all\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.preset").value(true))
                .andExpect(jsonPath("$.data.permissionKeys", hasSize(3)))
                .andExpect(jsonPath("$.data.permissionKeys", hasItem("action.report.export")));

        mockMvc.perform(put("/api/platform-roles/role_qa_lead")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"已修改的预置角色\",\"description\":\"测试资产、执行和报告管理\","
                                + "\"permissionKeys\":[\"menu.dashboard.view\"],\"dataScope\":\"all\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("preset role identity cannot be changed"));
    }

    @Test
    void userManagementAuditUsesAuthenticatedOperatorName() throws Exception {
        UserManagementStore.StoredUser operator = userManagementService.findStoredUserByUsername("admin");
        AuthenticatedUser principal = AuthenticatedUser.from(operator,
                userManagementService.roleById(operator.getRoleId()));
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());

        mockMvc.perform(post("/api/platform-roles")
                        .with(SecurityMockMvcRequestPostProcessors.authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"审计操作角色\",\"description\":\"验证操作人\","
                                + "\"permissionKeys\":[\"menu.report.view\"],\"dataScope\":\"all\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/user-management/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].action").value("role_created"))
                .andExpect(jsonPath("$.data[0].operator").value("系统管理员"));
    }
}
