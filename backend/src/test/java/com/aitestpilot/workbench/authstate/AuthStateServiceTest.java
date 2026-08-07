package com.aitestpilot.workbench.authstate;

import com.aitestpilot.workbench.data.DataManagementService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthStateServiceTest {

    @TempDir
    Path tempDirectory;

    @Test
    void disabledProfileCannotBeValidated() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateService service = service(launcher, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        writeStorageState(service.stateFile(profile.getId()));
        service.validate(profile.getId());
        service.updateStatus(profile.getId(), status("disabled"));

        assertThatThrownBy(() -> service.validate(profile.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("已禁用");
        assertThat(service.list().get(0).getStatus()).isEqualTo("disabled");
        verify(launcher).stop(profile.getId());
    }

    @Test
    void deletingProfileStopsActiveBrowserCapture() {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateService service = service(launcher, new DataManagementService());
        AuthStateProfile profile = service.create(request());

        service.delete(profile.getId());

        verify(launcher).stop(profile.getId());
    }

    @Test
    void emptyStorageStateIsNotAcceptedAsAuthenticated() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateService service = service(launcher, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        Files.write(service.stateFile(profile.getId()).toPath(),
                "{\"cookies\":[],\"origins\":[]}".getBytes(StandardCharsets.UTF_8));

        AuthStateProfile validated = service.validate(profile.getId());

        assertThat(validated.getStatus()).isEqualTo("invalid");
        assertThat(validated.isStateAvailable()).isFalse();
    }

    @Test
    void browserValidationFailureRejectsStructurallyValidState() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateValidator validator = mock(AuthStateValidator.class);
        AuthStateService service = service(launcher, validator, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        writeStorageState(service.stateFile(profile.getId()));
        when(validator.validate(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenReturn(AuthStateValidation.failed("redirect", "登录态已跳回登录页", "https://test.shop.com/login"));

        AuthStateProfile validated = service.validate(profile.getId());

        assertThat(validated.getStatus()).isEqualTo("invalid");
        assertThat(validated.getCaptureMessage()).contains("跳回登录页");
        assertThat(validated.getVersion()).isZero();
    }

    @Test
    void recordingTargetValidationRejectsAStaleStateBeforeUse() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateValidator validator = mock(AuthStateValidator.class);
        AuthStateService service = service(launcher, validator, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        writeStorageState(service.stateFile(profile.getId()));
        when(validator.validate(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenReturn(AuthStateValidation.success("https://test.shop.com/orders"))
                .thenReturn(AuthStateValidation.failed(
                        "redirect", "登录态已跳回登录页", "https://test.shop.com/#/login"));
        service.validate(profile.getId());

        assertThatThrownBy(() -> service.requireUsableForTarget(
                profile.getId(), "app_001", "env_test", "https://test.shop.com/#/checkout"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("登录态已失效");
        assertThat(service.list().get(0).getStatus()).isEqualTo("invalid");
        verify(validator).validate(
                argThat(candidate -> "https://test.shop.com/#/checkout".equals(candidate.getValidateUrl())),
                any(AuthStateArtifacts.class));
    }

    @Test
    void structurallyValidStateCanRecoverFromTransientInvalidStatus() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateValidator validator = mock(AuthStateValidator.class);
        AuthStateService service = service(launcher, validator, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        writeStorageState(service.stateFile(profile.getId()));
        when(validator.validate(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenReturn(AuthStateValidation.failed(
                        "runtime", "临时验证失败", "https://test.shop.com/orders"))
                .thenReturn(AuthStateValidation.success("https://test.shop.com/#/checkout"));
        service.validate(profile.getId());

        AuthStateProfile recovered = service.requireUsableForTarget(
                profile.getId(), "app_001", "env_test", "https://test.shop.com/#/checkout");

        assertThat(recovered.getStatus()).isEqualTo("valid");
        verify(validator).validate(
                argThat(candidate -> "https://test.shop.com/#/checkout".equals(candidate.getValidateUrl())),
                any(AuthStateArtifacts.class));
    }

    @Test
    void captureLaunchFailurePreservesExistingValidState() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateService service = service(launcher, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        writeStorageState(service.stateFile(profile.getId()));
        service.validate(profile.getId());
        when(launcher.launch(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenThrow(new IllegalStateException("Playwright unavailable"));

        assertThatThrownBy(() -> service.capture(profile.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Playwright unavailable");
        assertThat(service.stateFile(profile.getId())).isFile();
        assertThat(service.list().get(0).getStatus()).isEqualTo("valid");
    }

    @Test
    void successfulCapturePromotesPendingStateOnlyAfterValidation() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateService service = service(launcher, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        when(launcher.launch(any(AuthStateProfile.class), any(AuthStateArtifacts.class))).thenAnswer(invocation -> {
            writeStorageState(((AuthStateArtifacts) invocation.getArgument(1)).getStorageState());
            return new AuthStateCaptureLaunch("started", "redacted", "登录窗口已启动");
        });

        AuthStateProfile capturing = service.capture(profile.getId());

        assertThat(capturing.getStatus()).isEqualTo("capturing");
        assertThat(service.stateFile(profile.getId())).doesNotExist();
        assertThat(service.captureStateFile(profile.getId())).isFile();

        AuthStateProfile validated = service.validate(profile.getId());

        assertThat(validated.getStatus()).isEqualTo("valid");
        assertThat(validated.getVersion()).isEqualTo(1);
        assertThat(service.stateFile(profile.getId())).isFile();
        assertThat(service.captureStateFile(profile.getId())).doesNotExist();
        verify(launcher).stop(profile.getId());
    }

    @Test
    void validationClosesVisibleCaptureBeforeStartingHeadlessBrowser() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        AuthStateValidator validator = mock(AuthStateValidator.class);
        AuthStateService service = service(launcher, validator, new DataManagementService());
        AuthStateProfile profile = service.create(request());
        when(launcher.launch(any(AuthStateProfile.class), any(AuthStateArtifacts.class))).thenAnswer(invocation -> {
            writeStorageState(((AuthStateArtifacts) invocation.getArgument(1)).getStorageState());
            return new AuthStateCaptureLaunch("started", "redacted", "登录窗口已启动");
        });
        when(validator.validate(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenReturn(AuthStateValidation.success("https://test.shop.com/orders"));

        service.capture(profile.getId());
        service.validate(profile.getId());

        org.mockito.InOrder order = inOrder(launcher, validator);
        order.verify(launcher).stop(profile.getId());
        order.verify(validator).validate(any(AuthStateProfile.class), any(AuthStateArtifacts.class));
    }

    @Test
    void deletedApplicationBlocksExistingAuthenticationState() throws Exception {
        AuthStateCaptureLauncher launcher = mock(AuthStateCaptureLauncher.class);
        DataManagementService dataManagementService = new DataManagementService();
        AuthStateService service = service(launcher, dataManagementService);
        AuthStateProfile profile = service.create(request());
        writeStorageState(service.stateFile(profile.getId()));
        service.validate(profile.getId());
        dataManagementService.deleteApplication("app_001");

        assertThatThrownBy(() -> service.requireUsable(profile.getId(), "app_001", "env_test"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("被测应用");
    }

    @Test
    void legacyValidProfileRequiresRecaptureAndReceivesSafeDefaults() throws Exception {
        AuthStateProfile legacy = new AuthStateProfile();
        legacy.setId("auth_legacy");
        legacy.setName("Legacy login");
        legacy.setAppId("app_001");
        legacy.setAppName("Shop");
        legacy.setEnvId("env_test");
        legacy.setEnvName("test");
        legacy.setRole("buyer");
        legacy.setLoginUrl("https://test.shop.com/");
        legacy.setValidateUrl("https://test.shop.com/#/home");
        legacy.setStatus("valid");
        legacy.setStatusTone("ok");
        legacy.setVersion(1);
        legacy.setStateAvailable(true);
        Files.write(tempDirectory.resolve("profiles.json"),
                new ObjectMapper().writeValueAsBytes(Collections.singletonList(legacy)));
        writeStorageState(tempDirectory.resolve("auth_legacy.json").toFile());

        AuthStateService service = service(mock(AuthStateCaptureLauncher.class), new DataManagementService());
        AuthStateProfile loaded = service.list().get(0);

        assertThat(loaded.getCaptureMode()).isEqualTo("browser");
        assertThat(loaded.getTimeoutSeconds()).isEqualTo(60);
        assertThat(loaded.getSuccessSelector()).isEmpty();
        assertThat(loaded.getStatus()).isEqualTo("invalid");
    }

    private AuthStateService service(AuthStateCaptureLauncher launcher,
                                     DataManagementService dataManagementService) {
        AuthStateValidator validator = mock(AuthStateValidator.class);
        when(validator.validate(any(AuthStateProfile.class), any(AuthStateArtifacts.class)))
                .thenReturn(AuthStateValidation.success("https://test.shop.com/orders"));
        return service(launcher, validator, dataManagementService);
    }

    private AuthStateService service(AuthStateCaptureLauncher launcher,
                                     AuthStateValidator validator,
                                     DataManagementService dataManagementService) {
        return new AuthStateService(launcher, validator, mock(AuthStateScriptService.class), dataManagementService,
                new ObjectMapper(), tempDirectory.toString());
    }

    private AuthStateProfileRequest request() {
        AuthStateProfileRequest request = new AuthStateProfileRequest();
        request.setName("测试买家登录态");
        request.setAppId("app_001");
        request.setEnvId("env_test");
        request.setRole("普通用户");
        request.setLoginUrl("https://test.shop.com/login");
        request.setValidateUrl("https://test.shop.com/orders");
        return request;
    }

    private AuthStateStatusRequest status(String value) {
        AuthStateStatusRequest request = new AuthStateStatusRequest();
        request.setStatus(value);
        return request;
    }

    private void writeStorageState(File file) throws Exception {
        Files.write(file.toPath(), ("{\"cookies\":[{\"name\":\"SESSION\",\"value\":\"test\","
                + "\"domain\":\"test.shop.com\",\"path\":\"/\",\"expires\":-1,"
                + "\"httpOnly\":true,\"secure\":true,\"sameSite\":\"Lax\"}],"
                + "\"origins\":[]}").getBytes(StandardCharsets.UTF_8));
    }
}
