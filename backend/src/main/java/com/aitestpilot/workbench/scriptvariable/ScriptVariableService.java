package com.aitestpilot.workbench.scriptvariable;

import com.aitestpilot.workbench.data.DataManagementService;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ScriptVariableService {

    private static final Pattern KEY_PATTERN = Pattern.compile("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)*$");
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([a-z][a-z0-9_]*(?:\\.[a-z][a-z0-9_]*)*)}");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String STORAGE_PATH_PROPERTY = "aitestpilot.script-variables.path";
    private static final String STORAGE_PATH_ENV = "AI_TESTPILOT_SCRIPT_VARIABLES_PATH";

    private final DataManagementService dataManagementService;
    private final ObjectMapper objectMapper;
    private final Path storagePath;
    private final Map<String, ScriptVariable> variables = new LinkedHashMap<String, ScriptVariable>();
    private final Map<String, String> bindingValues = new LinkedHashMap<String, String>();
    private int counter = 100;

    public ScriptVariableService(DataManagementService dataManagementService) {
        this(dataManagementService, new ObjectMapper(), resolveUnitStoragePath());
    }

    @Autowired
    public ScriptVariableService(DataManagementService dataManagementService,
                                 ObjectMapper objectMapper,
                                 @Value("${aitestpilot.script-variables.path:}") String configuredPath) {
        this(dataManagementService, objectMapper, resolveApplicationStoragePath(configuredPath));
    }

    private ScriptVariableService(DataManagementService dataManagementService,
                                  ObjectMapper objectMapper,
                                  Path storagePath) {
        this.dataManagementService = dataManagementService;
        this.objectMapper = objectMapper;
        this.storagePath = storagePath;
        loadStore();
    }

    public synchronized List<ScriptVariable> list(String scriptId, String environmentId) {
        List<ScriptVariable> result = new ArrayList<ScriptVariable>();
        for (ScriptVariable variable : variables.values()) {
            if (hasText(scriptId) && !scriptId.equals(variable.getScriptId())) {
                continue;
            }
            if (hasText(environmentId) && findBinding(variable, environmentId) == null) {
                continue;
            }
            result.add(copyVariable(variable));
        }
        return result;
    }

    public synchronized ScriptVariable create(ScriptVariableRequest request) {
        validateRequest(request, null);
        ScriptVariable variable = new ScriptVariable();
        variable.setId("script_var_" + (++counter));
        applyDefinition(variable, request);
        upsertBinding(variable, request);
        variables.put(variable.getId(), variable);
        persistStore();
        return copyVariable(variable);
    }

    public synchronized ScriptVariable update(String id, ScriptVariableRequest request) {
        ScriptVariable variable = requireVariable(id);
        validateRequest(request, id);
        boolean preserveExistingSensitiveValue = variable.isSensitive()
                && "fixed".equals(request.getSourceType())
                && !hasText(request.getSourceValue());
        applyDefinition(variable, request);
        upsertBinding(variable, request, preserveExistingSensitiveValue);
        persistStore();
        return copyVariable(variable);
    }

    public synchronized boolean delete(String id) {
        ScriptVariable variable = requireVariable(id);
        for (ScriptVariableBinding binding : variable.getBindings()) {
            bindingValues.remove(bindingValueKey(id, binding.getEnvironmentId()));
        }
        variables.remove(id);
        persistStore();
        return true;
    }

    public synchronized ScriptVariablePreflightResult preflight(ScriptVariablePreflightRequest request) {
        if (request == null || !hasText(request.getScriptId())) {
            throw new IllegalArgumentException("scriptId is required");
        }
        String environmentId = defaultText(request.getEnvironmentId(), "env_test");
        Map<String, String> runtimeValues = request.getRuntimeValues() == null
                ? Collections.<String, String>emptyMap() : request.getRuntimeValues();
        Resolution resolution = resolve(request.getScriptId(), environmentId, runtimeValues);
        return resolution.preflight;
    }

    public synchronized String resolveScript(String scriptId, String environmentId, String source,
                                             Map<String, String> runtimeValues) {
        return resolveExecution(scriptId, environmentId, source, runtimeValues).getResolvedScript();
    }

    public synchronized ExecutionSnapshot resolveExecution(String scriptId, String environmentId, String source,
                                                            Map<String, String> runtimeValues) {
        String safeSource = source == null ? "" : source;
        List<ScriptVariable> configured = variablesForScript(scriptId);
        if (configured.isEmpty()) {
            return new ExecutionSnapshot(safeSource, Collections.<String>emptyList());
        }

        Resolution resolution = resolve(scriptId, defaultText(environmentId, "env_test"),
                runtimeValues == null ? Collections.<String, String>emptyMap() : runtimeValues);
        if (!resolution.preflight.isExecutable()) {
            throw new IllegalStateException("Script variables are incomplete for " + scriptId);
        }

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(safeSource);
        StringBuffer output = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            if (!resolution.actualValues.containsKey(key)) {
                throw new IllegalStateException("Script variable " + key + " is not configured");
            }
            matcher.appendReplacement(output, Matcher.quoteReplacement(escapePythonString(resolution.actualValues.get(key))));
        }
        matcher.appendTail(output);
        Set<String> redactionCandidates = new LinkedHashSet<String>();
        for (ScriptVariable variable : configured) {
            if (!variable.isSensitive()) {
                continue;
            }
            String value = resolution.actualValues.get(variable.getKey());
            if (!hasText(value)) {
                continue;
            }
            redactionCandidates.add(escapePythonString(value));
            redactionCandidates.add(value);
        }
        List<String> orderedCandidates = new ArrayList<String>(redactionCandidates);
        Collections.sort(orderedCandidates, new Comparator<String>() {
            @Override
            public int compare(String left, String right) {
                return Integer.compare(right.length(), left.length());
            }
        });
        return new ExecutionSnapshot(output.toString(), orderedCandidates);
    }

    public synchronized String redactSensitiveValues(String scriptId, String environmentId,
                                                     Map<String, String> runtimeValues, String source) {
        if (source == null || source.isEmpty()) {
            return source;
        }
        return resolveExecution(scriptId, environmentId, "", runtimeValues).redact(source);
    }

    private Resolution resolve(String scriptId, String environmentId, Map<String, String> runtimeValues) {
        ScriptVariablePreflightResult result = new ScriptVariablePreflightResult();
        result.setScriptId(scriptId);
        result.setEnvironmentId(environmentId);
        result.setCheckedAt(now());
        Map<String, String> actualValues = new LinkedHashMap<String, String>();
        int missing = 0;

        for (ScriptVariable variable : variablesForScript(scriptId)) {
            ScriptVariableBinding binding = findBinding(variable, environmentId);
            String actual = null;
            String sourceType = binding == null ? "unbound" : binding.getSourceType();
            String message = "Resolved";
            try {
                actual = resolveValue(variable, binding, environmentId, runtimeValues);
            } catch (IllegalArgumentException error) {
                message = error.getMessage();
            }
            boolean valueMissing = !hasText(actual);
            if (valueMissing && variable.isRequired()) {
                missing++;
            }
            if (!valueMissing) {
                actualValues.put(variable.getKey(), actual);
            } else if (!variable.isRequired()) {
                actualValues.put(variable.getKey(), "");
            }

            ScriptVariablePreflightItem item = new ScriptVariablePreflightItem();
            item.setKey(variable.getKey());
            item.setDisplayName(variable.getDisplayName());
            item.setSourceType(sourceType);
            item.setSensitive(variable.isSensitive());
            item.setResolvedValue(valueMissing ? "" : variable.isSensitive() ? "******" : actual);
            item.setStatus(valueMissing && variable.isRequired() ? "missing" : "resolved");
            item.setMessage(valueMissing && variable.isRequired() ? defaultText(message, "Required value is missing") : "Resolved");
            result.getItems().add(item);
        }

        result.setTotalCount(result.getItems().size());
        result.setMissingCount(missing);
        result.setResolvedCount(result.getItems().size() - missing);
        result.setExecutable(missing == 0);
        return new Resolution(result, actualValues);
    }

    private String resolveValue(ScriptVariable variable, ScriptVariableBinding binding, String environmentId,
                                Map<String, String> runtimeValues) {
        if (binding == null) {
            return null;
        }
        String sourceType = binding.getSourceType();
        if ("fixed".equals(sourceType)) {
            return bindingValues.get(bindingValueKey(variable.getId(), binding.getEnvironmentId()));
        }
        if ("runtime".equals(sourceType)) {
            return runtimeValues.get(variable.getKey());
        }
        if ("environment".equals(sourceType)) {
            return dataManagementService.resolveEnvironmentVariable(environmentId, binding.getSourceRef());
        }
        if ("account".equals(sourceType)) {
            return dataManagementService.resolveTestAccount(binding.getSourceRef(), binding.getSourceField());
        }
        if ("dataset".equals(sourceType)) {
            return dataManagementService.resolveDatasetValue(binding.getSourceRef(), binding.getSourceField());
        }
        throw new IllegalArgumentException("Unsupported source type: " + sourceType);
    }

    private void validateRequest(ScriptVariableRequest request, String currentId) {
        if (request == null || !hasText(request.getScriptId())) {
            throw new IllegalArgumentException("scriptId is required");
        }
        if (!hasText(request.getKey()) || !KEY_PATTERN.matcher(request.getKey().trim()).matches()) {
            throw new IllegalArgumentException("variable key format is invalid");
        }
        if (!hasText(request.getEnvironmentId())) {
            throw new IllegalArgumentException("environmentId is required");
        }
        if (!isSupportedSource(request.getSourceType())) {
            throw new IllegalArgumentException("sourceType is invalid");
        }
        for (ScriptVariable variable : variables.values()) {
            if (!variable.getId().equals(currentId)
                    && variable.getScriptId().equals(request.getScriptId().trim())
                    && variable.getKey().equals(request.getKey().trim())) {
                throw new IllegalArgumentException("variable key already exists for this script");
            }
        }
    }

    private void applyDefinition(ScriptVariable variable, ScriptVariableRequest request) {
        variable.setScriptId(request.getScriptId().trim());
        variable.setScriptName(defaultText(request.getScriptName(), request.getScriptId()));
        variable.setScriptVersion(defaultText(request.getScriptVersion(), "v1"));
        variable.setKey(request.getKey().trim());
        variable.setDisplayName(defaultText(request.getDisplayName(), request.getKey()));
        variable.setVariableType(defaultText(request.getVariableType(), "string"));
        variable.setRequired(request.isRequired());
        variable.setSensitive(request.isSensitive() || "secret".equals(request.getVariableType()));
        variable.setStatus(defaultText(request.getStatus(), "enabled"));
        variable.setStatusTone("enabled".equals(variable.getStatus()) ? "ok" : "warn");
        variable.setUpdatedAt(now());
    }

    private void upsertBinding(ScriptVariable variable, ScriptVariableRequest request) {
        upsertBinding(variable, request, false);
    }

    private void upsertBinding(ScriptVariable variable, ScriptVariableRequest request,
                               boolean preserveExistingSensitiveValue) {
        String environmentId = request.getEnvironmentId().trim();
        ScriptVariableBinding binding = findExactBinding(variable, environmentId);
        if (binding == null) {
            binding = new ScriptVariableBinding();
            binding.setEnvironmentId(environmentId);
            variable.getBindings().add(binding);
        }
        binding.setSourceType(request.getSourceType().trim());
        binding.setSourceRef(trimToNull(request.getSourceRef()));
        binding.setSourceField(trimToNull(request.getSourceField()));
        binding.setStatus("configured");
        String valueKey = bindingValueKey(variable.getId(), environmentId);
        if (!"fixed".equals(binding.getSourceType())) {
            bindingValues.remove(valueKey);
        } else if (request.getSourceValue() != null
                && !(preserveExistingSensitiveValue && bindingValues.containsKey(valueKey))) {
            bindingValues.put(valueKey, request.getSourceValue());
        }
        binding.setDisplayValue(displayValue(variable, binding));
    }

    private void loadStore() {
        if (storagePath == null || !Files.isRegularFile(storagePath)) {
            return;
        }
        try {
            ScriptVariableStore store = objectMapper.readValue(storagePath.toFile(), ScriptVariableStore.class);
            counter = Math.max(100, store.getCounter());
            if (store.getVariables() != null) {
                for (ScriptVariable variable : store.getVariables()) {
                    if (variable != null && hasText(variable.getId())) {
                        variables.put(variable.getId(), variable);
                        counter = Math.max(counter, numericId(variable.getId()));
                    }
                }
            }
            if (store.getBindingValues() != null) {
                bindingValues.putAll(store.getBindingValues());
            }
        } catch (IOException error) {
            throw new IllegalStateException("Unable to read script variable store: " + storagePath, error);
        }
    }

    private void persistStore() {
        if (storagePath == null) {
            return;
        }
        ScriptVariableStore store = new ScriptVariableStore();
        store.setCounter(counter);
        store.setVariables(new ArrayList<ScriptVariable>(variables.values()));
        store.setBindingValues(new LinkedHashMap<String, String>(bindingValues));
        Path parent = storagePath.getParent();
        Path temporary = storagePath.resolveSibling(storagePath.getFileName().toString() + ".tmp");
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), store);
            try {
                Files.move(temporary, storagePath,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error) {
                Files.move(temporary, storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            throw new IllegalStateException("Unable to persist script variable store: " + storagePath, error);
        }
    }

    private int numericId(String id) {
        try {
            return Integer.parseInt(id.substring(id.lastIndexOf('_') + 1));
        } catch (RuntimeException ignored) {
            return 100;
        }
    }

    private static Path resolveUnitStoragePath() {
        String configured = System.getProperty(STORAGE_PATH_PROPERTY);
        return hasStaticText(configured) ? Paths.get(configured).toAbsolutePath().normalize() : null;
    }

    private static Path resolveApplicationStoragePath(String springConfiguredPath) {
        String configured = firstText(
                springConfiguredPath,
                System.getProperty(STORAGE_PATH_PROPERTY),
                System.getenv(STORAGE_PATH_ENV)
        );
        if (hasStaticText(configured)) {
            return Paths.get(configured).toAbsolutePath().normalize();
        }
        Path workingDirectory = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        Path projectRoot = workingDirectory.getFileName() != null
                && "backend".equalsIgnoreCase(workingDirectory.getFileName().toString())
                && workingDirectory.getParent() != null
                ? workingDirectory.getParent() : workingDirectory;
        return projectRoot.resolve(".aitestpilot").resolve("script-variables.json");
    }

    private static String firstText(String... values) {
        for (String value : values) {
            if (hasStaticText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static boolean hasStaticText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String displayValue(ScriptVariable variable, ScriptVariableBinding binding) {
        if (variable.isSensitive()) {
            return "******";
        }
        if ("fixed".equals(binding.getSourceType())) {
            return defaultText(bindingValues.get(bindingValueKey(variable.getId(), binding.getEnvironmentId())), "");
        }
        if ("runtime".equals(binding.getSourceType())) {
            return "Execution input";
        }
        String reference = defaultText(binding.getSourceRef(), "Unconfigured");
        return hasText(binding.getSourceField()) ? reference + " / " + binding.getSourceField() : reference;
    }

    private ScriptVariableBinding findBinding(ScriptVariable variable, String environmentId) {
        ScriptVariableBinding fallback = null;
        for (ScriptVariableBinding binding : variable.getBindings()) {
            if (environmentId.equals(binding.getEnvironmentId())) {
                return binding;
            }
            if ("all".equals(binding.getEnvironmentId())) {
                fallback = binding;
            }
        }
        return fallback;
    }

    private ScriptVariableBinding findExactBinding(ScriptVariable variable, String environmentId) {
        for (ScriptVariableBinding binding : variable.getBindings()) {
            if (environmentId.equals(binding.getEnvironmentId())) {
                return binding;
            }
        }
        return null;
    }

    private List<ScriptVariable> variablesForScript(String scriptId) {
        List<ScriptVariable> result = new ArrayList<ScriptVariable>();
        for (ScriptVariable variable : variables.values()) {
            if (variable.getScriptId().equals(scriptId) && "enabled".equals(variable.getStatus())) {
                result.add(variable);
            }
        }
        return result;
    }

    private ScriptVariable requireVariable(String id) {
        ScriptVariable variable = variables.get(id);
        if (variable == null) {
            throw new IllegalArgumentException("Script variable not found: " + id);
        }
        return variable;
    }

    private ScriptVariable copyVariable(ScriptVariable source) {
        ScriptVariable copy = new ScriptVariable();
        copy.setId(source.getId());
        copy.setScriptId(source.getScriptId());
        copy.setScriptName(source.getScriptName());
        copy.setScriptVersion(source.getScriptVersion());
        copy.setKey(source.getKey());
        copy.setDisplayName(source.getDisplayName());
        copy.setVariableType(source.getVariableType());
        copy.setRequired(source.isRequired());
        copy.setSensitive(source.isSensitive());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setUpdatedAt(source.getUpdatedAt());
        List<ScriptVariableBinding> bindings = new ArrayList<ScriptVariableBinding>();
        for (ScriptVariableBinding sourceBinding : source.getBindings()) {
            ScriptVariableBinding binding = new ScriptVariableBinding();
            binding.setEnvironmentId(sourceBinding.getEnvironmentId());
            binding.setSourceType(sourceBinding.getSourceType());
            binding.setSourceRef(sourceBinding.getSourceRef());
            binding.setSourceField(sourceBinding.getSourceField());
            binding.setDisplayValue(sourceBinding.getDisplayValue());
            binding.setStatus(sourceBinding.getStatus());
            bindings.add(binding);
        }
        copy.setBindings(bindings);
        return copy;
    }

    private String bindingValueKey(String variableId, String environmentId) {
        return variableId + "::" + environmentId;
    }

    private boolean isSupportedSource(String sourceType) {
        return "fixed".equals(sourceType) || "environment".equals(sourceType)
                || "account".equals(sourceType) || "dataset".equals(sourceType)
                || "runtime".equals(sourceType);
    }

    private String escapePythonString(String value) {
        return defaultText(value, "")
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("'", "\\'")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }

    private String trimToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return hasText(value) ? value.trim() : fallback;
    }

    private String now() {
        return LocalDateTime.now().format(TIME_FORMAT);
    }

    public static final class ExecutionSnapshot {
        private final String resolvedScript;
        private final List<String> redactionCandidates;

        private ExecutionSnapshot(String resolvedScript, List<String> redactionCandidates) {
            this.resolvedScript = resolvedScript;
            this.redactionCandidates = Collections.unmodifiableList(
                    new ArrayList<String>(redactionCandidates));
        }

        public String getResolvedScript() {
            return resolvedScript;
        }

        public String redact(String source) {
            if (source == null || source.isEmpty()) {
                return source;
            }
            String redacted = source;
            for (String value : redactionCandidates) {
                redacted = redacted.replace(value, "******");
            }
            return redacted;
        }
    }

    private static class Resolution {
        private final ScriptVariablePreflightResult preflight;
        private final Map<String, String> actualValues;

        private Resolution(ScriptVariablePreflightResult preflight, Map<String, String> actualValues) {
            this.preflight = preflight;
            this.actualValues = actualValues;
        }
    }
}
