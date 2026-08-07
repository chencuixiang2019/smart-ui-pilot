package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.settings.AiProviderConfig;
import com.aitestpilot.workbench.settings.AiProviderConfigService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ScriptAssistantService {

    private static final String DEFAULT_SCRIPT = "from playwright.sync_api import Page, expect\n\n\n"
            + "def test_example(page: Page) -> None:\n"
            + "    pass\n";

    private final RecordingService recordingService;
    private final AiProviderConfigService configService;
    private final ObjectMapper objectMapper;

    public ScriptAssistantService(RecordingService recordingService, AiProviderConfigService configService) {
        this.recordingService = recordingService;
        this.configService = configService;
        this.objectMapper = new ObjectMapper();
    }

    public ScriptAssistantResponse suggest(String recordingId, ScriptAssistantRequest request) {
        RecordingSession session = recordingService.get(recordingId);
        ScriptAssistantRequest safeRequest = request == null ? new ScriptAssistantRequest() : request;
        String originalScript = defaultText(safeRequest.getOriginalScript(), session.getRawRecordingDraft());
        if (isBlank(originalScript)) {
            originalScript = DEFAULT_SCRIPT;
        }
        String instruction = defaultText(safeRequest.getInstruction(), "review current script");
        String apiEndpoint = configService.resolveApiEndpoint(safeRequest.getApiEndpoint());
        String apiToken = configService.resolveRawApiToken(safeRequest.getApiToken());
        String modelName = configService.resolveModelName(safeRequest.getModelName());
        String patchedScript = requestPatchedScript(apiEndpoint, apiToken, modelName, instruction, originalScript);

        ScriptAssistantResponse response = new ScriptAssistantResponse();
        response.setStatus(patchedScript.equals(originalScript) ? "unchanged" : "suggested");
        response.setPatchedScript(patchedScript);
        response.setDiffText(buildDiff(originalScript, patchedScript));
        response.setRiskTips(Arrays.asList(
                patchedScript.equals(originalScript)
                        ? "The AI returned the original script without changes. Refine the request before applying."
                        : "Review generated changes before applying them to the raw draft.",
                "Prefer role, label, placeholder, or stable test id locators."
        ));
        response.setApiEndpoint(apiEndpoint);
        response.setModelName(modelName);
        response.setApiToken(AiProviderConfig.maskToken(apiToken));
        return response;
    }

    public RecordingSession apply(String recordingId, ScriptAssistantRequest request) {
        if (request == null || isBlank(request.getPatchedScript())) {
            throw new IllegalArgumentException("patchedScript is required");
        }
        return recordingService.updateRawRecordingDraft(recordingId, request.getPatchedScript());
    }

    private String requestPatchedScript(String apiEndpoint, String apiToken, String modelName,
                                        String instruction, String originalScript) {
        if (isBlank(apiToken)) {
            throw new IllegalStateException("AI script assistant requires an API token. Configure it in AI settings first.");
        }
        if (isBlank(apiEndpoint)) {
            throw new IllegalStateException("AI script assistant requires an API endpoint.");
        }
        if (isBlank(modelName)) {
            throw new IllegalStateException("AI script assistant requires a model name.");
        }

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(apiEndpoint).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(configService.resolveTimeoutSeconds() * 1000);
            connection.setReadTimeout(configService.resolveTimeoutSeconds() * 1000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + apiToken.trim());

            byte[] requestBody = objectMapper.writeValueAsBytes(buildModelRequest(modelName, instruction, originalScript));
            OutputStream output = connection.getOutputStream();
            try {
                output.write(requestBody);
            } finally {
                output.close();
            }

            int statusCode = connection.getResponseCode();
            String responseBody = readResponse(statusCode >= 200 && statusCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream());
            if (statusCode < 200 || statusCode >= 300) {
                throw new IllegalStateException("AI provider request failed (HTTP " + statusCode + "): "
                        + providerErrorMessage(responseBody));
            }

            String generatedScript = objectMapper.readTree(responseBody)
                    .path("choices").path(0).path("message").path("content").asText();
            generatedScript = stripCodeFence(generatedScript);
            if (isBlank(generatedScript)) {
                throw new IllegalStateException("AI provider returned no editable Python script.");
            }
            return generatedScript;
        } catch (IOException error) {
            throw new IllegalStateException("AI provider request failed: " + error.getMessage(), error);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private Map<String, Object> buildModelRequest(String modelName, String instruction, String originalScript) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("model", modelName);
        payload.put("temperature", 0.1);

        List<Map<String, String>> messages = new ArrayList<Map<String, String>>();
        messages.add(chatMessage("system", "You are a senior test automation engineer. Edit the supplied Python "
                + "Playwright pytest script according to the user's request. Return only the complete executable "
                + "Python script, with no Markdown fences and no explanation. Preserve valid existing steps unless "
                + "the request requires changing them. Prefer stable role, label, placeholder, or test-id locators."));
        messages.add(chatMessage("user", "Modification request:\n" + instruction
                + "\n\nCurrent Python Playwright pytest script:\n" + originalScript));
        payload.put("messages", messages);
        return payload;
    }

    private Map<String, String> chatMessage(String role, String content) {
        Map<String, String> message = new LinkedHashMap<String, String>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    private String readResponse(InputStream input) throws IOException {
        if (input == null) {
            return "";
        }
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) >= 0) {
                output.write(buffer, 0, count);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            input.close();
        }
    }

    private String providerErrorMessage(String responseBody) {
        if (isBlank(responseBody)) {
            return "empty response";
        }
        try {
            String message = objectMapper.readTree(responseBody).path("error").path("message").asText();
            if (!isBlank(message)) {
                return message;
            }
        } catch (IOException ignored) {
            // Use the original provider body below when it is not JSON.
        }
        String normalized = responseBody.replaceAll("\\s+", " ").trim();
        return normalized.length() > 300 ? normalized.substring(0, 300) : normalized;
    }

    private String stripCodeFence(String value) {
        String normalized = defaultText(value, "");
        if (!normalized.startsWith("```")) {
            return normalized;
        }
        int firstLineEnd = normalized.indexOf('\n');
        if (firstLineEnd < 0) {
            return normalized;
        }
        String withoutOpeningFence = normalized.substring(firstLineEnd + 1);
        int closingFence = withoutOpeningFence.lastIndexOf("```");
        if (closingFence >= 0 && withoutOpeningFence.substring(closingFence + 3).trim().isEmpty()) {
            withoutOpeningFence = withoutOpeningFence.substring(0, closingFence);
        }
        return withoutOpeningFence.trim();
    }

    private String buildDiff(String originalScript, String patchedScript) {
        if (patchedScript.equals(originalScript)) {
            return "No script changes.";
        }
        StringBuilder builder = new StringBuilder();
        for (String line : patchedScript.split("\\r?\\n")) {
            if (!originalScript.contains(line)) {
                builder.append("+").append(line).append("\n");
            }
        }
        return builder.length() == 0 ? "Script updated." : builder.toString().trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }
}
