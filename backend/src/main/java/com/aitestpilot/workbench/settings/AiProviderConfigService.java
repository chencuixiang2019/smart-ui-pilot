package com.aitestpilot.workbench.settings;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AiProviderConfigService {

    private static final String DEFAULT_ENDPOINT = "https://api.openai.com/v1/chat/completions";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";
    private static final int DEFAULT_TIMEOUT_SECONDS = 60;
    private static final String CONFIG_PATH_PROPERTY = "aitestpilot.ai.config.path";
    private static final String CONFIG_PATH_ENV = "AI_TESTPILOT_AI_CONFIG_PATH";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Path configPath;
    private AiProviderConfig config;

    public AiProviderConfigService() {
        this("");
    }

    @Autowired
    public AiProviderConfigService(@Value("${aitestpilot.ai.config.path:}") String configuredPath) {
        this.configPath = resolveConfigPath(configuredPath);
        this.config = loadPersistedConfig(environmentConfig());
    }

    public synchronized AiProviderConfig get() {
        return copy(config);
    }

    public synchronized AiProviderConfig update(AiProviderConfigRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("AI provider config request is required");
        }

        String endpoint = defaultText(request.getApiEndpoint(), config.getApiEndpoint());
        if (!isHttpUrl(endpoint)) {
            throw new IllegalArgumentException("apiEndpoint must be HTTP or HTTPS");
        }

        String token = shouldKeepToken(request.getApiToken())
                ? config.rawApiToken()
                : request.getApiToken().trim();
        String modelName = defaultText(request.getModelName(), config.getModelName());
        int timeoutSeconds = normalizeTimeout(request.getTimeoutSeconds());
        boolean visionEnabled = request.getVisionEnabled() == null || request.getVisionEnabled();

        AiProviderConfig updated = new AiProviderConfig(endpoint, token, modelName, timeoutSeconds, visionEnabled);
        persist(updated);
        config = updated;
        return get();
    }

    public synchronized String resolveApiEndpoint(String override) {
        return defaultText(override, config.getApiEndpoint());
    }

    public synchronized String resolveApiEndpoint() {
        return config.getApiEndpoint();
    }

    public synchronized String resolveRawApiToken(String override) {
        return defaultText(override, config.rawApiToken());
    }

    public synchronized String rawApiToken() {
        return config.rawApiToken();
    }

    public synchronized String resolveModelName(String override) {
        return defaultText(override, config.getModelName());
    }

    public synchronized String resolveModelName() {
        return config.getModelName();
    }

    public synchronized int resolveTimeoutSeconds() {
        return config.getTimeoutSeconds();
    }

    public synchronized boolean isVisionEnabled() {
        return config.isVisionEnabled();
    }

    private AiProviderConfig environmentConfig() {
        return new AiProviderConfig(
                defaultText(System.getenv("AI_TESTPILOT_AI_API_ENDPOINT"), DEFAULT_ENDPOINT),
                defaultText(System.getenv("AI_TESTPILOT_AI_API_TOKEN"), ""),
                defaultText(System.getenv("AI_TESTPILOT_AI_MODEL"), DEFAULT_MODEL),
                parseTimeout(System.getenv("AI_TESTPILOT_AI_REQUEST_TIMEOUT_SECONDS")),
                true
        );
    }

    private AiProviderConfig loadPersistedConfig(AiProviderConfig fallback) {
        if (!Files.exists(configPath)) {
            return fallback;
        }
        try {
            JsonNode stored = objectMapper.readTree(Files.readAllBytes(configPath));
            String endpoint = defaultText(stored.path("apiEndpoint").asText(), fallback.getApiEndpoint());
            if (!isHttpUrl(endpoint)) {
                throw new IllegalStateException("Persisted AI provider apiEndpoint must be HTTP or HTTPS");
            }
            String token = stored.has("apiToken")
                    ? stored.path("apiToken").asText("")
                    : fallback.rawApiToken();
            String modelName = defaultText(stored.path("modelName").asText(), fallback.getModelName());
            int timeoutSeconds = clampTimeout(stored.path("timeoutSeconds").asInt(fallback.getTimeoutSeconds()));
            boolean visionEnabled = stored.has("visionEnabled")
                    ? stored.path("visionEnabled").asBoolean(true)
                    : fallback.isVisionEnabled();
            return new AiProviderConfig(endpoint, token, modelName, timeoutSeconds, visionEnabled);
        } catch (IOException error) {
            throw new IllegalStateException("Unable to read AI provider config: " + configPath, error);
        }
    }

    private void persist(AiProviderConfig value) {
        Map<String, Object> stored = new LinkedHashMap<String, Object>();
        stored.put("apiEndpoint", value.getApiEndpoint());
        stored.put("apiToken", value.rawApiToken());
        stored.put("modelName", value.getModelName());
        stored.put("timeoutSeconds", value.getTimeoutSeconds());
        stored.put("visionEnabled", value.isVisionEnabled());

        Path parent = configPath.getParent();
        Path temporary = configPath.resolveSibling(configPath.getFileName().toString() + ".tmp");
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(temporary, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(stored));
            try {
                Files.move(temporary, configPath,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error) {
                Files.move(temporary, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            throw new IllegalStateException("Unable to persist AI provider config: " + configPath, error);
        }
    }

    private Path resolveConfigPath(String springConfiguredPath) {
        String configured = defaultText(
                springConfiguredPath,
                defaultText(System.getProperty(CONFIG_PATH_PROPERTY), System.getenv(CONFIG_PATH_ENV))
        );
        if (!isBlank(configured)) {
            return Paths.get(configured).toAbsolutePath().normalize();
        }

        Path workingDirectory = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        Path projectRoot = workingDirectory.getFileName() != null
                && "backend".equalsIgnoreCase(workingDirectory.getFileName().toString())
                && workingDirectory.getParent() != null
                ? workingDirectory.getParent()
                : workingDirectory;
        return projectRoot.resolve(".aitestpilot").resolve("ai-provider-config.json");
    }

    private AiProviderConfig copy(AiProviderConfig source) {
        return new AiProviderConfig(
                source.getApiEndpoint(),
                source.rawApiToken(),
                source.getModelName(),
                source.getTimeoutSeconds(),
                source.isVisionEnabled()
        );
    }

    private boolean shouldKeepToken(String token) {
        return isBlank(token) || "******".equals(token.trim());
    }

    private int normalizeTimeout(Integer timeoutSeconds) {
        return timeoutSeconds == null ? config.getTimeoutSeconds() : clampTimeout(timeoutSeconds);
    }

    private int clampTimeout(int timeoutSeconds) {
        return Math.max(5, Math.min(300, timeoutSeconds));
    }

    private int parseTimeout(String value) {
        if (isBlank(value)) {
            return DEFAULT_TIMEOUT_SECONDS;
        }
        try {
            return clampTimeout(Integer.parseInt(value.trim()));
        } catch (NumberFormatException error) {
            return DEFAULT_TIMEOUT_SECONDS;
        }
    }

    private boolean isHttpUrl(String value) {
        return value != null && (value.startsWith("http://") || value.startsWith("https://"));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }
}
