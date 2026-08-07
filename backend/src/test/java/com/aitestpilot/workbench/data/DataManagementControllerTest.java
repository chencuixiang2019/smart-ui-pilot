package com.aitestpilot.workbench.data;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class DataManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void applicationDeleteAllowsTheActiveViteDevelopmentPort() throws Exception {
        String applicationResponse = mockMvc.perform(post("/api/test-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"app_cors_test\",\"label\":\"CORS Test\",\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String applicationId = applicationResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(delete("/api/test-applications/" + applicationId)
                        .header("Origin", "http://127.0.0.1:5175"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5175"))
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void applicationAndEnvironmentCanBeEditedAndDeleted() throws Exception {
        String applicationResponse = mockMvc.perform(post("/api/test-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"app_portal\",\"label\":\"Portal\",\"owner\":\"QA\",\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.value").value("app_portal"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String applicationId = applicationResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(put("/api/test-applications/" + applicationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"app_portal_new\",\"label\":\"Portal New\",\"owner\":\"QA Owner\",\"description\":\"smoke app\",\"status\":\"disabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(applicationId))
                .andExpect(jsonPath("$.data.value").value("app_portal_new"))
                .andExpect(jsonPath("$.data.label").value("Portal New"))
                .andExpect(jsonPath("$.data.status").value("disabled"))
                .andExpect(jsonPath("$.data.statusTone").value("bad"));

        mockMvc.perform(delete("/api/test-applications/" + applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(get("/api/test-applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)));

        String environmentResponse = mockMvc.perform(post("/api/execution-environments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"env_preview\",\"label\":\"preview\",\"baseUrl\":\"https://preview.shop.com\",\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.value").value("env_preview"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String environmentId = environmentResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(put("/api/execution-environments/" + environmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"env_preview_new\",\"label\":\"preview-new\",\"baseUrl\":\"https://preview-new.shop.com\",\"description\":\"preview env\",\"status\":\"disabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(environmentId))
                .andExpect(jsonPath("$.data.value").value("env_preview_new"))
                .andExpect(jsonPath("$.data.baseUrl").value("https://preview-new.shop.com"))
                .andExpect(jsonPath("$.data.status").value("disabled"))
                .andExpect(jsonPath("$.data.statusTone").value("bad"));

        mockMvc.perform(delete("/api/execution-environments/" + environmentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(get("/api/execution-environments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)));
    }

    @Test
    void dataManagementEndpointFlowMatchesDetailedDesign() throws Exception {
        mockMvc.perform(get("/api/data-management"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tabs", hasSize(8)))
                .andExpect(jsonPath("$.data.metrics", hasSize(7)))
                .andExpect(jsonPath("$.data.applications", hasSize(3)))
                .andExpect(jsonPath("$.data.applications[0].value").value("app_001"))
                .andExpect(jsonPath("$.data.executionEnvironments", hasSize(3)))
                .andExpect(jsonPath("$.data.executionEnvironments[0].value").value("env_test"))
                .andExpect(jsonPath("$.data.accounts", hasSize(5)))
                .andExpect(jsonPath("$.data.accounts[0].passwordMasked").value("******"))
                .andExpect(jsonPath("$.data.environmentVariables", hasSize(4)))
                .andExpect(jsonPath("$.data.datasets", hasSize(3)))
                .andExpect(jsonPath("$.data.mockRules", hasSize(2)))
                .andExpect(jsonPath("$.data.aiGenerationPresets[0].targetDatasetId").value("ds_login"));

        mockMvc.perform(post("/api/test-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"app_crm\",\"label\":\"CRM 系统\",\"owner\":\"QA Lead\",\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("app_")))
                .andExpect(jsonPath("$.data.value").value("app_crm"))
                .andExpect(jsonPath("$.data.label").value("CRM 系统"));

        mockMvc.perform(get("/api/test-applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(4)))
                .andExpect(jsonPath("$.data[0].value").value("app_crm"));

        mockMvc.perform(post("/api/execution-environments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"env_uat\",\"label\":\"uat\",\"baseUrl\":\"https://uat.shop.com\",\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("env_")))
                .andExpect(jsonPath("$.data.value").value("env_uat"))
                .andExpect(jsonPath("$.data.baseUrl").value("https://uat.shop.com"));

        mockMvc.perform(get("/api/execution-environments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(4)))
                .andExpect(jsonPath("$.data[0].value").value("env_uat"));

        String accountResponse = mockMvc.perform(post("/api/test-accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"buyer99\",\"password\":\"Strong123!\",\"role\":\"普通用户\",\"tags\":\"buyer,smoke\",\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("acc_")))
                .andExpect(jsonPath("$.data.username").value("buyer99"))
                .andExpect(jsonPath("$.data.passwordMasked").value("******"))
                .andExpect(jsonPath("$.data.encrypted").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String accountId = accountResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/test-accounts/" + accountId + "/reveal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"排查登录失败\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.secretValue").value("Strong123!"))
                .andExpect(jsonPath("$.data.auditLogId").value(startsWith("audit_")))
                .andExpect(jsonPath("$.data.visibleUntil").value(containsString(":")));

        mockMvc.perform(get("/api/environments/env_test/variables"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(4)))
                .andExpect(jsonPath("$.data[0].key").value("baseUrl"));

        String variableResponse = mockMvc.perform(post("/api/environments/env_test/variables")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"key\":\"checkoutTimeout\",\"value\":\"45000\",\"type\":\"number\",\"secret\":false,\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("var_")))
                .andExpect(jsonPath("$.data.key").value("checkoutTimeout"))
                .andExpect(jsonPath("$.data.value").value("45000"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String variableId = variableResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/environments/env_test/variables/" + variableId + "/reveal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"执行前确认变量\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.secretValue").value("45000"))
                .andExpect(jsonPath("$.data.auditLogId").value(startsWith("audit_")));

        String datasetResponse = mockMvc.perform(post("/api/datasets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"couponData\",\"type\":\"优惠券数据\",\"owner\":\"QA Lead\",\"status\":\"draft\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("ds_")))
                .andExpect(jsonPath("$.data.name").value("couponData"))
                .andExpect(jsonPath("$.data.recordCount").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String datasetId = datasetResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/datasets/" + datasetId + "/records/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceType\":\"csv\",\"records\":[{\"username\":\"buyer01\",\"role\":\"buyer\"},{\"username\":\"vip01\",\"role\":\"vip\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordCount").value(2))
                .andExpect(jsonPath("$.data.importStatus").value("imported"));

        mockMvc.perform(post("/api/datasets/" + datasetId + "/ai-generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessObject\":\"电商用户账号\",\"generateCount\":5,\"dataType\":\"normal_boundary\",\"fieldDescription\":\"username/password/role\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.generatedCount").value(5))
                .andExpect(jsonPath("$.data.recordCount").value(7))
                .andExpect(jsonPath("$.data.aiStatus").value("generated"));

        mockMvc.perform(post("/api/mock-rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"POST\",\"path\":\"/api/coupon/apply\",\"matchRule\":\"coupon=VIP\",\"responseCode\":200,\"responseBody\":\"{\\\"success\\\":true}\",\"delayMs\":80,\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("mock_")))
                .andExpect(jsonPath("$.data.path").value("/api/coupon/apply"))
                .andExpect(jsonPath("$.data.delayMs").value(80));

        mockMvc.perform(get("/api/data-management/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].action").value("secret_reveal"));
    }
}
