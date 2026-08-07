package com.aitestpilot.workbench.authstate;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class ProcessAuthStateScriptRunner implements AuthStateScriptRunner {

    private static final String WRAPPER_RESOURCE = "/playwright/auth-state-script-wrapper.py";

    @Override
    public AuthStateScriptExecution execute(AuthStateProfile profile, File scriptFile,
                                            AuthStateArtifacts artifacts) {
        File wrapper;
        try {
            wrapper = materializeWrapper();
        } catch (IOException error) {
            return AuthStateScriptExecution.failed("无法准备登录脚本运行器: " + error.getMessage());
        }
        ProcessBuilder builder = new ProcessBuilder(buildCommand(wrapper, scriptFile));
        builder.directory(scriptFile.getParentFile());
        prepareEnvironment(builder.environment(), artifacts);
        builder.redirectErrorStream(true);
        try {
            Process process = builder.start();
            discardOutput(process);
            int timeout = Math.max(10, profile.getTimeoutSeconds());
            if (!process.waitFor(timeout, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return AuthStateScriptExecution.failed("登录脚本执行超时");
            }
            if (process.exitValue() != 0) {
                return AuthStateScriptExecution.failed("登录脚本执行失败，退出码 " + process.exitValue());
            }
            if (!artifacts.getStorageState().isFile()) {
                return AuthStateScriptExecution.failed("登录脚本未生成 Storage State");
            }
            return AuthStateScriptExecution.success();
        } catch (IOException error) {
            return AuthStateScriptExecution.failed("无法启动登录脚本: " + error.getMessage());
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return AuthStateScriptExecution.failed("登录脚本执行被中断");
        }
    }

    private List<String> buildCommand(File wrapper, File scriptFile) {
        List<String> command = new ArrayList<String>();
        command.add(resolvePythonCommand());
        command.add(wrapper.getAbsolutePath());
        command.add(scriptFile.getAbsolutePath());
        return command;
    }

    private File materializeWrapper() throws IOException {
        File runtimeDirectory = new File(resolveProjectRoot(), ".aitestpilot/runtime");
        if (!runtimeDirectory.exists() && !runtimeDirectory.mkdirs()) {
            throw new IOException("无法创建 Playwright 运行目录");
        }
        File wrapper = new File(runtimeDirectory, "auth-state-script-wrapper.py");
        try (InputStream input = ProcessAuthStateScriptRunner.class.getResourceAsStream(WRAPPER_RESOURCE)) {
            if (input == null) {
                throw new IOException("缺少登录脚本运行器");
            }
            try (FileOutputStream output = new FileOutputStream(wrapper, false)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) >= 0) {
                    output.write(buffer, 0, read);
                }
            }
        }
        return wrapper;
    }

    private void prepareEnvironment(Map<String, String> environment, AuthStateArtifacts artifacts) {
        environment.put("AITP_STORAGE_STATE_PATH", artifacts.getStorageState().getAbsolutePath());
        environment.put("AITP_SESSION_STATE_PATH", artifacts.getSessionState().getAbsolutePath());
        environment.put("PYTHONUNBUFFERED", "1");
    }

    private void discardOutput(Process process) {
        Thread thread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                while (reader.readLine() != null) {
                    // Uploaded script output may contain credentials and is intentionally not persisted.
                }
            } catch (IOException ignored) {
                // Process exit status remains authoritative.
            }
        }, "aitestpilot-auth-script-output");
        thread.setDaemon(true);
        thread.start();
    }

    private String resolvePythonCommand() {
        String configured = System.getProperty("aitestpilot.python");
        if (isBlank(configured)) {
            configured = System.getenv("AI_TESTPILOT_PYTHON");
        }
        if (!isBlank(configured)) {
            return configured.trim();
        }
        return isWindows() ? "py" : "python3";
    }

    private File resolveProjectRoot() {
        File current = new File(System.getProperty("user.dir"));
        return "backend".equalsIgnoreCase(current.getName()) && current.getParentFile() != null
                ? current.getParentFile() : current;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
