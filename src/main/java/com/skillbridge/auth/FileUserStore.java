package com.skillbridge.auth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Flat-file fallback for logins, used when MongoDB is not reachable (or when
 * SKILLBRIDGE_USER_STORE=file). Same pipe-delimited style as the rest of the
 * project, so a demo laptop with no database still has real authentication.
 */
public class FileUserStore implements UserStore {

    private final Path file;
    private final Map<String, UserAccount> byEmail = new LinkedHashMap<>();

    public FileUserStore(Path file) {
        this.file = file;
        load();
    }

    private synchronized void load() {
        byEmail.clear();
        if (!Files.exists(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.trim().isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\\|", -1);
                if (f.length < 9) {
                    continue;
                }
                UserAccount account = new UserAccount(f[0], f[1], f[2], Role.valueOf(f[3]),
                        f[4], f[5], f[6], Integer.parseInt(f[7]), Instant.parse(f[8]));
                if (f.length > 9 && !f[9].isEmpty()) {
                    account.setLastLoginAt(Instant.parse(f[9]));
                }
                byEmail.put(account.getEmail(), account);
            }
        } catch (IOException exception) {
            System.out.println("(could not read " + file + ": " + exception.getMessage() + ")");
        }
    }

    private synchronized void save() {
        List<String> lines = new ArrayList<>();
        lines.add("# email | name | rollNo | role | organization | passwordHash | salt | iterations | createdAt | lastLoginAt");
        for (UserAccount account : byEmail.values()) {
            lines.add(String.join("|", account.getEmail(), account.getName(), account.getRollNo(),
                    account.getRole().name(), account.getOrganization() == null ? "" : account.getOrganization(),
                    account.getPasswordHash(), account.getSalt(),
                    String.valueOf(account.getIterations()), account.getCreatedAt().toString(),
                    account.getLastLoginAt() == null ? "" : account.getLastLoginAt().toString()));
        }
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.out.println("(could not write " + file + ": " + exception.getMessage() + ")");
        }
    }

    @Override
    public synchronized UserAccount findByEmail(String email) {
        return email == null ? null : byEmail.get(email.toLowerCase());
    }

    @Override
    public synchronized boolean exists(String email) {
        return email != null && byEmail.containsKey(email.toLowerCase());
    }

    @Override
    public synchronized void insert(UserAccount account) {
        byEmail.put(account.getEmail().toLowerCase(), account);
        save();
    }

    @Override
    public synchronized void updateLastLogin(String email, Instant when) {
        UserAccount account = byEmail.get(email.toLowerCase());
        if (account != null) {
            account.setLastLoginAt(when);
            save();
        }
    }

    @Override
    public synchronized List<UserAccount> all() {
        return new ArrayList<>(byEmail.values());
    }

    @Override
    public String describe() {
        return "file store (" + file + ")";
    }
}
