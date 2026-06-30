package com.aitestpilot.workbench.recording;

import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class ProcessPlaywrightCodegenLauncher implements PlaywrightCodegenLauncher {

    @Override
    public CodegenLaunch launch(RecordingSession session) {
        File frontendDir = resolveFrontendDir();
        File logFile = resolveLogFile(session.getId());
        List<String> command = buildCommand(frontendDir, session);

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(frontendDir);
        builder.environment().put("HTTP_PROXY", "");
        builder.environment().put("HTTPS_PROXY", "");
        builder.environment().put("ALL_PROXY", "");
        builder.environment().put("NPM_CONFIG_YES", "true");
        builder.redirectErrorStream(true);
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(logFile));

        try {
            builder.start();
            return CodegenLaunch.started(
                    "playwright-codegen://record/" + session.getId() + "?url=" + session.getStartUrl(),
                    printableCommand(command),
                    "Playwright codegen 已请求启动，日志：" + logFile.getAbsolutePath()
            );
        } catch (IOException error) {
            throw new IllegalStateException("Unable to launch Playwright codegen: " + error.getMessage(), error);
        }
    }

    private List<String> buildCommand(File frontendDir, RecordingSession session) {
        List<String> command = new ArrayList<String>();
        File localPlaywright = new File(frontendDir, isWindows()
                ? "node_modules\\.bin\\playwright.cmd"
                : "node_modules/.bin/playwright");
        if (localPlaywright.exists()) {
            command.add(localPlaywright.getAbsolutePath());
        } else if (configuredPlaywrightCli() != null) {
            addCliCommand(command, configuredPlaywrightCli());
        } else if (pathPlaywrightCli() != null) {
            command.add(pathPlaywrightCli().getAbsolutePath());
        } else if (bundledPlaywrightCli() != null) {
            addCliCommand(command, bundledPlaywrightCli());
        } else {
            throw new IllegalStateException("Playwright CLI not found. Install it under frontend with npm install -D playwright, or set PLAYWRIGHT_CLI_PATH.");
        }
        command.add("codegen");
        command.add("--browser");
        command.add(defaultText(session.getBrowserType(), "chromium"));
        command.add(session.getStartUrl());
        return command;
    }

    private File resolveFrontendDir() {
        String configured = System.getProperty("aitestpilot.frontend.dir");
        if (isBlank(configured)) {
            configured = System.getenv("AI_TESTPILOT_FRONTEND_DIR");
        }
        if (!isBlank(configured)) {
            return new File(configured);
        }
        File backendDir = new File(System.getProperty("user.dir"));
        File projectRoot = backendDir.getParentFile();
        return projectRoot == null ? new File("frontend") : new File(projectRoot, "frontend");
    }

    private File resolveLogFile(String recordingId) {
        File backendDir = new File(System.getProperty("user.dir"));
        File projectRoot = backendDir.getParentFile();
        File logsDir = projectRoot == null ? new File("logs") : new File(projectRoot, "logs");
        if (!logsDir.exists() && !logsDir.mkdirs()) {
            throw new IllegalStateException("Unable to create logs directory: " + logsDir.getAbsolutePath());
        }
        return new File(logsDir, "codegen-" + recordingId + ".log");
    }

    private File configuredPlaywrightCli() {
        String configured = System.getProperty("aitestpilot.playwright.cli");
        if (isBlank(configured)) {
            configured = System.getenv("PLAYWRIGHT_CLI_PATH");
        }
        if (isBlank(configured)) {
            return null;
        }
        File file = new File(configured);
        return file.exists() ? file : null;
    }

    private File pathPlaywrightCli() {
        String path = System.getenv("PATH");
        if (isBlank(path)) {
            return null;
        }
        String[] executableNames = isWindows()
                ? new String[]{"playwright.cmd", "playwright.exe", "playwright"}
                : new String[]{"playwright"};
        String[] directories = path.split(File.pathSeparator);
        for (String directory : directories) {
            if (isBlank(directory)) {
                continue;
            }
            for (String executableName : executableNames) {
                File candidate = new File(directory, executableName);
                if (candidate.exists()) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private File bundledPlaywrightCli() {
        File runtimesDir = new File(System.getProperty("user.home"),
                "AppData\\Local\\OpenAI\\Codex\\runtimes\\cua_node");
        File[] runtimes = runtimesDir.listFiles();
        if (runtimes == null) {
            return null;
        }
        for (File runtime : runtimes) {
            File candidate = new File(runtime, "bin\\node_modules\\playwright\\cli.js");
            if (candidate.exists()) {
                return candidate;
            }
        }
        return null;
    }

    private void addCliCommand(List<String> command, File cli) {
        if (cli.getName().endsWith(".js")) {
            command.add(resolveNodeCommand(cli));
        }
        command.add(cli.getAbsolutePath());
    }

    private String resolveNodeCommand(File cli) {
        File binDir = cli.getParentFile() == null
                ? null
                : cli.getParentFile().getParentFile() == null
                ? null
                : cli.getParentFile().getParentFile().getParentFile();
        if (binDir != null) {
            File bundledNode = new File(binDir, isWindows() ? "node.exe" : "node");
            if (bundledNode.exists()) {
                return bundledNode.getAbsolutePath();
            }
        }
        return isWindows() ? "node.exe" : "node";
    }

    private String printableCommand(List<String> command) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < command.size(); i++) {
            if (i > 0) {
                builder.append(" ");
            }
            builder.append(command.get(i));
        }
        return builder.toString();
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }
}
