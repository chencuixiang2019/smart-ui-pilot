package com.aitestpilot.workbench.usermanagement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void verifiesValidPbkdf2PasswordAndRejectsInvalidOrDamagedHashes() {
        String hash = PasswordHasher.hash("Admin123!");

        assertTrue(PasswordHasher.matches("Admin123!", hash));
        assertFalse(PasswordHasher.matches("wrong", hash));
        assertFalse(PasswordHasher.matches("Admin123!", "pbkdf2$bad"));
    }
}
