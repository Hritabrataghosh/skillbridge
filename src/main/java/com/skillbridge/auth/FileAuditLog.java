package com.skillbridge.auth;

import com.skillbridge.repository.Csv;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Fallback audit trail: one pipe-delimited line per event in data/auth.log. */
public class FileAuditLog implements AuditLog {

    private final Path file;

    public FileAuditLog(Path dataDir) {
        this.file = dataDir.resolve("auth.log");
    }

    @Override
    public synchronized void record(String event, String email, String role, String detail,
                                    String ip, String userAgent) {
        try {
            Files.createDirectories(file.getParent());
            String line = Csv.join(java.util.Arrays.asList(Instant.now().toString(), event,
                    email, role, ip, detail, userAgent));
            Files.write(file, Collections.singletonList(line), StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // an audit trail must never break a sign-in
        }
    }

    @Override
    public synchronized List<AuditEntry> recent(int limit) {
        List<AuditEntry> entries = new ArrayList<>();
        try {
            if (!Files.exists(file)) {
                return entries;
            }
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = lines.size() - 1; i >= 0 && entries.size() < limit; i--) {
                String[] f = Csv.split(lines.get(i));
                if (f.length < 7) {
                    continue;
                }
                entries.add(new AuditEntry(f[1], f[2], f[3], f[5], f[4], f[6], f[0]));
            }
        } catch (IOException ignored) {
            return entries;
        }
        return entries;
    }

    @Override
    public String describe() {
        return "file log (" + file + ")";
    }
}
