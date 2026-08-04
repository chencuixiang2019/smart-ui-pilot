package com.aitestpilot.workbench.usermanagement;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserManagementStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void usersPersistWithPbkdf2HashAndReloadWithoutPlainPassword() throws Exception {
        Path dataFile = tempDir.resolve("user-management.json");
        UserManagementStore store = new UserManagementStore(new ObjectMapper(), dataFile);
        UserManagementService service = new UserManagementService(store);

        PlatformUserRequest request = new PlatformUserRequest();
        request.setName("持久化测试");
        request.setUsername("persist.qa");
        request.setEmail("persist.qa@example.com");
        request.setPassword("Strong123!");
        request.setRoleId("role_test_engineer");
        request.setScopeType("applications");
        request.setApplicationIds(Arrays.asList("app_001"));
        request.setStatus("enabled");
        service.createUser(request);

        String stored = new String(Files.readAllBytes(dataFile), StandardCharsets.UTF_8);
        assertTrue(stored.contains("pbkdf2$"));
        assertFalse(stored.contains("Strong123!"));

        UserManagementService reloaded = new UserManagementService(new UserManagementStore(new ObjectMapper(), dataFile));
        assertEquals(5, reloaded.users().size());
        assertEquals("persist.qa", reloaded.users().get(0).getUsername());
    }

    @Test
    void reloadAddsSettingsPermissionsOnlyToSystemAdministrator() throws Exception {
        Path dataFile = tempDir.resolve("user-management-permissions.json");
        UserManagementStore store = new UserManagementStore(new ObjectMapper(), dataFile);
        UserManagementService first = new UserManagementService(store);
        UserRole qaBefore = role(first.roles(), "role_qa_lead");

        UserManagementStore.State legacy = store.load();
        UserRole legacyAdmin = role(legacy.getRoles(), "role_system_admin");
        legacyAdmin.getPermissionKeys().remove("menu.settings.view");
        legacyAdmin.getPermissionKeys().remove("action.settings.manage");
        store.save(legacy);

        UserManagementService reloaded = new UserManagementService(
                new UserManagementStore(new ObjectMapper(), dataFile));

        assertTrue(role(reloaded.roles(), "role_system_admin").getPermissionKeys()
                .contains("menu.settings.view"));
        assertTrue(role(reloaded.roles(), "role_system_admin").getPermissionKeys()
                .contains("action.settings.manage"));
        assertEquals(qaBefore.getPermissionKeys(), role(reloaded.roles(), "role_qa_lead").getPermissionKeys());
    }

    private UserRole role(java.util.List<UserRole> roles, String id) {
        for (UserRole role : roles) {
            if (id.equals(role.getId())) return role;
        }
        throw new AssertionError("role not found: " + id);
    }
}
