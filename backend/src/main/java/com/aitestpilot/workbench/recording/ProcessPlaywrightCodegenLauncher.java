package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.common.SensitiveProcessLogWriter;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
public class ProcessPlaywrightCodegenLauncher implements PlaywrightCodegenLauncher {

    private final Map<String, Process> activeProcesses = new ConcurrentHashMap<String, Process>();

    @Override
    public CodegenLaunch launch(RecordingSession session) {
        File frontendDir = resolveFrontendDir();
        String launchKey = session.getId() + "-" + System.currentTimeMillis();
        File logFile = resolveLogFile(launchKey);
        File outputFile = resolveCodegenOutputFile(launchKey);
        prepareLogFile(logFile);
        prepareOutputFile(outputFile);

        List<String> command = buildCommand(frontendDir, session, outputFile);
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(frontendDir);
        prepareEnvironment(builder.environment());
        builder.redirectErrorStream(true);

        try {
            // Direct node.exe execution avoids the separate console allocated by playwright.cmd on Windows.
            Process process = builder.start();
            SensitiveProcessLogWriter.redirect(process, logFile,
                    session.rawAuthStatePath(), session.rawAuthSessionStatePath());
            activeProcesses.put(session.getId(), process);
            return CodegenLaunch.started(
                    "playwright-codegen://record/" + session.getId(),
                    SensitiveProcessLogWriter.redact(printableCommand(command),
                            session.rawAuthStatePath(), session.rawAuthSessionStatePath()),
                    "Playwright codegen 已启动，请在浏览器与 Inspector 中完成录制。原稿："
                            + outputFile.getAbsolutePath() + "，日志：" + logFile.getAbsolutePath(),
                    outputFile.getAbsolutePath()
            );
        } catch (IOException error) {
            throw new IllegalStateException("Unable to launch Playwright codegen: " + error.getMessage(), error);
        }
    }

    @Override
    public void stop(RecordingSession session) {
        if (session == null) {
            return;
        }
        Process process = activeProcesses.remove(session.getId());
        if (process == null) {
            return;
        }
        process.destroy();
        try {
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor(2, TimeUnit.SECONDS);
            }
        } catch (InterruptedException error) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
        }
    }

    private List<String> buildCommand(File frontendDir, RecordingSession session) {
        return buildCommand(frontendDir, session, resolveCodegenOutputFile(session.getId()));
    }

    private List<String> buildCommand(File frontendDir, RecordingSession session, File outputFile) {
        File cli = resolvePlaywrightCli(frontendDir);
        if (!isBlank(session.rawAuthSessionStatePath())
                && new File(session.rawAuthSessionStatePath()).isFile()) {
            return buildAuthenticatedCommand(cli, session, outputFile);
        }
        List<String> command = new ArrayList<String>();
        command.add(resolveNodeCommand(cli));
        command.add(cli.getAbsolutePath());
        command.add("codegen");
        command.add("--browser");
        String browserType = defaultText(session.getBrowserType(), "chromium").toLowerCase();
        command.add(browserType);
        String channel = resolveChromiumChannel(browserType);
        if (!isBlank(channel)) {
            command.add("--channel");
            command.add(channel);
        }
        command.add("--target");
        command.add("python-pytest");
        command.add("--output");
        command.add(outputFile.getAbsolutePath());
        if (!isBlank(session.rawAuthStatePath())) {
            command.add("--load-storage");
            command.add(session.rawAuthStatePath());
        }
        command.add(session.getStartUrl());
        return command;
    }

    private List<String> buildAuthenticatedCommand(File cli, RecordingSession session, File outputFile) {
        File runner = materializeAuthenticatedRunner();
        List<String> command = new ArrayList<String>();
        command.add(resolveNodeCommand(cli));
        command.add(runner.getAbsolutePath());
        command.add(cli.getParentFile().getAbsolutePath());
        String browserType = defaultText(session.getBrowserType(), "chromium").toLowerCase();
        command.add(browserType);
        command.add(defaultText(resolveChromiumChannel(browserType), ""));
        command.add(outputFile.getAbsolutePath());
        command.add(session.rawAuthStatePath());
        command.add(session.rawAuthSessionStatePath());
        command.add(session.getStartUrl());
        return command;
    }

    private File materializeAuthenticatedRunner() {
        File runtimeDirectory = new File(resolveProjectRoot(), ".aitestpilot/runtime");
        if (!runtimeDirectory.exists() && !runtimeDirectory.mkdirs()) {
            throw new IllegalStateException("Unable to create Playwright runtime directory");
        }
        File runner = new File(runtimeDirectory, "authenticated-codegen.cjs");
        try (InputStream input = ProcessPlaywrightCodegenLauncher.class
                .getResourceAsStream("/playwright/authenticated-codegen.cjs")) {
            if (input == null) {
                throw new IllegalStateException("Authenticated Playwright recorder is missing");
            }
            try (FileOutputStream output = new FileOutputStream(runner, false)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) >= 0) {
                    output.write(buffer, 0, read);
                }
            }
            return runner;
        } catch (IOException error) {
            throw new IllegalStateException("Unable to prepare authenticated Playwright recorder: "
                    + error.getMessage(), error);
        }
    }

    private File resolvePlaywrightCli(File frontendDir) {
        File localCli = localPlaywrightCli(frontendDir);
        if (localCli != null) {
            return localCli;
        }
        File configuredCli = configuredPlaywrightCli();
        if (configuredCli != null) {
            return requireJavascriptCli(configuredCli);
        }
        File bundledCli = bundledPlaywrightCli();
        if (bundledCli != null) {
            return bundledCli;
        }
        throw new IllegalStateException("Playwright JavaScript CLI not found. Install playwright, or set PLAYWRIGHT_CLI_PATH to cli.js.");
    }

    private File localPlaywrightCli(File frontendDir) {
        File[] candidates = new File[]{
                new File(frontendDir, "node_modules/playwright/cli.js"),
                new File(frontendDir, "node_modules/@playwright/test/cli.js"),
                new File(frontendDir, "node_modules/playwright-core/cli.js")
        };
        for (File candidate : candidates) {
            if (candidate.exists()) {
                return candidate;
            }
        }
        return null;
    }

    private File requireJavascriptCli(File cli) {
        if (!cli.getName().toLowerCase().endsWith(".js")) {
            throw new IllegalStateException("PLAYWRIGHT_CLI_PATH must reference a JavaScript cli.js file, not a .cmd wrapper.");
        }
        return cli;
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

    private File resolveProjectRoot() {
        File current = new File(System.getProperty("user.dir"));
        return "backend".equalsIgnoreCase(current.getName()) && current.getParentFile() != null
                ? current.getParentFile() : current;
    }

    private File resolveLogsDir() {
        File backendDir = new File(System.getProperty("user.dir"));
        File projectRoot = backendDir.getParentFile();
        File logsDir = projectRoot == null ? new File("logs") : new File(projectRoot, "logs");
        if (!logsDir.exists() && !logsDir.mkdirs()) {
            throw new IllegalStateException("Unable to create logs directory: " + logsDir.getAbsolutePath());
        }
        return logsDir;
    }

    private File resolveLogFile(String launchKey) {
        return new File(resolveLogsDir(), "codegen-" + launchKey + ".log");
    }

    private File resolveCodegenOutputFile(String launchKey) {
        return new File(resolveLogsDir(), "codegen-" + launchKey + ".py");
    }

    private void prepareLogFile(File logFile) {
        prepareParentDirectory(logFile, "log");
        if (logFile.exists() && !logFile.delete()) {
            throw new IllegalStateException("Unable to reset codegen log file: " + logFile.getAbsolutePath());
        }
    }

    private void prepareOutputFile(File outputFile) {
        prepareParentDirectory(outputFile, "output");
        if (outputFile.exists() && !outputFile.delete()) {
            throw new IllegalStateException("Unable to reset codegen output file: " + outputFile.getAbsolutePath());
        }
    }

    private void prepareParentDirectory(File file, String type) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Unable to create codegen " + type + " directory: " + parent.getAbsolutePath());
        }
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

    private String resolveNodeCommand(File cli) {
        String configuredNode = configuredNodeCommand();
        if (!isBlank(configuredNode)) {
            return configuredNode;
        }
        File pathNode = pathNodeCommand();
        if (pathNode != null) {
            return pathNode.getAbsolutePath();
        }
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

    private String configuredNodeCommand() {
        String configured = System.getProperty("aitestpilot.node");
        if (isBlank(configured)) {
            configured = System.getenv("AI_TESTPILOT_NODE");
        }
        return isBlank(configured) ? null : configured.trim();
    }

    private File pathNodeCommand() {
        String path = System.getenv("PATH");
        if (isBlank(path)) {
            path = System.getenv("Path");
        }
        if (isBlank(path)) {
            return null;
        }
        String executableName = isWindows() ? "node.exe" : "node";
        String[] directories = path.split(File.pathSeparator);
        for (String directory : directories) {
            if (isBlank(directory)) {
                continue;
            }
            File candidate = new File(directory, executableName);
            if (candidate.exists()) {
                return candidate;
            }
        }
        return null;
    }

    private void prepareEnvironment(Map<String, String> environment) {
        normalizePathEnvironment(environment);
        removeEnvironmentKeyPrefix(environment, "CODEX_");
        removeEnvironmentKeyPrefix(environment, "OPENAI_CODEX_");
        removeEnvironmentKeyIgnoreCase(environment, "CARGO_NET_OFFLINE");
        removeEnvironmentKeyIgnoreCase(environment, "GIT_ALLOW_PROTOCOLS");
        removeEnvironmentKeyIgnoreCase(environment, "GIT_HTTP_PROXY");
        removeEnvironmentKeyIgnoreCase(environment, "GIT_HTTPS_PROXY");
        removeEnvironmentKeyIgnoreCase(environment, "GIT_SSH_COMMAND");
        removeEnvironmentKeyIgnoreCase(environment, "NODE_OPTIONS");
        putCleanEnvironmentValue(environment, "HTTP_PROXY", "");
        putCleanEnvironmentValue(environment, "HTTPS_PROXY", "");
        putCleanEnvironmentValue(environment, "ALL_PROXY", "");
        putCleanEnvironmentValue(environment, "NPM_CONFIG_YES", "true");
    }

    private void normalizePathEnvironment(Map<String, String> environment) {
        String pathValue = null;
        for (String key : new ArrayList<String>(environment.keySet())) {
            if ("PATH".equalsIgnoreCase(key)) {
                String value = environment.get(key);
                if ("Path".equals(key) && !isBlank(value)) {
                    pathValue = value;
                    break;
                }
                if (isBlank(pathValue) && !isBlank(value)) {
                    pathValue = value;
                }
            }
        }
        removeEnvironmentKeyIgnoreCase(environment, "PATH");
        String sanitizedPath = sanitizePath(pathValue);
        if (!isBlank(sanitizedPath)) {
            environment.put("Path", sanitizedPath);
        }
    }

    private void putCleanEnvironmentValue(Map<String, String> environment, String key, String value) {
        removeEnvironmentKeyIgnoreCase(environment, key);
        environment.put(key, value);
    }

    private void removeEnvironmentKeyIgnoreCase(Map<String, String> environment, String key) {
        for (String existingKey : new ArrayList<String>(environment.keySet())) {
            if (existingKey.equalsIgnoreCase(key)) {
                environment.remove(existingKey);
            }
        }
    }

    private void removeEnvironmentKeyPrefix(Map<String, String> environment, String prefix) {
        for (String existingKey : new ArrayList<String>(environment.keySet())) {
            if (existingKey.toUpperCase().startsWith(prefix.toUpperCase())) {
                environment.remove(existingKey);
            }
        }
    }

    private String sanitizePath(String pathValue) {
        if (isBlank(pathValue)) {
            return pathValue;
        }
        StringBuilder sanitized = new StringBuilder();
        String[] entries = pathValue.split(File.pathSeparator);
        for (String entry : entries) {
            if (isBlank(entry) || isCodexSandboxPath(entry)) {
                continue;
            }
            if (sanitized.length() > 0) {
                sanitized.append(File.pathSeparator);
            }
            sanitized.append(entry);
        }
        return sanitized.toString();
    }

    private boolean isCodexSandboxPath(String entry) {
        String normalized = entry.toLowerCase().replace('/', '\\');
        return normalized.contains("\\.sbx-denybin")
                || normalized.contains("\\.codex\\tmp\\arg0")
                || normalized.contains("\\openai\\codex\\bin")
                || normalized.contains("openai.codex_");
    }

    private String resolveChromiumChannel(String browserType) {
        if (!"chromium".equals(browserType)) {
            return null;
        }
        String configured = System.getProperty("aitestpilot.playwright.channel");
        if (isBlank(configured)) {
            configured = System.getenv("AI_TESTPILOT_PLAYWRIGHT_CHANNEL");
        }
        String normalized = defaultText(configured, "");
        if ("none".equalsIgnoreCase(normalized) || "false".equalsIgnoreCase(normalized)) {
            return null;
        }
        if (!isBlank(normalized)) {
            return normalized.trim();
        }
        if (!isWindows()) {
            return null;
        }
        if (existsAny(
                "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
                "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe")) {
            return "chrome";
        }
        if (existsAny(
                "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
                "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe")) {
            return "msedge";
        }
        return null;
    }

    private boolean existsAny(String... paths) {
        for (String path : paths) {
            if (new File(path).exists()) {
                return true;
            }
        }
        return false;
    }

    private String printableCommand(List<String> command) {
        StringBuilder builder = new StringBuilder();
        boolean redactNextPart = false;
        for (String part : command) {
            if (builder.length() > 0) {
                builder.append(" ");
            }
            builder.append(redactNextPart ? "[AUTH_STATE_PATH]" : part);
            redactNextPart = "--load-storage".equals(part);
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
