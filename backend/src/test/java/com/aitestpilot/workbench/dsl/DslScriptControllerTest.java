package com.aitestpilot.workbench.dsl;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class DslScriptControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void dslDesignerEndpointFlowMatchesDetailedDesign() throws Exception {
        mockMvc.perform(get("/api/dsl-scripts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.scripts", hasSize(3)))
                .andExpect(jsonPath("$.data.selectedScript.id").value("dsl_rec_901"))
                .andExpect(jsonPath("$.data.componentLibrary[0].items[0].action").value("navigate"))
                .andExpect(jsonPath("$.data.variables[0].name").value("baseUrl"))
                .andExpect(jsonPath("$.data.datasets[0].name").value("loginData"))
                .andExpect(jsonPath("$.data.assertions[0].name").value("page_title"));

        mockMvc.perform(get("/api/dsl-scripts/dsl_rec_901"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("登录流程 DSL"))
                .andExpect(jsonPath("$.data.content").value(containsString("\"steps\"")));

        String createResponse = mockMvc.perform(post("/api/dsl-scripts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"购物车 DSL\",\"format\":\"json\",\"content\":\"{\\\"steps\\\":[]}\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("dsl_")))
                .andExpect(jsonPath("$.data.status").value("draft"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = createResponse.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(put("/api/dsl-scripts/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"yaml\",\"content\":\"steps:\\n  - action: navigate\\n    target: https://test.shop.com/cart\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.format").value("yaml"))
                .andExpect(jsonPath("$.data.content").value(containsString("action: navigate")));

        mockMvc.perform(post("/api/dsl-scripts/" + id + "/format")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"json\",\"content\":\"{\\\"steps\\\":[]}\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value(containsString("\n  \"steps\"")));

        mockMvc.perform(post("/api/dsl-scripts/" + id + "/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"yaml\",\"content\":\"steps:\\n  - action: navigate\\n    target: https://test.shop.com/cart\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("passed"))
                .andExpect(jsonPath("$.data.stepCount").value(1))
                .andExpect(jsonPath("$.data.validationErrors", hasSize(0)));

        mockMvc.perform(post("/api/dsl-scripts/" + id + "/debug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"environment\":\"test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.debugStatus").value("passed"))
                .andExpect(jsonPath("$.data.debugLogs", hasSize(3)))
                .andExpect(jsonPath("$.data.evidence.screenshots[0]").value(containsString(id)));

        mockMvc.perform(post("/api/dsl-scripts/" + id + "/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"人工审核通过\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("published"))
                .andExpect(jsonPath("$.data.publishStatus").value("published"))
                .andExpect(jsonPath("$.data.currentVersion").value("v1"));

        mockMvc.perform(get("/api/dsl-scripts/" + id + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].versionNo").value("v1"));
    }
}
