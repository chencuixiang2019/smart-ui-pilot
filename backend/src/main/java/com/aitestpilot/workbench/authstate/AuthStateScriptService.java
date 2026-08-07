package com.aitestpilot.workbench.authstate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

@Service
public class AuthStateScriptService {

    private static final int MAX_SCRIPT_BYTES = 1024 * 1024;

    private final AuthStateScriptRunner runner;
    private final File scriptDirectory;

    public AuthStateScriptService(AuthStateScriptRunner runner,
                                  @Value("${aitestpilot.auth-state.script-dir:}") String configuredDirectory) {
        this.runner = runner;
        this.scriptDirectory = resolveDirectory(configuredDirectory);
        ensureDirectory(scriptDirectory);
    }

    public String store(String id, MultipartFile upload) {
        requireSafeId(id);
        if (upload == null || upload.isEmpty()) {
            throw new IllegalArgumentException("请选择 Playwright Python .py 登录脚本");
        }
        String fileName = defaultText(upload.getOriginalFilename(), "login.py");
        if (!fileName.toLowerCase().endsWith(".py")) {
            throw new IllegalArgumentException("登录脚本仅支持 .py 文件");
        }
        if (upload.getSize() > MAX_SCRIPT_BYTES) {
            throw new IllegalArgumentException("登录脚本不能超过 1 MB");
        }
        try {
            byte[] content = upload.getBytes();
            String source = new String(content, StandardCharsets.UTF_8);
            validateContract(source);
            File target = scriptFile(id);
            File temporary = new File(scriptDirectory, id + ".py.tmp");
            Files.write(temporary.toPath(), content);
            Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return new File(fileName).getName();
        } catch (IOException error) {
            throw new IllegalStateException("无法保存登录脚本: " + error.getMessage(), error);
        }
    }

    public AuthStateScriptExecution execute(AuthStateProfile profile, AuthStateArtifacts artifacts) {
        File script = scriptFile(profile.getId());
        if (!script.isFile()) {
            return AuthStateScriptExecution.failed("请先上传登录脚本");
        }
        return runner.execute(profile, script, artifacts);
    }

    public void delete(String id) {
        try {
            Files.deleteIfExists(scriptFile(id).toPath());
        } catch (IOException error) {
            throw new IllegalStateException("无法删除登录脚本: " + error.getMessage(), error);
        }
    }

    File scriptFile(String id) {
        requireSafeId(id);
        return new File(scriptDirectory, id + ".py");
    }

    private void validateContract(String source) {
        String normalized = source.toLowerCase();
        if (!normalized.contains("playwright")) {
            throw new IllegalArgumentException("脚本必须是完整的 Playwright Python 登录脚本");
        }
        if (normalized.contains("async_playwright")) {
            throw new IllegalArgumentException("暂不支持 async_playwright，请导入 sync_playwright 登录脚本");
        }
    }

    private File resolveDirectory(String configuredDirectory) {
        if (!isBlank(configuredDirectory)) {
            return new File(configuredDirectory.trim());
        }
        File current = new File(System.getProperty("user.dir"));
        File root = "backend".equalsIgnoreCase(current.getName()) && current.getParentFile() != null
                ? current.getParentFile() : current;
        return new File(new File(root, ".aitestpilot"), "auth-state-scripts");
    }

    private void ensureDirectory(File directory) {
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("无法创建登录脚本目录");
        }
    }

    private void requireSafeId(String id) {
        if (isBlank(id) || !id.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("invalid auth state id");
        }
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
