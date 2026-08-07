package com.aitestpilot.workbench.assertion;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class AssertionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void assertionCenterEndpointFlowMatchesDetailedDesign() throws Exception {
        mockMvc.perform(get("/api/assertions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tabs", hasSize(3)))
                .andExpect(jsonPath("$.data.metrics", hasSize(4)))
                .andExpect(jsonPath("$.data.rules", hasSize(5)))
                .andExpect(jsonPath("$.data.selectedRule.id").value("assert_page_title"))
                .andExpect(jsonPath("$.data.typeOptions[0].value").value("page_title"));

        mockMvc.perform(get("/api/assertions/assert_page_title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("页面标题断言"))
                .andExpect(jsonPath("$.data.expression").value(containsString("page.title")))
                .andExpect(jsonPath("$.data.referenceCount").value(23));

        mockMvc.perform(post("/api/assertions/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"page_title\",\"expression\":\"page.title == \\\"首页\\\"\",\"expected\":\"首页\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("passed"))
                .andExpect(jsonPath("$.data.valid").value(true))
                .andExpect(jsonPath("$.data.errors", hasSize(0)))
                .andExpect(jsonPath("$.data.preview").value(containsString("assertion: page_title")));

        mockMvc.perform(post("/api/assertions/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"element_exist\",\"expression\":\"\",\"expected\":\"#loginBtn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validationStatus").value("failed"))
                .andExpect(jsonPath("$.data.valid").value(false))
                .andExpect(jsonPath("$.data.errors[0]").value(containsString("expression")));

        String createResponse = mockMvc.perform(post("/api/assertions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"优惠券文案断言\",\"type\":\"text_contains\",\"description\":\"检查优惠券文案\",\"expression\":\"locator('.coupon').text contains \\\"VIP\\\"\",\"expected\":\"VIP\",\"failureMessage\":\"优惠券文案不匹配\",\"severity\":\"medium\",\"shared\":true,\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("assert_")))
                .andExpect(jsonPath("$.data.name").value("优惠券文案断言"))
                .andExpect(jsonPath("$.data.shared").value(true))
                .andExpect(jsonPath("$.data.referenceCount").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = createResponse.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(put("/api/assertions/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"VIP 优惠券文案断言\",\"type\":\"text_contains\",\"description\":\"检查 VIP 优惠券文案\",\"expression\":\"locator('.coupon').text contains \\\"VIP 专享\\\"\",\"expected\":\"VIP 专享\",\"failureMessage\":\"VIP 文案不匹配\",\"severity\":\"high\",\"shared\":false,\"status\":\"enabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("VIP 优惠券文案断言"))
                .andExpect(jsonPath("$.data.severity").value("high"))
                .andExpect(jsonPath("$.data.shared").value(false));

        mockMvc.perform(get("/api/assertions/assert_page_title/references"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalReferences").value(23))
                .andExpect(jsonPath("$.data.deletable").value(false))
                .andExpect(jsonPath("$.data.references", hasSize(3)))
                .andExpect(jsonPath("$.data.warning").value(containsString("23")));

        mockMvc.perform(get("/api/assertions/" + id + "/references"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalReferences").value(0))
                .andExpect(jsonPath("$.data.deletable").value(true));

        mockMvc.perform(delete("/api/assertions/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(true))
                .andExpect(jsonPath("$.data.ruleId").value(id));
    }
}
