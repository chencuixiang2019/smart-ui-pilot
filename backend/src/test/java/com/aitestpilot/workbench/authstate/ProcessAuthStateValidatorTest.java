package com.aitestpilot.workbench.authstate;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessAuthStateValidatorTest {

    @TempDir
    Path tempDirectory;

    @Test
    void validationCommandCarriesAllArtifactsAndChecks() throws Exception {
        ProcessAuthStateValidator validator = new ProcessAuthStateValidator(new ObjectMapper());
        AuthStateProfile profile = profile();
        AuthStateArtifacts artifacts = new AuthStateArtifacts(
                tempDirectory.resolve("state.json").toFile(),
                tempDirectory.resolve("session.json").toFile());
        Files.write(artifacts.getSessionState().toPath(), "{\"origins\":[]}".getBytes(StandardCharsets.UTF_8));
        File runner = tempDirectory.resolve("validate.cjs").toFile();
        File playwright = tempDirectory.resolve("playwright").toFile();
        File result = tempDirectory.resolve("result.json").toFile();

        System.setProperty("aitestpilot.playwright.channel", "chrome");
        List<String> command;
        try {
            Method method = ProcessAuthStateValidator.class.getDeclaredMethod("buildCommand",
                    File.class, File.class, AuthStateProfile.class, AuthStateArtifacts.class, File.class);
            method.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<String> built = (List<String>) method.invoke(validator,
                    runner, playwright, profile, artifacts, result);
            command = built;
        } finally {
            System.clearProperty("aitestpilot.playwright.channel");
        }

        assertThat(command).containsSubsequence(
                runner.getAbsolutePath(),
                playwright.getAbsolutePath(),
                artifacts.getStorageState().getAbsolutePath(),
                artifacts.getSessionState().getAbsolutePath(),
                "chrome",
                profile.getLoginUrl(),
                profile.getValidateUrl(),
                profile.getSuccessSelector(),
                "45",
                result.getAbsolutePath());
    }

    @Test
    void resultFileIsParsedAsStructuredValidation() throws Exception {
        ProcessAuthStateValidator validator = new ProcessAuthStateValidator(new ObjectMapper());
        File result = tempDirectory.resolve("result.json").toFile();
        Files.write(result.toPath(), ("{\"valid\":false,\"stage\":\"redirect\","
                + "\"message\":\"登录态已跳回登录页\","
                + "\"finalUrl\":\"https://test.shop.com/login\"}")
                .getBytes(StandardCharsets.UTF_8));

        Method method = ProcessAuthStateValidator.class.getDeclaredMethod("parseResult", File.class);
        method.setAccessible(true);
        AuthStateValidation validation = (AuthStateValidation) method.invoke(validator, result);

        assertThat(validation.isValid()).isFalse();
        assertThat(validation.getStage()).isEqualTo("redirect");
        assertThat(validation.getMessage()).contains("跳回登录页");
        assertThat(validation.getFinalUrl()).endsWith("/login");
    }

    @Test
    void rootLoginUrlDoesNotClassifyEverySameOriginPageAsLogin() throws Exception {
        File runner = new File("target/classes/playwright/auth-state-validate.cjs");
        assertThat(runner).isFile();
        String assertion = "const v=require(process.argv[1]);"
                + "if(v.isLoginRedirect('https://example.test/','https://example.test/#/home'))process.exit(2);"
                + "if(!v.isLoginRedirect('https://example.test/','https://example.test/#/login'))process.exit(3);"
                + "if(!v.isLoginRedirect('https://example.test/#/login','https://example.test/#/login'))process.exit(4);";

        Process process = new ProcessBuilder("node", "-e", assertion, runner.getAbsolutePath())
                .redirectErrorStream(true)
                .start();

        assertThat(process.waitFor(10, TimeUnit.SECONDS)).isTrue();
        assertThat(process.exitValue()).isZero();
    }

    @Test
    void validationWaitsForSpaAuthenticationRedirectsToSettle() throws Exception {
        File runner = new File("target/classes/playwright/auth-state-validate.cjs");
        assertThat(runner).isFile();
        String assertion = "const v=require(process.argv[1]);const calls=[];"
                + "const page={waitForLoadState:(state,options)=>{calls.push(['load',state,options.timeout]);return Promise.resolve();},"
                + "waitForTimeout:(delay)=>{calls.push(['delay',delay]);return Promise.resolve();}};"
                + "v.waitForAuthenticationDecision(page,60000).then(()=>{"
                + "if(calls.length!==2)process.exit(2);"
                + "if(calls[0][1]!=='networkidle'||calls[0][2]!==5000)process.exit(3);"
                + "if(calls[1][1]!==1000)process.exit(4);});";

        Process process = new ProcessBuilder("node", "-e", assertion, runner.getAbsolutePath())
                .redirectErrorStream(true)
                .start();

        assertThat(process.waitFor(10, TimeUnit.SECONDS)).isTrue();
        assertThat(process.exitValue()).isZero();
    }

    private AuthStateProfile profile() {
        AuthStateProfile profile = new AuthStateProfile();
        profile.setId("auth_test");
        profile.setLoginUrl("https://test.shop.com/login");
        profile.setValidateUrl("https://test.shop.com/orders");
        profile.setSuccessSelector("[data-testid=user-avatar]");
        profile.setTimeoutSeconds(45);
        return profile;
    }
}
