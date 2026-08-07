package com.aitestpilot.workbench.healing;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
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
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class HealingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healingEndpointFlowMatchesDetailedDesign() throws Exception {
        mockMvc.perform(get("/api/healing-records"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tabs", hasSize(3)))
                .andExpect(jsonPath("$.data.metrics", hasSize(4)))
                .andExpect(jsonPath("$.data.records", hasSize(3)))
                .andExpect(jsonPath("$.data.selectedRecord.id").value("heal_search_selector"))
                .andExpect(jsonPath("$.data.selectedRecord.suggestions", hasSize(3)))
                .andExpect(jsonPath("$.data.selectedRecord.domDiff").value(containsString("input id=\"username\"")));

        String analyzeResponse = mockMvc.perform(post("/api/healing/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"executionTaskId\":\"exec_search_goods\",\"failedStepId\":\"step_search_assert\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.healingRecordId").value(startsWith("heal_")))
                .andExpect(jsonPath("$.data.failureType").value("selector_missing"))
                .andExpect(jsonPath("$.data.confidence").value(90))
                .andExpect(jsonPath("$.data.suggestions", hasSize(3)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = new ObjectMapper().readTree(analyzeResponse).path("data").path("healingRecordId").asText();

        mockMvc.perform(get("/api/healing-records/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.aiReason").value(containsString("selector")))
                .andExpect(jsonPath("$.data.verifyStatus").value("not_started"));

        mockMvc.perform(post("/api/healing-records/" + id + "/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"suggestionId\":\"sug_selector_primary\",\"comment\":\"采纳高置信度 selector\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.status").value("applied"))
                .andExpect(jsonPath("$.data.appliedSuggestionId").value("sug_selector_primary"))
                .andExpect(jsonPath("$.data.createdDslVersion").value(startsWith("dsl_fix_v")));

        mockMvc.perform(post("/api/healing-records/" + id + "/auto-repair")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"minConfidence\":85,\"autoVerify\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("auto_repaired"))
                .andExpect(jsonPath("$.data.createdDslVersion").value(startsWith("dsl_fix_v")))
                .andExpect(jsonPath("$.data.verifyStatus").value("queued"));

        mockMvc.perform(post("/api/healing-records/" + id + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envId\":\"env_test\",\"executor\":\"QA Bot\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("verified"))
                .andExpect(jsonPath("$.data.verifyStatus").value("passed"))
                .andExpect(jsonPath("$.data.verifyExecutionTaskId").value(startsWith("exec_healing_verify_")));
    }
}
