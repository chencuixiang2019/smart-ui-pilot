package com.aitestpilot.workbench.authstate;

import com.aitestpilot.workbench.AiTestPilotWorkbenchApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AiTestPilotWorkbenchApplication.class)
@AutoConfigureMockMvc
class AuthStateControllerTest {

    private static final String TEST_DIRECTORY = "target/test-auth-states-" + UUID.randomUUID();

    @DynamicPropertySource
    static void authStateDirectory(DynamicPropertyRegistry registry) {
        registry.add("aitestpilot.auth-state.dir", () -> TEST_DIRECTORY);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthStateService authStateService;

    @MockBean
    private AuthStateCaptureLauncher captureLauncher;

    @MockBean
    private AuthStateValidator authStateValidator;

    @MockBean
    private AuthStateScriptService authStateScriptService;

    @Test
    void managesCaptureValidationAndRemovalWithoutExposingStorageState() throws Exception {
        when(captureLauncher.launch(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenReturn(new AuthStateCaptureLaunch("started", "node cli.js codegen", "登录窗口已启动"));
        when(authStateValidator.validate(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenReturn(AuthStateValidation.success("https://test.shop.com/home"));

        String createResponse = mockMvc.perform(post("/api/auth-states")
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"测试买家登录态\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"role\":\"普通用户\",\"loginUrl\":\"https://test.shop.com/login\","
                                + "\"validateUrl\":\"https://test.shop.com/home\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(startsWith("auth_")))
                .andExpect(jsonPath("$.data.status").value("draft"))
                .andExpect(jsonPath("$.data.stateAvailable").value(false))
                .andExpect(jsonPath("$.data.statePath").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/auth-states/" + id + "/capture"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("capturing"))
                .andExpect(jsonPath("$.data.captureMessage").value("登录窗口已启动"));

        Files.write(authStateService.captureStateFile(id).toPath(),
                ("{\"cookies\":[{\"name\":\"SESSION\",\"value\":\"test\","
                        + "\"domain\":\"test.shop.com\",\"path\":\"/\",\"expires\":-1,"
                        + "\"httpOnly\":true,\"secure\":true,\"sameSite\":\"Lax\"}],"
                        + "\"origins\":[]}").getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(post("/api/auth-states/" + id + "/validate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("valid"))
                .andExpect(jsonPath("$.data.stateAvailable").value(true))
                .andExpect(jsonPath("$.data.version").value(1));

        mockMvc.perform(get("/api/auth-states"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].statePath").doesNotExist());

        mockMvc.perform(post("/api/recordings")
                        .contentType(APPLICATION_JSON)
                        .content("{\"recordingMode\":\"manual\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"recordingName\":\"免登录业务录制\",\"startUrl\":\"https://test.shop.com/orders\","
                                + "\"browserType\":\"chromium\",\"authProfileId\":\"" + id + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authProfileId").value(id))
                .andExpect(jsonPath("$.data.authProfileName").value("测试买家登录态"))
                .andExpect(jsonPath("$.data.authProfileVersion").value(1))
                .andExpect(jsonPath("$.data.authStatePath").doesNotExist());

        mockMvc.perform(put("/api/auth-states/" + id + "/status")
                        .contentType(APPLICATION_JSON)
                        .content("{\"status\":\"disabled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("disabled"));

        mockMvc.perform(delete("/api/auth-states/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void uploadsTrustedPythonLoginScriptWithoutReturningSourceOrPath() throws Exception {
        when(authStateScriptService.store(any(String.class), any(org.springframework.web.multipart.MultipartFile.class)))
                .thenReturn("buyer-login.py");
        String createResponse = mockMvc.perform(post("/api/auth-states")
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"脚本登录态\",\"appId\":\"app_001\",\"envId\":\"env_test\","
                                + "\"role\":\"普通用户\",\"captureMode\":\"script\","
                                + "\"loginUrl\":\"https://test.shop.com/login\","
                                + "\"validateUrl\":\"https://test.shop.com/home\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.captureMode").value("script"))
                .andReturn().getResponse().getContentAsString();
        String id = createResponse.replaceAll(".*?\"data\":\\{\"id\":\"([^\"]+)\".*", "$1");
        MockMultipartFile script = new MockMultipartFile("file", "buyer-login.py", "text/x-python",
                "# trusted login".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/auth-states/" + id + "/script").file(script))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scriptFileName").value("buyer-login.py"))
                .andExpect(jsonPath("$.data.statePath").doesNotExist())
                .andExpect(jsonPath("$.data.sessionStatePath").doesNotExist());
        mockMvc.perform(delete("/api/auth-states/" + id))
                .andExpect(status().isOk());
    }
}
