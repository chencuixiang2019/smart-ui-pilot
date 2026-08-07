package com.aitestpilot.workbench.authstate;

import com.aitestpilot.workbench.common.SensitiveProcessLogWriter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class ProcessAuthStateValidator implements AuthStateValidator {

    private static final String RUNNER_RESOURCE = "/playwright/auth-state-validate.cjs";

    private final ObjectMapper objectMapper;

    public ProcessAuthStateValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public AuthStateValidation validate(AuthStateProfile profile, AuthStateArtifacts artifacts) {
        File resultFile = new File(artifacts.getStorageState().getParentFile(),
                profile.getId() + ".validation-result.json");
        File logFile = new File(resolveLogsDirectory(), "auth-state-validation-" + profile.getId() + ".log");
        try {
            Files.deleteIfExists(resultFile.toPath());
            Files.deleteIfExists(logFile.toPath());
            File runner = materializeRunner();
            File playwrightModule = resolvePlaywrightModule();
            List<String> command = buildCommand(runner, playwrightModule, profile, artifacts, resultFile);
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(resolveFrontendDirectory());
            prepareEnvironment(builder.environment());
            builder.redirectErrorStream(true);
            Process process = builder.start();
            SensitiveProcessLogWriter.redirect(process, logFile,
                    artifacts.getStorageState().getAbsolutePath(),
                    artifacts.getSessionState().getAbsolutePath(),
                    resultFile.getAbsolutePath());
            int timeout = Math.max(10, profile.getTimeoutSeconds()) + 15;
            if (!process.waitFor(timeout, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return AuthStateValidation.failed("timeout", "登录态验证超时", profile.getValidateUrl());
            }
            if (!resultFile.isFile()) {
                return AuthStateValidation.failed("runtime", "登录态验证进程未返回结果", profile.getValidateUrl());
            }
            return parseResult(resultFile);
        } catch (Exception error) {
            return AuthStateValidation.failed("runtime", "无法执行登录态验证：" + safeMessage(error),
                    profile.getValidateUrl());
        } finally {
            try {
                Files.deleteIfExists(resultFile.toPath());
            } catch (IOException ignored) {
                // The next validation run clears stale result files before launch.
            }
        }
    }

    private List<String> buildCommand(File runner, File playwrightModule, AuthStateProfile profile,
                                      AuthStateArtifacts artifacts, File resultFile) {
        List<String> command = new ArrayList<String>();
        command.add(resolveNodeCommand());
        command.add(runner.getAbsolutePath());
        command.add(playwrightModule.getAbsolutePath());
        command.add(artifacts.getStorageState().getAbsolutePath());
        command.add(artifacts.getSessionState().isFile() ? artifacts.getSessionState().getAbsolutePath() : "");
        command.add(defaultText(resolveChromiumChannel(), ""));
        command.add(profile.getLoginUrl());
        command.add(profile.getValidateUrl());
        command.add(defaultText(profile.getSuccessSelector(), ""));
        command.add(String.valueOf(Math.max(10, profile.getTimeoutSeconds())));
        command.add(resultFile.getAbsolutePath());
        return command;
    }

    private AuthStateValidation parseResult(File resultFile) throws IOException {
        JsonNode result = objectMapper.readTree(resultFile);
        if (result == null || !result.isObject()) {
            return AuthStateValidation.failed("runtime", "登录态验证结果格式无效", "");
        }
        String finalUrl = result.path("finalUrl").asText("");
        if (result.path("valid").asBoolean(false)) {
            return AuthStateValidation.success(finalUrl);
        }
        return AuthStateValidation.failed(
                result.path("stage").asText("unknown"),
                result.path("message").asText("登录态验证失败"),
                finalUrl);
    }

    private File materializeRunner() throws IOException {
        File runtimeDirectory = new File(resolveProjectRoot(), ".aitestpilot/runtime");
        if (!runtimeDirectory.exists() && !runtimeDirectory.mkdirs()) {
            throw new IOException("无法创建 Playwright 运行目录");
        }
        File runner = new File(runtimeDirectory, "auth-state-validate.cjs");
        try (InputStream input = ProcessAuthStateValidator.class.getResourceAsStream(RUNNER_RESOURCE)) {
            if (input == null) {
                throw new IOException("缺少登录态验证运行器");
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
        File[] candidates = new File[]{
                new File(frontend, "node_modules/playwright"),
                new File(frontend, "node_modules/playwright-core")
        };
        for (File candidate : candidates) {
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

    private void prepareEnvironment(Map<String, String> environment) {
        environment.put("HTTP_PROXY", "");
        environment.put("HTTPS_PROXY", "");
        environment.put("ALL_PROXY", "");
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

    private File resolveFrontendDirectory() {
        String configured = firstText(System.getProperty("aitestpilot.frontend.dir"),
                System.getenv("AI_TESTPILOT_FRONTEND_DIR"));
        return isBlank(configured) ? new File(resolveProjectRoot(), "frontend") : new File(configured);
    }

    private File resolveLogsDirectory() {
        File logs = new File(resolveProjectRoot(), "logs");
        if (!logs.exists() && !logs.mkdirs()) {
            throw new IllegalStateException("无法创建登录态验证日志目录");
        }
        return logs;
    }

    private File resolveProjectRoot() {
        File current = new File(System.getProperty("user.dir"));
        return "backend".equalsIgnoreCase(current.getName()) && current.getParentFile() != null
                ? current.getParentFile() : current;
    }

    private String safeMessage(Exception error) {
        return isBlank(error.getMessage()) ? error.getClass().getSimpleName() : error.getMessage();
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
