package com.aitestpilot.workbench.recording;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessPlaywrightCodegenLauncherTest {

    @Test
    void windowsCommandUsesNodeAndJavascriptCliInsteadOfCmdWrapper() throws Exception {
        File frontendDir = new File("target/test-playwright-direct-cli");
        File cli = new File(frontendDir, "node_modules/playwright/cli.js");
        File cmdShim = new File(frontendDir, "node_modules/.bin/playwright.cmd");
        assertThat(cli.getParentFile().mkdirs() || cli.getParentFile().exists()).isTrue();
        assertThat(cmdShim.getParentFile().mkdirs() || cmdShim.getParentFile().exists()).isTrue();
        assertThat(cli.createNewFile() || cli.exists()).isTrue();
        assertThat(cmdShim.createNewFile() || cmdShim.exists()).isTrue();

        RecordingSession session = recordingSession("rec_direct_cli");
        System.setProperty("aitestpilot.node", "D:\\nodejs\\node.exe");
        try {
            List<String> command = buildCommand(frontendDir, session);

            assertThat(command).startsWith("D:\\nodejs\\node.exe", cli.getAbsolutePath(), "codegen");
            assertThat(command).noneMatch(item -> item.toLowerCase().endsWith(".cmd"));
        } finally {
            System.clearProperty("aitestpilot.node");
        }
    }

    @Test
    void buildCommandDefaultsCodegenOutputToPython() throws Exception {
        File frontendDir = new File("target/test-playwright-python-output");
        File cli = new File(frontendDir, "node_modules/playwright/cli.js");
        assertThat(cli.getParentFile().mkdirs() || cli.getParentFile().exists()).isTrue();
        assertThat(cli.createNewFile() || cli.exists()).isTrue();

        List<String> command = buildCommand(frontendDir, recordingSession("rec_python"));

        assertThat(command).containsSubsequence(
                "codegen",
                "--browser",
                "chromium",
                "--target",
                "python-pytest",
                "--output"
        );
        assertThat(command.get(command.indexOf("--output") + 1)).endsWith("codegen-rec_python.py");
        assertThat(command).containsSubsequence(
                "--output",
                command.get(command.indexOf("--output") + 1),
                "https://test.shop.com/login"
        );
    }

    @Test
    void buildCommandUsesConfiguredChromiumChannel() throws Exception {
        File frontendDir = new File("target/test-playwright-channel");
        File cli = new File(frontendDir, "node_modules/playwright/cli.js");
        assertThat(cli.getParentFile().mkdirs() || cli.getParentFile().exists()).isTrue();
        assertThat(cli.createNewFile() || cli.exists()).isTrue();

        System.setProperty("aitestpilot.playwright.channel", "chrome");
        try {
            List<String> command = buildCommand(frontendDir, recordingSession("rec_channel"));

            assertThat(command).containsSubsequence(
                    "--browser",
                    "chromium",
                    "--channel",
                    "chrome"
            );
        } finally {
            System.clearProperty("aitestpilot.playwright.channel");
        }
    }

    @Test
    void buildCommandUsesConfiguredNodeForJavascriptCli() throws Exception {
        File frontendDir = new File("target/test-playwright-configured-node");
        File cli = new File(frontendDir, "playwright-cli.js");
        assertThat(frontendDir.mkdirs() || frontendDir.exists()).isTrue();
        assertThat(cli.createNewFile() || cli.exists()).isTrue();

        System.setProperty("aitestpilot.playwright.cli", cli.getAbsolutePath());
        System.setProperty("aitestpilot.node", "D:\\nodejs\\node.exe");
        try {
            List<String> command = buildCommand(frontendDir, recordingSession("rec_configured_node"));

            assertThat(command).startsWith("D:\\nodejs\\node.exe", cli.getAbsolutePath(), "codegen");
        } finally {
            System.clearProperty("aitestpilot.playwright.cli");
            System.clearProperty("aitestpilot.node");
        }
    }

    @Test
    void buildCommandLoadsSelectedAuthenticationStateBeforeOpeningStartUrl() throws Exception {
        File frontendDir = new File("target/test-playwright-auth-state");
        File cli = new File(frontendDir, "node_modules/playwright/cli.js");
        File stateFile = new File(frontendDir, "buyer-state.json");
        assertThat(cli.getParentFile().mkdirs() || cli.getParentFile().exists()).isTrue();
        assertThat(cli.createNewFile() || cli.exists()).isTrue();

        RecordingSession session = recordingSession("rec_auth_state");
        session.setAuthStatePath(stateFile.getAbsolutePath());
        List<String> command = buildCommand(frontendDir, session);

        assertThat(command).containsSubsequence("--load-storage", stateFile.getAbsolutePath());
        assertThat(command.get(command.size() - 1)).isEqualTo(session.getStartUrl());
    }

    @Test
    void buildCommandRestoresSessionStorageThroughAuthenticatedRecorder() throws Exception {
        File frontendDir = new File("target/test-playwright-auth-session");
        File cli = new File(frontendDir, "node_modules/playwright/cli.js");
        File stateFile = new File(frontendDir, "buyer-state.json");
        File sessionFile = new File(frontendDir, "buyer-session.json");
        assertThat(cli.getParentFile().mkdirs() || cli.getParentFile().exists()).isTrue();
        assertThat(cli.createNewFile() || cli.exists()).isTrue();
        assertThat(sessionFile.getParentFile().mkdirs() || sessionFile.getParentFile().exists()).isTrue();
        assertThat(sessionFile.createNewFile() || sessionFile.exists()).isTrue();

        RecordingSession session = recordingSession("rec_auth_session");
        session.setAuthStatePath(stateFile.getAbsolutePath());
        session.setAuthSessionStatePath(sessionFile.getAbsolutePath());
        List<String> command = buildCommand(frontendDir, session);

        assertThat(command.get(1)).endsWith("authenticated-codegen.cjs");
        assertThat(command).containsSubsequence(
                stateFile.getAbsolutePath(),
                sessionFile.getAbsolutePath(),
                session.getStartUrl());
        assertThat(command).doesNotContain("codegen", "--load-storage");
    }

    @Test
    void printableCommandRedactsAuthenticationStatePath() throws Exception {
        File stateFile = new File("target/test-playwright-auth-state/secret-buyer-state.json");
        List<String> command = java.util.Arrays.asList(
                "node.exe", "playwright-cli.js", "codegen", "--load-storage",
                stateFile.getAbsolutePath(), "https://test.shop.com/orders"
        );
        Method printableCommand = ProcessPlaywrightCodegenLauncher.class
                .getDeclaredMethod("printableCommand", List.class);
        printableCommand.setAccessible(true);

        String printable = (String) printableCommand.invoke(new ProcessPlaywrightCodegenLauncher(), command);

        assertThat(printable).contains("--load-storage [AUTH_STATE_PATH]");
        assertThat(printable).doesNotContain(stateFile.getAbsolutePath());
    }

    private List<String> buildCommand(File frontendDir, RecordingSession session) throws Exception {
        Method buildCommand = ProcessPlaywrightCodegenLauncher.class
                .getDeclaredMethod("buildCommand", File.class, RecordingSession.class);
        buildCommand.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<String> command = (List<String>) buildCommand.invoke(new ProcessPlaywrightCodegenLauncher(), frontendDir, session);
        return command;
    }

    private RecordingSession recordingSession(String id) {
        RecordingSession session = new RecordingSession();
        session.setId(id);
        session.setBrowserType("chromium");
        session.setStartUrl("https://test.shop.com/login");
        return session;
    }
}
