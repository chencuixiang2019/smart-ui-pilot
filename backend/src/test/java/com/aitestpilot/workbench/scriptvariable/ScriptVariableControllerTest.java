package com.aitestpilot.workbench.scriptvariable;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class ScriptVariableControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void variableCrudMasksSecretsAndSupportsPreflight() throws Exception {
        String scriptId = "recording_variable_crud";
        String response = mockMvc.perform(post("/api/script-variables")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"scriptId\":\"" + scriptId + "\","
                                + "\"scriptName\":\"Login flow\","
                                + "\"scriptVersion\":\"v1\","
                                + "\"key\":\"login.password\","
                                + "\"displayName\":\"Login password\","
                                + "\"variableType\":\"secret\","
                                + "\"required\":true,"
                                + "\"sensitive\":true,"
                                + "\"environmentId\":\"env_test\","
                                + "\"sourceType\":\"fixed\","
                                + "\"sourceValue\":\"Strong123!\"} "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("script_var_")))
                .andExpect(jsonPath("$.data.key").value("login.password"))
                .andExpect(jsonPath("$.data.bindings[0].displayValue").value("******"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String variableId = response.replaceAll(".*?\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/script-variables")
                        .param("scriptId", scriptId)
                        .param("environmentId", "env_test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].key", hasItem("login.password")))
                .andExpect(jsonPath("$.data[0].bindings[0].sourceValue").doesNotExist());

        mockMvc.perform(post("/api/script-variables/preflight")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scriptId\":\"" + scriptId + "\",\"environmentId\":\"env_test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.executable").value(true))
                .andExpect(jsonPath("$.data.items[0].resolvedValue").value("******"))
                .andExpect(jsonPath("$.data.items[0].status").value("resolved"));

        mockMvc.perform(delete("/api/script-variables/" + variableId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void invalidKeyAndMissingRuntimeValueBlockExecution() throws Exception {
        mockMvc.perform(post("/api/script-variables")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scriptId\":\"recording_bad_key\",\"key\":\"Login User\","
                                + "\"environmentId\":\"env_test\",\"sourceType\":\"fixed\",\"sourceValue\":\"x\"}"))
                .andExpect(status().isBadRequest());

        String scriptId = "recording_runtime_value";
        mockMvc.perform(post("/api/script-variables")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scriptId\":\"" + scriptId + "\",\"scriptName\":\"Runtime flow\","
                                + "\"key\":\"order.product_name\",\"displayName\":\"Product\","
                                + "\"required\":true,\"environmentId\":\"env_test\",\"sourceType\":\"runtime\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/script-variables/preflight")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scriptId\":\"" + scriptId + "\",\"environmentId\":\"env_test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.executable").value(false))
                .andExpect(jsonPath("$.data.items[0].status").value("missing"));

        mockMvc.perform(post("/api/script-variables/preflight")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scriptId\":\"" + scriptId + "\",\"environmentId\":\"env_test\","
                                + "\"runtimeValues\":{\"order.product_name\":\"iPhone 16\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.executable").value(true))
                .andExpect(jsonPath("$.data.items[0].resolvedValue").value("iPhone 16"));
    }
}
