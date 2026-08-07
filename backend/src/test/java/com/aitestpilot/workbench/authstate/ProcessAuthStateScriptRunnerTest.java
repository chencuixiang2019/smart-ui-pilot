package com.aitestpilot.workbench.authstate;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessAuthStateScriptRunnerTest {

    @Test
    void commandAndEnvironmentUsePlatformProvidedArtifactPaths() throws Exception {
        File script = new File("target/test-auth-script/login.py");
        File wrapper = new File("target/test-auth-script/wrapper.py");
        AuthStateArtifacts artifacts = new AuthStateArtifacts(
                new File("target/test-auth-script/state.json"),
                new File("target/test-auth-script/session.json"));
        ProcessAuthStateScriptRunner runner = new ProcessAuthStateScriptRunner();
        System.setProperty("aitestpilot.python", "D:\\python\\python.exe");
        try {
            Method buildCommand = ProcessAuthStateScriptRunner.class
                    .getDeclaredMethod("buildCommand", File.class, File.class);
            buildCommand.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<String> command = (List<String>) buildCommand.invoke(runner, wrapper, script);
            Map<String, String> environment = new HashMap<String, String>();
            Method prepareEnvironment = ProcessAuthStateScriptRunner.class
                    .getDeclaredMethod("prepareEnvironment", Map.class, AuthStateArtifacts.class);
            prepareEnvironment.setAccessible(true);
            prepareEnvironment.invoke(runner, environment, artifacts);

            assertThat(command).containsExactly(
                    "D:\\python\\python.exe", wrapper.getAbsolutePath(), script.getAbsolutePath());
            assertThat(environment.get("AITP_STORAGE_STATE_PATH"))
                    .isEqualTo(artifacts.getStorageState().getAbsolutePath());
            assertThat(environment.get("AITP_SESSION_STATE_PATH"))
                    .isEqualTo(artifacts.getSessionState().getAbsolutePath());
        } finally {
            System.clearProperty("aitestpilot.python");
        }
    }

    @Test
    void platformWrapperCapturesStateFromOrdinarySyncPlaywrightScripts() throws Exception {
        String wrapper = new String(Files.readAllBytes(
                new File("src/main/resources/playwright/auth-state-script-wrapper.py").toPath()),
                StandardCharsets.UTF_8);

        assertThat(wrapper).contains("runpy.run_path", "BrowserContext.close", "Browser.close");
        assertThat(wrapper).contains("storage_state", "sessionStorage");
    }

    @Test
    void platformWrapperRunsPytestPlaywrightFixtureScriptsThroughPytest() throws Exception {
        String wrapper = new String(Files.readAllBytes(
                new File("src/main/resources/playwright/auth-state-script-wrapper.py").toPath()),
                StandardCharsets.UTF_8);

        assertThat(wrapper).contains("ast.parse", "_is_pytest_script", "pytest.main");
        assertThat(wrapper).contains("--maxfail=1", "--disable-warnings");
    }
}
