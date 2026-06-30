package com.aitestpilot.workbench.workbench;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class WorkbenchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void summaryEndpointReturnsWrappedWorkbenchData() throws Exception {
        mockMvc.perform(get("/api/workbench/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.metrics", hasSize(5)))
                .andExpect(jsonPath("$.data.executionQueue[0].name").value("登录回归测试"))
                .andExpect(jsonPath("$.data.qualityRisk.resultDistribution[1].label").value("失败"));
    }
}
