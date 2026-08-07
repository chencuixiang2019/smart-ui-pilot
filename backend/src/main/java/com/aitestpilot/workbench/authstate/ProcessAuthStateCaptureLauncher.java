package com.aitestpilot.workbench.authstate;

import com.aitestpilot.workbench.common.SensitiveProcessLogWriter;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
public class ProcessAuthStateCaptureLauncher implements AuthStateCaptureLauncher {

    private static final String RUNNER_RESOURCE = "/playwright/auth-state-capture.cjs";
    private final Map<String, Process> activeProcesses = new ConcurrentHashMap<String, Process>();

    @Override
    public AuthStateCaptureLaunch launch(AuthStateProfile profile, AuthStateArtifacts artifacts) {
        stop(profile.getId());
        File logFile = new File(resolveLogsDirectory(), "auth-state-" + profile.getId() + ".log");
        prepareFile(logFile);
        prepareArtifact(artifacts.getStorageState());
        prepareArtifact(artifacts.getSessionState());
        try {
            File runner = materializeRunner();
            File playwrightModule = resolvePlaywrightModule();
            List<String> command = buildCommand(runner, playwrightModule, profile, artifacts);
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(resolveFrontendDirectory());
            prepareEnvironment(builder.environment());
            builder.redirectErrorStream(true);
            Process process = builder.start();
            activeProcesses.put(profile.getId(), process);
            removeWhenFinished(profile.getId(), process);
            SensitiveProcessLogWriter.redirect(process, logFile,
                    artifacts.getStorageState().getAbsolutePath(), artifacts.getSessionState().getAbsolutePath());
            return new AuthStateCaptureLaunch(
                    "started",
                    SensitiveProcessLogWriter.redact(String.join(" ", command),
                            artifacts.getStorageState().getAbsolutePath(), artifacts.getSessionState().getAbsolutePath()),
                    "登录窗口已启动。请完成登录并关闭浏览器窗口，然后点击“验证登录态”。"
            );
        } catch (IOException error) {
            throw new IllegalStateException("无法启动 Playwright 登录态获取窗口: " + error.getMessage(), error);
        }
    }

    @Override
    public void stop(String profileId) {
        if (isBlank(profileId)) {
            return;
        }
        Process process = activeProcesses.remove(profileId);
        stopProcess(process);
    }

    @PreDestroy
    public void shutdown() {
        for (String profileId : new ArrayList<String>(activeProcesses.keySet())) {
            stop(profileId);
        }
    }

    private List<String> buildCommand(File runner, File playwrightModule, AuthStateProfile profile,
                                      AuthStateArtifacts artifacts) {
        List<String> command = new ArrayList<String>();
        command.add(resolveNodeCommand());
        command.add(runner.getAbsolutePath());
        command.add(playwrightModule.getAbsolutePath());
        command.add(artifacts.getStorageState().getAbsolutePath());
        command.add(artifacts.getSessionState().getAbsolutePath());
        command.add(defaultText(resolveChromiumChannel(), ""));
        command.add(resolveCurrentProcessId());
        command.add(profile.getLoginUrl());
        return command;
    }

    private void removeWhenFinished(String profileId, Process process) {
        Thread watcher = new Thread(() -> {
            try {
                process.waitFor();
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            } finally {
                activeProcesses.remove(profileId, process);
            }
        }, "auth-state-capture-" + profileId);
        watcher.setDaemon(true);
        watcher.start();
    }

    private void stopProcess(Process process) {
        if (process == null || !process.isAlive()) {
            return;
        }
        process.destroy();
        try {
            if (!process.waitFor(3, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor(1, TimeUnit.SECONDS);
            }
        } catch (InterruptedException error) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
        }
    }

    private String resolveCurrentProcessId() {
        String runtimeName = ManagementFactory.getRuntimeMXBean().getName();
        int separator = runtimeName.indexOf('@');
        String processId = separator < 0 ? runtimeName : runtimeName.substring(0, separator);
        return processId.matches("\\d+") ? processId : "0";
    }

    private File materializeRunner() throws IOException {
        File runtimeDirectory = new File(resolveProjectRoot(), ".aitestpilot/runtime");
        if (!runtimeDirectory.exists() && !runtimeDirectory.mkdirs()) {
            throw new IOException("无法创建 Playwright 运行目录");
        }
        File runner = new File(runtimeDirectory, "auth-state-capture.cjs");
        try (InputStream input = ProcessAuthStateCaptureLauncher.class.getResourceAsStream(RUNNER_RESOURCE)) {
            if (input == null) {
                throw new IOException("缺少登录态获取运行器");
            }
            try (FileOutputStream output = new FileOutputStream(runner, false)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) >= 0) {
                    output.write(buffer, 0, read);
                }
            }
        }
        return runner;
    }

    private File resolvePlaywrightModule() {
        File frontend = resolveFrontendDirectory();
        File[] local = new File[]{
                new File(frontend, "node_modules/playwright"),
                new File(frontend, "node_modules/playwright-core")
        };
        for (File candidate : local) {
            if (new File(candidate, "package.json").isFile()) {
                return candidate;
            }
        }
        File runtimes = new File(System.getProperty("user.home"),
                "AppData\\Local\\OpenAI\\Codex\\runtimes\\cua_node");
        File[] versions = runtimes.listFiles();
        if (versions != null) {
            for (File version : versions) {
                File candidate = new File(version, "bin\\node_modules\\playwright");
                if (new File(candidate, "package.json").isFile()) {
                    return candidate;
                }
            }
        }
        throw new IllegalStateException("Playwright Node module not found");
    }

    private String resolveNodeCommand() {
        String configured = firstText(System.getProperty("aitestpilot.node"), System.getenv("AI_TESTPILOT_NODE"));
        if (!isBlank(configured)) {
            return configured.trim();
        }
        String path = firstText(System.getenv("PATH"), System.getenv("Path"));
        if (!isBlank(path)) {
            for (String directory : path.split(File.pathSeparator)) {
                File candidate = new File(directory, isWindows() ? "node.exe" : "node");
                if (candidate.isFile()) {
                    return candidate.getAbsolutePath();
                }
            }
        }
        return isWindows() ? "node.exe" : "node";
    }

    private String resolveChromiumChannel() {
        String configured = firstText(System.getProperty("aitestpilot.playwright.channel"),
                System.getenv("AI_TESTPILOT_PLAYWRIGHT_CHANNEL"));
        if (!isBlank(configured)) {
            return "none".equalsIgnoreCase(configured) ? "" : configured.trim();
        }
        if (isWindows() && new File("C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe").isFile()) {
            return "chrome";
        }
        if (isWindows() && new File("C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe").isFile()) {
            return "msedge";
        }
        return "";
    }

    private void prepareEnvironment(Map<String, String> environment) {
        for (String key : new ArrayList<String>(environment.keySet())) {
            String upper = key.toUpperCase();
            if (upper.startsWith("CODEX_") || upper.startsWith("OPENAI_CODEX_")
                    || "NODE_OPTIONS".equals(upper)) {
                environment.remove(key);
            }
        }
        environment.put("HTTP_PROXY", "");
        environment.put("HTTPS_PROXY", "");
        environment.put("ALL_PROXY", "");
    }

    private File resolveFrontendDirectory() {
        String configured = firstText(System.getProperty("aitestpilot.frontend.dir"),
                System.getenv("AI_TESTPILOT_FRONTEND_DIR"));
        return isBlank(configured) ? new File(resolveProjectRoot(), "frontend") : new File(configured);
    }

    private File resolveLogsDirectory() {
        File logs = new File(resolveProjectRoot(), "logs");
        if (!logs.exists() && !logs.mkdirs()) {
            throw new IllegalStateException("无法创建登录态日志目录");
        }
        return logs;
    }

    private File resolveProjectRoot() {
        File current = new File(System.getProperty("user.dir"));
        return "backend".equalsIgnoreCase(current.getName()) && current.getParentFile() != null
                ? current.getParentFile() : current;
    }

    private void prepareFile(File file) {
        prepareParent(file);
        try {
            Files.deleteIfExists(file.toPath());
        } catch (IOException error) {
            throw new IllegalStateException("无法重置登录态日志文件", error);
        }
    }

    private void prepareArtifact(File file) {
        prepareParent(file);
        try {
            Files.deleteIfExists(file.toPath());
        } catch (IOException error) {
            throw new IllegalStateException("无法清理候选登录态文件", error);
        }
    }

    private void prepareParent(File file) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("无法创建登录态文件目录");
        }
    }

    private String firstText(String primary, String fallback) {
        return isBlank(primary) ? fallback : primary;
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
