package com.aitestpilot.workbench.usermanagement;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.junit.jupiter.api.Test;

import java.security.GeneralSecurityException;
import java.util.Base64;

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

    @Test
    void rejectsInvalidPbkdf2ParametersAndExcessiveIterations() {
        assertFalse(PasswordHasher.matches("Admin123!", "pbkdf2$65536$%%%$AQ=="));
        assertFalse(PasswordHasher.matches("Admin123!", "pbkdf2$0$AQ==$AQ=="));
        assertFalse(PasswordHasher.matches("Admin123!", "pbkdf2$-1$AQ==$AQ=="));
        assertFalse(PasswordHasher.matches("Admin123!", "pbkdf2$65536$$AQ=="));
        assertFalse(PasswordHasher.matches("Admin123!", "pbkdf2$65536$AQ==$"));
        assertFalse(PasswordHasher.matches("Admin123!", hashWithIterations("Admin123!", 1_000_001)));
    }

    private String hashWithIterations(String password, int iterations) {
        byte[] salt = new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return "pbkdf2$" + iterations + "$" + Base64.getEncoder().encodeToString(salt)
                    + "$" + Base64.getEncoder().encodeToString(key);
        } catch (GeneralSecurityException error) {
            throw new AssertionError(error);
        } finally {
            spec.clearPassword();
        }
    }
}
