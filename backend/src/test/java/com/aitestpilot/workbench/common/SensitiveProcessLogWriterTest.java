package com.aitestpilot.workbench.common;

import org.junit.jupiter.api.Test;

import java.io.File;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveProcessLogWriterTest {

    @Test
    void redactsWindowsAndForwardSlashStorageStatePaths() {
        String path = new File(".aitestpilot/auth-states/auth_1001.json").getAbsolutePath();
        String log = "failed to read " + path + "\nfailed to read " + path.replace('\\', '/');

        String redacted = SensitiveProcessLogWriter.redact(log, path);

        assertThat(redacted).contains("[AUTH_STATE_PATH]");
        assertThat(redacted).doesNotContain(path);
        assertThat(redacted).doesNotContain(path.replace('\\', '/'));
    }
}
