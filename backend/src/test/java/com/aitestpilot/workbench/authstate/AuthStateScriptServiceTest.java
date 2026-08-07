package com.aitestpilot.workbench.authstate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthStateScriptServiceTest {

    @TempDir
    Path tempDirectory;

    @Test
    void storesOrdinaryPlaywrightCodegenScriptsWithoutPlatformVariables() throws Exception {
        AuthStateScriptRunner runner = mock(AuthStateScriptRunner.class);
        AuthStateScriptService service = new AuthStateScriptService(runner, tempDirectory.toString());
        MockMultipartFile script = script("login.py", validScript());

        String fileName = service.store("auth_1001", script);

        assertThat(fileName).isEqualTo("login.py");
        assertThat(service.scriptFile("auth_1001")).isFile();
        assertThat(service.scriptFile("auth_1001")).hasContent(validScript());
    }

    @Test
    void rejectsUnsupportedOrIncompleteScripts() {
        AuthStateScriptService service = new AuthStateScriptService(
                mock(AuthStateScriptRunner.class), tempDirectory.toString());

        assertThatThrownBy(() -> service.store("auth_1001", script("login.txt", validScript())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(".py");
        assertThatThrownBy(() -> service.store("auth_1001", script("login.py", "print('login')")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Playwright");
    }

    @Test
    void executesStoredScriptWithCandidateArtifacts() throws Exception {
        AuthStateScriptRunner runner = mock(AuthStateScriptRunner.class);
        when(runner.execute(any(AuthStateProfile.class), any(File.class), any(AuthStateArtifacts.class)))
                .thenReturn(AuthStateScriptExecution.success());
        AuthStateScriptService service = new AuthStateScriptService(runner, tempDirectory.toString());
        service.store("auth_1001", script("login.py", validScript()));
        AuthStateProfile profile = new AuthStateProfile();
        profile.setId("auth_1001");
        AuthStateArtifacts artifacts = new AuthStateArtifacts(
                tempDirectory.resolve("candidate.json").toFile(),
                tempDirectory.resolve("candidate-session.json").toFile());

        AuthStateScriptExecution execution = service.execute(profile, artifacts);

        assertThat(execution.isSuccess()).isTrue();
        verify(runner).execute(profile, service.scriptFile("auth_1001"), artifacts);
    }

    private MockMultipartFile script(String fileName, String content) {
        return new MockMultipartFile("file", fileName, "text/x-python",
                content.getBytes(StandardCharsets.UTF_8));
    }

    private String validScript() {
        return "from playwright.sync_api import sync_playwright\n"
                + "with sync_playwright() as playwright:\n"
                + "    browser = playwright.chromium.launch(headless=False)\n"
                + "    context = browser.new_context()\n"
                + "    page = context.new_page()\n"
                + "    page.goto('https://test.shop.com/login')\n"
                + "    context.close()\n"
                + "    browser.close()\n";
    }
}
