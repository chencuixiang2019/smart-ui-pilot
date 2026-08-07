package com.aitestpilot.workbench.execution;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class ExecutionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void executionCenterEndpointFlowMatchesDetailedDesign() throws Exception {
        mockMvc.perform(get("/api/execution-tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tabs", hasSize(3)))
                .andExpect(jsonPath("$.data.metrics", hasSize(4)))
                .andExpect(jsonPath("$.data.tasks", hasSize(4)))
                .andExpect(jsonPath("$.data.selectedTask.id").value("exec_login_regression"))
                .andExpect(jsonPath("$.data.selectedTask.progress").value(42))
                .andExpect(jsonPath("$.data.selectedTask.steps", hasSize(5)))
                .andExpect(jsonPath("$.data.appOptions[0].value").value("app_shop"))
                .andExpect(jsonPath("$.data.environmentOptions[0].value").value("env_test"));

        mockMvc.perform(get("/api/execution-tasks/exec_login_regression"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("登录回归测试"))
                .andExpect(jsonPath("$.data.currentStepName").value(containsString("输入用户名")))
                .andExpect(jsonPath("$.data.logs", hasSize(4)));

        mockMvc.perform(get("/api/execution-tasks/exec_login_regression/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(4)))
                .andExpect(jsonPath("$.data[0].message").value(containsString("开始执行任务")));

        String createResponse = mockMvc.perform(post("/api/execution-tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"会员资料回归\",\"scenarioId\":\"scn_member_profile\",\"envId\":\"env_test\",\"datasetId\":\"dataset_member\",\"executor\":\"赵六\",\"taskType\":\"immediate\",\"browser\":\"chromium\",\"retryCount\":1,\"notifyOnFailure\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("exec_")))
                .andExpect(jsonPath("$.data.status").value("pending"))
                .andExpect(jsonPath("$.data.statusLabel").value("待执行"))
                .andExpect(jsonPath("$.data.progress").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = new ObjectMapper().readTree(createResponse).path("data").path("id").asText();

        mockMvc.perform(post("/api/execution-tasks/exec_login_regression/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"手动停止调试\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskId").value("exec_login_regression"))
                .andExpect(jsonPath("$.data.status").value("canceled"))
                .andExpect(jsonPath("$.data.message").value(containsString("已取消")));

        mockMvc.perform(post("/api/execution-tasks/" + id + "/rerun")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\",\"executor\":\"赵六\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("exec_")))
                .andExpect(jsonPath("$.data.status").value("running"))
                .andExpect(jsonPath("$.data.progress").value(5));

        mockMvc.perform(post("/api/healing/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"executionTaskId\":\"exec_search_goods\",\"failedStepId\":\"step_search_assert\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.healingRecordId").value(startsWith("heal_")))
                .andExpect(jsonPath("$.data.executionTaskId").value("exec_search_goods"))
                .andExpect(jsonPath("$.data.failureSummary").value(containsString("搜索结果断言失败")))
                .andExpect(jsonPath("$.data.suggestions", hasSize(3)));
    }
}
