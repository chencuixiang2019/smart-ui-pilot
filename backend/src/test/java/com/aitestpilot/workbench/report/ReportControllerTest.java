package com.aitestpilot.workbench.report;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void reportEndpointFlowMatchesDetailedDesign() throws Exception {
        mockMvc.perform(get("/api/reports/overview")
                        .param("dateRange", "last7days")
                        .param("appId", "app_shop")
                        .param("envId", "all")
                        .param("scenarioId", "all")
                        .param("status", "all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tabs", hasSize(3)))
                .andExpect(jsonPath("$.data.metrics", hasSize(5)))
                .andExpect(jsonPath("$.data.resultDistribution", hasSize(3)))
                .andExpect(jsonPath("$.data.environmentDistribution", hasSize(3)))
                .andExpect(jsonPath("$.data.failureTop5", hasSize(5)))
                .andExpect(jsonPath("$.data.qualityScenarios", hasSize(4)))
                .andExpect(jsonPath("$.data.passRate").value(87.28))
                .andExpect(jsonPath("$.data.filterOptions.appOptions[0].value").value("app_shop"));

        mockMvc.perform(get("/api/reports/trends")
                        .param("dateRange", "last7days")
                        .param("appId", "app_shop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.points", hasSize(7)))
                .andExpect(jsonPath("$.data.points[0].date").value("06-12"))
                .andExpect(jsonPath("$.data.points[0].passRate").value(84.2))
                .andExpect(jsonPath("$.data.summary").value(containsString("近 7 天")));

        mockMvc.perform(get("/api/reports/failures")
                        .param("dateRange", "last7days")
                        .param("status", "failed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(5)))
                .andExpect(jsonPath("$.data.items[0].executionTaskId").value("exec_login_regression"))
                .andExpect(jsonPath("$.data.items[0].failureType").value("selector_missing"))
                .andExpect(jsonPath("$.data.items[0].count").value(18));

        mockMvc.perform(post("/api/reports/export")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"pdf\",\"dateRange\":\"last7days\",\"appId\":\"app_shop\",\"envId\":\"all\",\"scenarioId\":\"all\",\"status\":\"all\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.exportId").value(startsWith("export_")))
                .andExpect(jsonPath("$.data.format").value("pdf"))
                .andExpect(jsonPath("$.data.status").value("ready"))
                .andExpect(jsonPath("$.data.downloadUrl").value(containsString("/api/reports/download/")));
    }
}
