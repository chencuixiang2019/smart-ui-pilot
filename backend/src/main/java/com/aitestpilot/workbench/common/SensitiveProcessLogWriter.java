package com.aitestpilot.workbench.common;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;

public final class SensitiveProcessLogWriter {

    private SensitiveProcessLogWriter() {
    }

    public static Thread redirect(Process process, File logFile, String... sensitiveValues) {
        Thread thread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
                 BufferedWriter writer = Files.newBufferedWriter(logFile.toPath(), StandardCharsets.UTF_8,
                         StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    writer.write(redact(line, sensitiveValues));
                    writer.newLine();
                    writer.flush();
                }
            } catch (IOException ignored) {
                // Process status remains authoritative when diagnostic logging is unavailable.
            }
        }, "aitestpilot-sensitive-log-writer");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    public static void await(Thread thread) {
        if (thread == null) {
            return;
        }
        try {
            thread.join(2000L);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    public static String redact(String text, String... sensitiveValues) {
        if (text == null || sensitiveValues == null) {
            return text;
        }
        String result = text;
        for (String value : sensitiveValues) {
            if (value == null || value.trim().isEmpty()) {
                continue;
            }
            result = result
                    .replace(value.replace("\\", "\\\\"), "[AUTH_STATE_PATH]")
                    .replace(value.replace('\\', '/'), "[AUTH_STATE_PATH]")
                    .replace(value, "[AUTH_STATE_PATH]");
        }
        return result;
    }
}
