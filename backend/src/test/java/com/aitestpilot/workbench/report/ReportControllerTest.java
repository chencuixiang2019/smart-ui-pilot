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
    void reportEndpointFlowUsesScenarioDesignerCasesWithExecutionArtifacts() throws Exception {
        mockMvc.perform(get("/api/reports/overview")
                        .param("dateRange", "last7days")
                        .param("appId", "app_001")
                        .param("envId", "all")
                        .param("scenarioId", "all")
                        .param("status", "all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tabs", hasSize(3)))
                .andExpect(jsonPath("$.data.metrics", hasSize(5)))
                .andExpect(jsonPath("$.data.resultDistribution", hasSize(3)))
                .andExpect(jsonPath("$.data.environmentDistribution", hasSize(3)))
                .andExpect(jsonPath("$.data.failureTop5", hasSize(0)))
                .andExpect(jsonPath("$.data.qualityScenarios", hasSize(3)))
                .andExpect(jsonPath("$.data.totalTasks").value(3))
                .andExpect(jsonPath("$.data.totalCases").value(3))
                .andExpect(jsonPath("$.data.passRate").value(33.33))
                .andExpect(jsonPath("$.data.resultDistribution[0].value").value(1))
                .andExpect(jsonPath("$.data.resultDistribution[1].value").value(0))
                .andExpect(jsonPath("$.data.resultDistribution[2].value").value(2))
                .andExpect(jsonPath("$.data.qualityScenarios[0].name").value("用户登录到下单场景"))
                .andExpect(jsonPath("$.data.qualityScenarios[0].executionTaskId").value("exec_order_checkout"))
                .andExpect(jsonPath("$.data.qualityScenarios[1].name").value("登录冒烟场景"))
                .andExpect(jsonPath("$.data.qualityScenarios[1].executionTaskId").value("exec_login_regression"))
                .andExpect(jsonPath("$.data.qualityScenarios[2].name").value("会员资料回归场景"))
                .andExpect(jsonPath("$.data.qualityScenarios[2].executionTaskId").value(""))
                .andExpect(jsonPath("$.data.filterOptions.appOptions[0].value").value("app_001"));

        mockMvc.perform(get("/api/reports/trends")
                        .param("dateRange", "last7days")
                        .param("appId", "app_001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.points", hasSize(7)))
                .andExpect(jsonPath("$.data.latestPassRate").value(33.33))
                .andExpect(jsonPath("$.data.summary").value(containsString("场景编排")));

        mockMvc.perform(get("/api/reports/failures")
                        .param("dateRange", "last7days")
                .param("status", "failed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(0)))
                .andExpect(jsonPath("$.data.totalFailures").value(0));

        mockMvc.perform(get("/api/reports/overview")
                        .param("dateRange", "last7days")
                        .param("appId", "app_001")
                        .param("envId", "env_test")
                        .param("scenarioId", "scn_search_goods")
                        .param("status", "all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTasks").value(0))
                .andExpect(jsonPath("$.data.qualityScenarios", hasSize(0)));

        mockMvc.perform(post("/api/reports/export")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"pdf\",\"dateRange\":\"last7days\",\"appId\":\"app_001\",\"envId\":\"all\",\"scenarioId\":\"all\",\"status\":\"all\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.exportId").value(startsWith("export_")))
                .andExpect(jsonPath("$.data.format").value("pdf"))
                .andExpect(jsonPath("$.data.status").value("ready"))
                .andExpect(jsonPath("$.data.downloadUrl").value(containsString("/api/reports/download/")));
    }

    @Test
    void reportListAndAllureDetailUseExecutionCenterScenarioResults() throws Exception {
        mockMvc.perform(get("/api/reports/list")
                        .param("appId", "app_001")
                        .param("envId", "all")
                        .param("scenarioId", "all")
                        .param("status", "all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].scenarioName").value("用户登录到下单场景"))
                .andExpect(jsonPath("$.data.items[0].scenarioContent").value(containsString("下单流程测试")))
                .andExpect(jsonPath("$.data.items[0].environmentName").value("test"))
                .andExpect(jsonPath("$.data.items[0].executor").value("李四"))
                .andExpect(jsonPath("$.data.items[0].status").value("success"))
                .andExpect(jsonPath("$.data.items[0].operationLabel").value("查看报告"))
                .andExpect(jsonPath("$.data.items[0].reportId").value("report_order_checkout"));

        mockMvc.perform(get("/api/reports/report_order_checkout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reportId").value("report_order_checkout"))
                .andExpect(jsonPath("$.data.scenarioName").value("用户登录到下单场景"))
                .andExpect(jsonPath("$.data.environmentName").value("test"))
                .andExpect(jsonPath("$.data.executor").value("李四"))
                .andExpect(jsonPath("$.data.status").value("success"))
                .andExpect(jsonPath("$.data.suites", hasSize(1)))
                .andExpect(jsonPath("$.data.suites[0].name").value("用户登录到下单场景"))
                .andExpect(jsonPath("$.data.suites[0].groups", hasSize(5)))
                .andExpect(jsonPath("$.data.suites[0].groups[0].type").value("folder"))
                .andExpect(jsonPath("$.data.suites[0].groups[0].cases[0].name").value("打开页面"))
                .andExpect(jsonPath("$.data.suites[0].groups[0].cases[0].steps[0].name").value("打开页面"))
                .andExpect(jsonPath("$.data.suites[0].groups[0].cases[0].steps[0].screenshotRef").value("login-page"))
                .andExpect(jsonPath("$.data.suites[0].groups[0].cases[0].attachments[0].name").value("最终截图"))
                .andExpect(jsonPath("$.data.suites[0].groups[0].cases[0].attachments[1].name").value("执行日志"));
    }
}
