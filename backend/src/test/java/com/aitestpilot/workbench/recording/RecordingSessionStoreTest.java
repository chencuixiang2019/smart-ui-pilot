package com.aitestpilot.workbench.recording;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecordingSessionStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void savesAndRestoresExistingRecordingDataWithoutPersistingAuthenticationArtifactPaths() {
        Path dataFile = tempDir.resolve("recordings.json");
        RecordingSessionStore store = new RecordingSessionStore(new ObjectMapper(), dataFile);
        RecordingSession source = new RecordingSession();
        source.setId("rec_1001");
        source.setRecordingName("bug_ticket");
        source.setStatus("script_review");
        source.setAuthProfileId("auth_1002");
        source.setAuthProfileName("tk登录态");
        source.setAuthProfileVersion(2);
        source.setAuthStatePath("C:\\private\\storage-state.json");
        source.setRawRecordingDraft("def test_example(page):\n    page.goto('https://example.test')\n");

        store.save(Collections.singletonList(source));
        List<RecordingSession> restored = store.load();

        assertThat(restored).hasSize(1);
        assertThat(restored.get(0).getId()).isEqualTo("rec_1001");
        assertThat(restored.get(0).getRecordingName()).isEqualTo("bug_ticket");
        assertThat(restored.get(0).getStatus()).isEqualTo("script_review");
        assertThat(restored.get(0).getAuthProfileId()).isEqualTo("auth_1002");
        assertThat(restored.get(0).getRawRecordingDraft()).contains("page.goto");
        assertThat(restored.get(0).rawAuthStatePath()).isNull();
    }
}
