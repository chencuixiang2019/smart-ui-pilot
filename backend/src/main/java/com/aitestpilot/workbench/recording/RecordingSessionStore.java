package com.aitestpilot.workbench.recording;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class RecordingSessionStore {

    private final ObjectMapper objectMapper;
    private final Path dataFile;

    @Autowired
    public RecordingSessionStore(
            ObjectMapper objectMapper,
            @Value("${aitestpilot.recordings.data.path:}") String configuredPath,
            @Value("${aitestpilot.recordings.persistence.enabled:true}") boolean persistenceEnabled) {
        this(objectMapper, persistenceEnabled ? resolveDataFile(configuredPath) : null);
    }

    RecordingSessionStore(ObjectMapper objectMapper, Path dataFile) {
        this.objectMapper = objectMapper.copy()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.dataFile = dataFile;
    }

    static RecordingSessionStore disabled() {
        return new RecordingSessionStore(new ObjectMapper(), null);
    }

    public synchronized List<RecordingSession> load() {
        if (dataFile == null || !Files.isRegularFile(dataFile)) {
            return Collections.emptyList();
        }
        try {
            RecordingStoreData stored = objectMapper.readValue(dataFile.toFile(), RecordingStoreData.class);
            return stored.getRecordings() == null
                    ? Collections.<RecordingSession>emptyList()
                    : new ArrayList<RecordingSession>(stored.getRecordings());
        } catch (IOException error) {
            throw new IllegalStateException("无法读取录制任务持久化数据", error);
        }
    }

    public synchronized void save(List<RecordingSession> recordings) {
        if (dataFile == null) {
            return;
        }
        Path parent = dataFile.getParent();
        Path temporary = dataFile.resolveSibling(dataFile.getFileName().toString() + ".tmp");
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            objectMapper.writeValue(temporary.toFile(), new RecordingStoreData(recordings));
            try {
                Files.move(temporary, dataFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            throw new IllegalStateException("无法保存录制任务持久化数据", error);
        }
    }

    private static Path resolveDataFile(String configuredPath) {
        String configured = configuredPath;
        if (configured == null || configured.trim().isEmpty()) {
            configured = System.getProperty("aitestpilot.recordings.data.path");
        }
        if (configured == null || configured.trim().isEmpty()) {
            configured = System.getenv("AITESTPILOT_RECORDINGS_DATA_PATH");
        }
        if (configured != null && !configured.trim().isEmpty()) {
            return Paths.get(configured.trim()).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.dir"), ".aitestpilot", "recordings.json")
                .toAbsolutePath().normalize();
    }

    public static class RecordingStoreData {
        private List<RecordingSession> recordings = new ArrayList<RecordingSession>();

        public RecordingStoreData() {
        }

        RecordingStoreData(List<RecordingSession> recordings) {
            this.recordings = recordings == null
                    ? new ArrayList<RecordingSession>()
                    : new ArrayList<RecordingSession>(recordings);
        }

        public List<RecordingSession> getRecordings() {
            return recordings;
        }

        public void setRecordings(List<RecordingSession> recordings) {
            this.recordings = recordings;
        }
    }
}
