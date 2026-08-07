package com.aitestpilot.workbench.settings;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = AiTestPilotWorkbenchApplication.class,
        properties = "aitestpilot.ai.config.path=target/test-ai-provider-controller-config.json"
)
@AutoConfigureMockMvc
class AiProviderConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aiProviderConfigCanBeSavedAndReadWithoutExposingRawToken() throws Exception {
        String body = "{"
                + "\"apiEndpoint\":\"https://api.example.com/v1/chat/completions\","
                + "\"apiToken\":\"sk-config-secret\","
                + "\"modelName\":\"gpt-4o\","
                + "\"timeoutSeconds\":45,"
                + "\"visionEnabled\":true"
                + "}";

        mockMvc.perform(put("/api/settings/ai-provider")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.apiEndpoint").value("https://api.example.com/v1/chat/completions"))
                .andExpect(jsonPath("$.data.modelName").value("gpt-4o"))
                .andExpect(jsonPath("$.data.timeoutSeconds").value(45))
                .andExpect(jsonPath("$.data.visionEnabled").value(true))
                .andExpect(jsonPath("$.data.tokenConfigured").value(true))
                .andExpect(jsonPath("$.data.apiToken").value("******"))
                .andExpect(content().string(not(containsString("sk-config-secret"))));

        mockMvc.perform(get("/api/settings/ai-provider"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.apiEndpoint").value("https://api.example.com/v1/chat/completions"))
                .andExpect(jsonPath("$.data.modelName").value("gpt-4o"))
                .andExpect(jsonPath("$.data.tokenConfigured").value(true))
                .andExpect(jsonPath("$.data.apiToken").value("******"))
                .andExpect(content().string(not(containsString("sk-config-secret"))));
    }
}
