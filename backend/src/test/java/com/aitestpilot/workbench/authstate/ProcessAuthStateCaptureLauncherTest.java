package com.aitestpilot.workbench.authstate;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessAuthStateCaptureLauncherTest {

    @Test
    void captureCommandSavesStorageStateWithoutUsingACmdWrapper() throws Exception {
        File frontendDir = new File("target/test-auth-state-capture");
        File runner = new File(frontendDir, "auth-state-capture.cjs");
        File playwright = new File(frontendDir, "node_modules/playwright");
        File stateFile = new File(frontendDir, "buyer.json");
        File sessionFile = new File(frontendDir, "buyer.session.json");
        assertThat(playwright.mkdirs() || playwright.exists()).isTrue();
        assertThat(runner.createNewFile() || runner.exists()).isTrue();

        AuthStateProfile profile = new AuthStateProfile();
        profile.setId("auth_buyer");
        profile.setLoginUrl("https://test.shop.com/login");

        System.setProperty("aitestpilot.node", "D:\\nodejs\\node.exe");
        try {
            Method method = ProcessAuthStateCaptureLauncher.class
                    .getDeclaredMethod("buildCommand", File.class, File.class,
                            AuthStateProfile.class, AuthStateArtifacts.class);
            method.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<String> command = (List<String>) method.invoke(
                    new ProcessAuthStateCaptureLauncher(), runner, playwright, profile,
                    new AuthStateArtifacts(stateFile, sessionFile));

            assertThat(command).startsWith("D:\\nodejs\\node.exe", runner.getAbsolutePath(),
                    playwright.getAbsolutePath());
            assertThat(command).containsSubsequence(stateFile.getAbsolutePath(), sessionFile.getAbsolutePath());
            assertThat(command.get(command.size() - 2)).matches("\\d+");
            assertThat(command.get(command.size() - 1)).isEqualTo(profile.getLoginUrl());
            assertThat(command).noneMatch(item -> item.toLowerCase().endsWith(".cmd"));
        } finally {
            System.clearProperty("aitestpilot.node");
        }
    }

    @Test
    void captureRunnerStopsWithItsBackendAndAvoidsHighFrequencyWrites() throws Exception {
        String runner = new String(Files.readAllBytes(
                new File("src/main/resources/playwright/auth-state-capture.cjs").toPath()),
                StandardCharsets.UTF_8);

        assertThat(runner).contains("parentPid", "process.kill(parentPid, 0)");
        assertThat(runner).doesNotContain("setInterval(() => snapshot().catch(() => {}), 400)");
        assertThat(runner).contains("if (serialized === previous) return");
    }
}
