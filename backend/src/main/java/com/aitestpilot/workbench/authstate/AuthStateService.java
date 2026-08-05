package com.aitestpilot.workbench.authstate;

import com.aitestpilot.workbench.data.DataManagementService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class AuthStateService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Map<String, AuthStateProfile> profiles = new LinkedHashMap<String, AuthStateProfile>();
    private final AtomicInteger sequence = new AtomicInteger(1000);
    private final AuthStateCaptureLauncher captureLauncher;
    private final AuthStateValidator authStateValidator;
    private final AuthStateScriptService authStateScriptService;
    private final DataManagementService dataManagementService;
    private final ObjectMapper objectMapper;
    private final File stateDirectory;
    private final File metadataFile;

    public AuthStateService(AuthStateCaptureLauncher captureLauncher,
                            AuthStateValidator authStateValidator,
                            AuthStateScriptService authStateScriptService,
                            DataManagementService dataManagementService,
                            ObjectMapper objectMapper,
                            @Value("${aitestpilot.auth-state.dir:}") String configuredDirectory) {
        this.captureLauncher = captureLauncher;
        this.authStateValidator = authStateValidator;
        this.authStateScriptService = authStateScriptService;
        this.dataManagementService = dataManagementService;
        this.objectMapper = objectMapper;
        this.stateDirectory = resolveStateDirectory(configuredDirectory);
        this.metadataFile = new File(stateDirectory, "profiles.json");
        ensureDirectory(stateDirectory);
        loadProfiles();
    }

    public synchronized List<AuthStateProfile> list() {
        List<AuthStateProfile> result = new ArrayList<AuthStateProfile>();
        List<AuthStateProfile> newestFirst = new ArrayList<AuthStateProfile>(profiles.values());
        Collections.reverse(newestFirst);
        for (AuthStateProfile profile : newestFirst) {
            refreshAvailability(profile);
            result.add(copy(profile));
        }
        return result;
    }

    public synchronized AuthStateProfile ownershipSnapshot(String id) {
        AuthStateProfile profile = profiles.get(id);
        if (profile == null) {
            throw new IllegalArgumentException("Auth state not found: " + id);
        }
        return copy(profile);
    }

    public synchronized AuthStateProfile create(AuthStateProfileRequest request) {
        validateRequest(request);
        String id;
        do {
            id = "auth_" + sequence.incrementAndGet();
        } while (profiles.containsKey(id));

        AuthStateProfile profile = new AuthStateProfile();
        profile.setId(id);
        profile.setName(request.getName().trim());
        profile.setAppId(request.getAppId().trim());
        profile.setAppName(dataManagementService.applicationLabel(profile.getAppId()));
        profile.setEnvId(request.getEnvId().trim());
        profile.setEnvName(dataManagementService.environmentLabel(profile.getEnvId()));
        profile.setRole(defaultText(request.getRole(), "普通用户"));
        profile.setLoginUrl(request.getLoginUrl().trim());
        profile.setValidateUrl(defaultText(request.getValidateUrl(), request.getLoginUrl()));
        profile.setCaptureMode(normalizeCaptureMode(request.getCaptureMode()));
        profile.setSuccessSelector(defaultText(request.getSuccessSelector(), ""));
        profile.setTimeoutSeconds(normalizeTimeout(request.getTimeoutSeconds()));
        profile.setStatus("draft");
        profile.setStatusTone("gray");
        profile.setVersion(0);
        profile.setStateAvailable(false);
        profile.setCaptureMessage("尚未获取登录态");
        profile.setCreatedAt(now());
        profile.setUpdatedAt(profile.getCreatedAt());
        profile.setStatePath(stateFile(id).getAbsolutePath());
        profile.setSessionStatePath(null);
        profiles.put(id, profile);
        persistProfiles();
        return copy(profile);
    }

    public synchronized AuthStateProfile capture(String id) {
        AuthStateProfile profile = profile(id);
        if ("disabled".equals(profile.getStatus())) {
            throw new IllegalStateException("登录态已禁用，请先启用后再重新获取");
        }
        requireActiveApplicationAndEnvironment(profile.getAppId(), profile.getEnvId());
        File captureStateFile = captureStateFile(id);
        File captureSessionStateFile = captureSessionStateFile(id);
        try {
            Files.deleteIfExists(captureStateFile.toPath());
            Files.deleteIfExists(captureSessionStateFile.toPath());
        } catch (IOException error) {
            throw new IllegalStateException("无法清理临时登录态文件: " + error.getMessage(), error);
        }
        AuthStateArtifacts candidateArtifacts = new AuthStateArtifacts(
                captureStateFile, captureSessionStateFile);
        if ("script".equals(profile.getCaptureMode())) {
            profile.setStatus("executing");
            profile.setStatusTone("run");
            profile.setCaptureMessage("正在执行登录脚本");
            profile.setUpdatedAt(now());
            persistProfiles();
            AuthStateScriptExecution execution = authStateScriptService.execute(profile, candidateArtifacts);
            if (!execution.isSuccess()) {
                return failCandidate(profile, execution.getMessage());
            }
            profile.setStatus("capturing");
            profile.setCaptureMessage("登录脚本执行完成，正在验证登录态");
            persistProfiles();
            return validate(id);
        }
        AuthStateCaptureLaunch launch = captureLauncher.launch(profile, candidateArtifacts);
        profile.setStatus("capturing");
        profile.setStatusTone("run");
        profile.setStateAvailable(false);
        profile.setCaptureMessage(launch.getMessage());
        profile.setUpdatedAt(now());
        persistProfiles();
        return copy(profile);
    }

    public synchronized AuthStateProfile validate(String id) {
        return validateAgainst(id, null);
    }

    private AuthStateProfile validateAgainst(String id, String targetUrl) {
        AuthStateProfile profile = profile(id);
        if ("disabled".equals(profile.getStatus())) {
            throw new IllegalStateException("登录态已禁用，请先启用后再验证");
        }
        requireActiveApplicationAndEnvironment(profile.getAppId(), profile.getEnvId());
        File stateFile = stateFile(id);
        boolean capturing = "capturing".equals(profile.getStatus());
        File candidateFile = capturing ? captureStateFile(id) : stateFile;
        if (capturing) {
            captureLauncher.stop(id);
        }
        boolean structurallyValid = isStorageStateValid(candidateFile);
        AuthStateProfile validationProfile = profile;
        if (!isBlank(targetUrl)) {
            validationProfile = copy(profile);
            validationProfile.setValidateUrl(targetUrl.trim());
        }
        AuthStateValidation validation = structurallyValid
                ? authStateValidator.validate(validationProfile, artifacts(candidateFile, capturing))
                : AuthStateValidation.failed("artifact", "登录态文件不存在或内容无效", profile.getValidateUrl());
        boolean valid = validation.isValid();
        profile.setLastValidatedAt(now());
        profile.setUpdatedAt(profile.getLastValidatedAt());
        if (valid) {
            if (capturing) {
                try {
                    publishCapturedArtifacts(id);
                } catch (IllegalStateException error) {
                    return failCandidate(profile, error.getMessage());
                }
                profile.setVersion(profile.getVersion() + 1);
            } else if (profile.getVersion() == 0) {
                profile.setVersion(1);
            }
            profile.setStateAvailable(true);
            profile.setStatus("valid");
            profile.setStatusTone("ok");
            profile.setCaptureMessage(validation.getMessage());
        } else if (capturing && isStorageStateValid(stateFile)) {
            profile.setStateAvailable(true);
            profile.setStatus("valid");
            profile.setStatusTone("ok");
            profile.setCaptureMessage("新登录态验证失败，已保留上一版本：" + validation.getMessage());
        } else {
            profile.setStateAvailable(false);
            profile.setStatus("invalid");
            profile.setStatusTone("bad");
            profile.setCaptureMessage(validation.getMessage());
        }
        persistProfiles();
        return copy(profile);
    }

    public synchronized AuthStateProfile updateStatus(String id, AuthStateStatusRequest request) {
        AuthStateProfile profile = profile(id);
        String requestedStatus = request == null ? "" : defaultText(request.getStatus(), "");
        if ("disabled".equals(requestedStatus)) {
            captureLauncher.stop(id);
            profile.setStatus("disabled");
            profile.setStatusTone("gray");
            profile.setCaptureMessage("登录态已禁用");
        } else if ("enabled".equals(requestedStatus)) {
            boolean valid = isStorageStateValid(stateFile(id));
            profile.setStateAvailable(valid);
            profile.setStatus(valid ? "valid" : "draft");
            profile.setStatusTone(valid ? "ok" : "gray");
            profile.setCaptureMessage(valid ? "登录态已启用" : "请重新获取登录态");
        } else {
            throw new IllegalArgumentException("status must be enabled or disabled");
        }
        profile.setUpdatedAt(now());
        persistProfiles();
        return copy(profile);
    }

    public synchronized boolean delete(String id) {
        profile(id);
        captureLauncher.stop(id);
        profiles.remove(id);
        authStateScriptService.delete(id);
        try {
            Files.deleteIfExists(stateFile(id).toPath());
            Files.deleteIfExists(captureStateFile(id).toPath());
            Files.deleteIfExists(sessionStateFile(id).toPath());
            Files.deleteIfExists(captureSessionStateFile(id).toPath());
        } catch (IOException error) {
            throw new IllegalStateException("无法删除登录态文件: " + error.getMessage(), error);
        }
        persistProfiles();
        return true;
    }

    public synchronized AuthStateProfile uploadScript(String id,
                                                      org.springframework.web.multipart.MultipartFile upload) {
        AuthStateProfile profile = profile(id);
        if (!"script".equals(profile.getCaptureMode())) {
            throw new IllegalStateException("只有导入登录脚本模式可以上传 .py 文件");
        }
        profile.setScriptFileName(authStateScriptService.store(id, upload));
        profile.setCaptureMessage("登录脚本已保存，请执行获取并验证");
        profile.setUpdatedAt(now());
        persistProfiles();
        return copy(profile);
    }

    private AuthStateProfile failCandidate(AuthStateProfile profile, String message) {
        boolean previousAvailable = isStorageStateValid(stateFile(profile.getId()));
        profile.setStateAvailable(previousAvailable);
        profile.setStatus(previousAvailable ? "valid" : "invalid");
        profile.setStatusTone(previousAvailable ? "ok" : "bad");
        profile.setCaptureMessage(previousAvailable
                ? "登录脚本执行失败，已保留上一版本：" + message : message);
        profile.setUpdatedAt(now());
        persistProfiles();
        return copy(profile);
    }

    public synchronized AuthStateProfile requireUsable(String id, String appId, String envId) {
        AuthStateProfile profile = requireAvailableArtifact(id, appId, envId);
        if (!"valid".equals(profile.getStatus())) {
            throw new IllegalStateException("登录态不可用，请重新获取并验证");
        }
        return profile;
    }

    public synchronized AuthStateProfile requireAvailableArtifact(String id, String appId, String envId) {
        AuthStateProfile profile = profile(id);
        if (!profile.getAppId().equals(appId) || !profile.getEnvId().equals(envId)) {
            throw new IllegalArgumentException("登录态与当前被测应用或执行环境不匹配");
        }
        requireActiveApplicationAndEnvironment(appId, envId);
        if ("disabled".equals(profile.getStatus())) {
            throw new IllegalStateException("登录态已禁用，请先启用后再使用");
        }
        if (!isStorageStateValid(stateFile(id))) {
            profile.setStateAvailable(false);
            profile.setStatus("invalid");
            profile.setStatusTone("bad");
            profile.setCaptureMessage("登录态文件不存在或无效，请重新获取");
            profile.setUpdatedAt(now());
            persistProfiles();
            throw new IllegalStateException("登录态不可用，请重新获取并验证");
        }
        profile.setStateAvailable(true);
        profile.setStatePath(stateFile(id).getAbsolutePath());
        profile.setSessionStatePath(sessionStateFile(id).isFile()
                ? sessionStateFile(id).getAbsolutePath() : null);
        return copy(profile);
    }

    public synchronized AuthStateProfile requireUsableForTarget(String id, String appId, String envId,
                                                                String targetUrl) {
        requireAvailableArtifact(id, appId, envId);
        AuthStateProfile validated = validateAgainst(id, targetUrl);
        if (!"valid".equals(validated.getStatus())) {
            throw new IllegalStateException("登录态已失效，已阻止启动录制："
                    + defaultText(validated.getCaptureMessage(), "请重新获取并验证"));
        }
        return requireUsable(id, appId, envId);
    }

    public synchronized File stateFile(String id) {
        requireSafeId(id);
        return new File(stateDirectory, id + ".json");
    }

    File captureStateFile(String id) {
        requireSafeId(id);
        return new File(stateDirectory, id + ".capture.json");
    }

    File sessionStateFile(String id) {
        requireSafeId(id);
        return new File(stateDirectory, id + ".session.json");
    }

    File captureSessionStateFile(String id) {
        requireSafeId(id);
        return new File(stateDirectory, id + ".capture.session.json");
    }

    private AuthStateArtifacts artifacts(File storageState, boolean capturing) {
        String id = storageState.getName().replace(".capture.json", "").replace(".json", "");
        File sessionState = capturing ? captureSessionStateFile(id) : sessionStateFile(id);
        return new AuthStateArtifacts(storageState, sessionState);
    }

    private void validateRequest(AuthStateProfileRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("auth state request is required");
        }
        requireText(request.getName(), "name is required");
        requireText(request.getAppId(), "appId is required");
        requireText(request.getEnvId(), "envId is required");
        requireActiveApplicationAndEnvironment(request.getAppId().trim(), request.getEnvId().trim());
        if (!isHttpUrl(request.getLoginUrl())) {
            throw new IllegalArgumentException("loginUrl must be HTTP or HTTPS");
        }
        if (!isBlank(request.getValidateUrl()) && !isHttpUrl(request.getValidateUrl())) {
            throw new IllegalArgumentException("validateUrl must be HTTP or HTTPS");
        }
    }

    private AuthStateProfile profile(String id) {
        AuthStateProfile profile = profiles.get(id);
        if (profile == null) {
            throw new IllegalArgumentException("Auth state not found: " + id);
        }
        profile.setStatePath(stateFile(id).getAbsolutePath());
        profile.setSessionStatePath(sessionStateFile(id).isFile()
                ? sessionStateFile(id).getAbsolutePath() : null);
        return profile;
    }

    private void refreshAvailability(AuthStateProfile profile) {
        boolean available = isStorageStateValid(stateFile(profile.getId()));
        profile.setStateAvailable(available);
        if (!available && "valid".equals(profile.getStatus())) {
            profile.setStatus("invalid");
            profile.setStatusTone("bad");
            profile.setCaptureMessage("登录态文件不存在或无效，请重新获取");
        }
    }

    private void publishCapturedArtifacts(String id) {
        File candidateStorage = captureStateFile(id);
        File candidateSession = captureSessionStateFile(id);
        File storage = stateFile(id);
        File session = sessionStateFile(id);
        File storageBackup = new File(stateDirectory, id + ".backup.json");
        File sessionBackup = new File(stateDirectory, id + ".backup.session.json");
        try {
            Files.deleteIfExists(storageBackup.toPath());
            Files.deleteIfExists(sessionBackup.toPath());
            if (storage.isFile()) {
                moveStateFile(storage, storageBackup);
            }
            if (session.isFile()) {
                moveStateFile(session, sessionBackup);
            }
            moveStateFile(candidateStorage, storage);
            if (candidateSession.isFile()) {
                moveStateFile(candidateSession, session);
            }
            Files.deleteIfExists(storageBackup.toPath());
            Files.deleteIfExists(sessionBackup.toPath());
        } catch (IOException | IllegalStateException error) {
            try {
                Files.deleteIfExists(storage.toPath());
                Files.deleteIfExists(session.toPath());
                if (storageBackup.isFile()) {
                    moveStateFile(storageBackup, storage);
                }
                if (sessionBackup.isFile()) {
                    moveStateFile(sessionBackup, session);
                }
            } catch (IOException | IllegalStateException rollbackError) {
                error.addSuppressed(rollbackError);
            }
            throw new IllegalStateException("无法完整保存新的登录态文件: " + error.getMessage(), error);
        }
    }

    private void moveStateFile(File source, File target) throws IOException {
        try {
            Files.move(source.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException error) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void requireActiveApplicationAndEnvironment(String appId, String envId) {
        if (!dataManagementService.isApplicationEnabled(appId)) {
            throw new IllegalStateException("被测应用不存在或已停用");
        }
        if (!dataManagementService.isEnvironmentEnabled(envId)) {
            throw new IllegalStateException("执行环境不存在或已停用");
        }
    }

    private boolean isStorageStateValid(File stateFile) {
        if (stateFile == null || !stateFile.isFile() || stateFile.length() == 0) {
            return false;
        }
        try {
            JsonNode root = objectMapper.readTree(stateFile);
            return root != null && root.isObject()
                    && root.path("cookies").isArray()
                    && root.path("origins").isArray()
                    && (root.path("cookies").size() > 0 || root.path("origins").size() > 0);
        } catch (IOException error) {
            return false;
        }
    }

    private void loadProfiles() {
        if (!metadataFile.isFile() || metadataFile.length() == 0) {
            return;
        }
        try {
            List<AuthStateProfile> stored = objectMapper.readValue(metadataFile,
                    new TypeReference<List<AuthStateProfile>>() { });
            boolean migrated = false;
            for (AuthStateProfile profile : stored) {
                if (profile == null || isBlank(profile.getId())) {
                    continue;
                }
                boolean legacyValidation = isBlank(profile.getCaptureMode()) || profile.getTimeoutSeconds() <= 0;
                profile.setCaptureMode(normalizeCaptureMode(profile.getCaptureMode()));
                profile.setSuccessSelector(defaultText(profile.getSuccessSelector(), ""));
                profile.setTimeoutSeconds(profile.getTimeoutSeconds() <= 0 ? 60 : profile.getTimeoutSeconds());
                if (legacyValidation && "valid".equals(profile.getStatus())) {
                    profile.setStatus("invalid");
                    profile.setStatusTone("bad");
                    profile.setCaptureMessage("登录态验证规则已升级，请重新获取并验证");
                    migrated = true;
                }
                profile.setStatePath(stateFile(profile.getId()).getAbsolutePath());
                profile.setSessionStatePath(sessionStateFile(profile.getId()).isFile()
                        ? sessionStateFile(profile.getId()).getAbsolutePath() : null);
                refreshAvailability(profile);
                profiles.put(profile.getId(), profile);
            }
            if (migrated) {
                persistProfiles();
            }
        } catch (IOException error) {
            throw new IllegalStateException("无法读取登录态元数据: " + error.getMessage(), error);
        }
    }

    private void persistProfiles() {
        ensureDirectory(stateDirectory);
        File temporary = new File(stateDirectory, "profiles.json.tmp");
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(temporary,
                    new ArrayList<AuthStateProfile>(profiles.values()));
            Files.move(temporary.toPath(), metadataFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException error) {
            try {
                Files.move(temporary.toPath(), metadataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException fallbackError) {
                throw new IllegalStateException("无法保存登录态元数据: " + fallbackError.getMessage(), fallbackError);
            }
        } catch (IOException error) {
            throw new IllegalStateException("无法保存登录态元数据: " + error.getMessage(), error);
        }
    }

    private AuthStateProfile copy(AuthStateProfile source) {
        AuthStateProfile target = new AuthStateProfile();
        target.setId(source.getId());
        target.setName(source.getName());
        target.setAppId(source.getAppId());
        target.setAppName(source.getAppName());
        target.setEnvId(source.getEnvId());
        target.setEnvName(source.getEnvName());
        target.setRole(source.getRole());
        target.setLoginUrl(source.getLoginUrl());
        target.setValidateUrl(source.getValidateUrl());
        target.setCaptureMode(normalizeCaptureMode(source.getCaptureMode()));
        target.setScriptFileName(source.getScriptFileName());
        target.setSuccessSelector(defaultText(source.getSuccessSelector(), ""));
        target.setTimeoutSeconds(source.getTimeoutSeconds() <= 0 ? 60 : source.getTimeoutSeconds());
        target.setStatus(source.getStatus());
        target.setStatusTone(source.getStatusTone());
        target.setVersion(source.getVersion());
        target.setStateAvailable(source.isStateAvailable());
        target.setCaptureMessage(source.getCaptureMessage());
        target.setCreatedAt(source.getCreatedAt());
        target.setUpdatedAt(source.getUpdatedAt());
        target.setLastValidatedAt(source.getLastValidatedAt());
        target.setStatePath(source.getStatePath());
        target.setSessionStatePath(source.getSessionStatePath());
        return target;
    }

    private File resolveStateDirectory(String configuredDirectory) {
        if (!isBlank(configuredDirectory)) {
            return new File(configuredDirectory.trim());
        }
        File backendDirectory = new File(System.getProperty("user.dir"));
        File projectRoot = backendDirectory.getParentFile();
        File root = projectRoot == null ? backendDirectory : projectRoot;
        return new File(new File(root, ".aitestpilot"), "auth-states");
    }

    private void ensureDirectory(File directory) {
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("无法创建登录态目录: " + directory.getAbsolutePath());
        }
    }

    private void requireSafeId(String id) {
        if (isBlank(id) || !id.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("invalid auth state id");
        }
    }

    private void requireText(String value, String message) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(message);
        }
    }

    private boolean isHttpUrl(String value) {
        return !isBlank(value) && (value.trim().startsWith("http://") || value.trim().startsWith("https://"));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private String normalizeCaptureMode(String value) {
        return "script".equalsIgnoreCase(defaultText(value, "browser")) ? "script" : "browser";
    }

    private int normalizeTimeout(Integer value) {
        if (value == null) {
            return 60;
        }
        return Math.max(10, Math.min(300, value));
    }

    private String now() {
        return LocalDateTime.now().format(FORMATTER);
    }
}
