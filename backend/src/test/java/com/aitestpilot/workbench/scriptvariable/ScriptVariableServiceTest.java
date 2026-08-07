package com.aitestpilot.workbench.scriptvariable;

import com.aitestpilot.workbench.data.DataManagementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScriptVariableServiceTest {

    @TempDir
    Path tempDirectory;

    @Test
    void resolvesPlaceholdersWithoutChangingUnboundScripts() {
        ScriptVariableService service = new ScriptVariableService(new DataManagementService());
        ScriptVariableRequest request = new ScriptVariableRequest();
        request.setScriptId("rec_login");
        request.setKey("login.username");
        request.setRequired(true);
        request.setEnvironmentId("env_test");
        request.setSourceType("fixed");
        request.setSourceValue("buyer_01");
        service.create(request);

        String source = "page.get_by_label(\"Username\").fill(\"${login.username}\")";
        assertEquals("page.get_by_label(\"Username\").fill(\"buyer_01\")",
                service.resolveScript("rec_login", "env_test", source, Collections.<String, String>emptyMap()));
        assertEquals(source,
                service.resolveScript("another_recording", "env_test", source, Collections.<String, String>emptyMap()));
    }

    @Test
    void blocksRequiredVariablesThatCannotBeResolved() {
        ScriptVariableService service = new ScriptVariableService(new DataManagementService());
        ScriptVariableRequest request = new ScriptVariableRequest();
        request.setScriptId("rec_runtime");
        request.setKey("login.captcha");
        request.setRequired(true);
        request.setEnvironmentId("env_test");
        request.setSourceType("runtime");
        service.create(request);

        assertThrows(IllegalStateException.class, () -> service.resolveScript(
                "rec_runtime",
                "env_test",
                "page.fill(\"${login.captcha}\")",
                Collections.<String, String>emptyMap()
        ));
    }

    @Test
    void persistsDefinitionsAndSecretBindingValuesAcrossServiceRestart() {
        String previousPath = System.getProperty("aitestpilot.script-variables.path");
        Path storageFile = tempDirectory.resolve("script-variables.json");
        System.setProperty("aitestpilot.script-variables.path", storageFile.toString());
        try {
            ScriptVariableRequest request = secretRequest("rec_persisted", "login.password", "Strong123!");
            ScriptVariableService first = new ScriptVariableService(new DataManagementService());
            first.create(request);

            ScriptVariableService restarted = new ScriptVariableService(new DataManagementService());

            assertEquals(1, restarted.list("rec_persisted", "env_test").size());
            assertEquals("page.fill(\"Strong123!\")", restarted.resolveScript(
                    "rec_persisted",
                    "env_test",
                    "page.fill(\"${login.password}\")",
                    Collections.<String, String>emptyMap()
            ));
            assertEquals("******", restarted.preflight(preflightRequest("rec_persisted"))
                    .getItems().get(0).getResolvedValue());
        } finally {
            if (previousPath == null) {
                System.clearProperty("aitestpilot.script-variables.path");
            } else {
                System.setProperty("aitestpilot.script-variables.path", previousPath);
            }
        }
    }

    @Test
    void editingSensitiveFixedBindingWithBlankValueKeepsExistingSecret() {
        ScriptVariableService service = new ScriptVariableService(new DataManagementService());
        ScriptVariable created = service.create(secretRequest("rec_secret_edit", "login.password", "Strong123!"));
        ScriptVariableRequest update = secretRequest("rec_secret_edit", "login.password", "");
        update.setDisplayName("Updated password");

        service.update(created.getId(), update);

        assertEquals("page.fill(\"Strong123!\")", service.resolveScript(
                "rec_secret_edit",
                "env_test",
                "page.fill(\"${login.password}\")",
                Collections.<String, String>emptyMap()
        ));
    }

    @Test
    void changingSensitiveFixedBindingToPlainTextWithBlankValueKeepsExistingSecret() {
        ScriptVariableService service = new ScriptVariableService(new DataManagementService());
        ScriptVariable created = service.create(secretRequest("rec_secret_toggle", "login.password", "Strong123!"));
        ScriptVariableRequest update = secretRequest("rec_secret_toggle", "login.password", "");
        update.setVariableType("string");
        update.setSensitive(false);

        service.update(created.getId(), update);

        assertEquals("page.fill(\"Strong123!\")", service.resolveScript(
                "rec_secret_toggle",
                "env_test",
                "page.fill(\"${login.password}\")",
                Collections.<String, String>emptyMap()
        ));
    }

    @Test
    void preflightMarksSensitiveRuntimeVariablesForPasswordInputs() {
        ScriptVariableService service = new ScriptVariableService(new DataManagementService());
        ScriptVariableRequest request = secretRequest("rec_runtime_secret", "login.password", "");
        request.setSourceType("runtime");
        service.create(request);

        ScriptVariablePreflightRequest preflightRequest = preflightRequest("rec_runtime_secret");
        preflightRequest.setRuntimeValues(Collections.singletonMap("login.password", "Strong123!"));

        assertEquals(true, service.preflight(preflightRequest).getItems().get(0).isSensitive());
    }

    @Test
    void redactionReplacesOverlappingSensitiveValuesLongestFirst() {
        ScriptVariableService service = new ScriptVariableService(new DataManagementService());
        service.create(secretRequest("rec_overlap", "secret.short_value", "abc"));
        service.create(secretRequest("rec_overlap", "secret.long_value", "abcdef"));

        assertEquals("****** ******", service.redactSensitiveValues(
                "rec_overlap",
                "env_test",
                Collections.<String, String>emptyMap(),
                "abcdef abc"
        ));
    }

    @Test
    void unresolvedOptionalRuntimeVariableResolvesToEmptyText() {
        ScriptVariableService service = new ScriptVariableService(new DataManagementService());
        ScriptVariableRequest request = new ScriptVariableRequest();
        request.setScriptId("rec_optional");
        request.setKey("search.filter");
        request.setRequired(false);
        request.setEnvironmentId("env_test");
        request.setSourceType("runtime");
        service.create(request);

        assertEquals("page.fill(\"\")", service.resolveScript(
                "rec_optional",
                "env_test",
                "page.fill(\"${search.filter}\")",
                Collections.<String, String>emptyMap()
        ));
    }

    private ScriptVariableRequest secretRequest(String scriptId, String key, String value) {
        ScriptVariableRequest request = new ScriptVariableRequest();
        request.setScriptId(scriptId);
        request.setKey(key);
        request.setDisplayName("Password");
        request.setVariableType("secret");
        request.setRequired(true);
        request.setSensitive(true);
        request.setEnvironmentId("env_test");
        request.setSourceType("fixed");
        request.setSourceValue(value);
        return request;
    }

    private ScriptVariablePreflightRequest preflightRequest(String scriptId) {
        ScriptVariablePreflightRequest request = new ScriptVariablePreflightRequest();
        request.setScriptId(scriptId);
        request.setEnvironmentId("env_test");
        return request;
    }
}
