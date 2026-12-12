package com.skillbridge.repository;

import java.nio.file.Path;

/**
 * Builds the data mirror. Never throws: a missing driver or a stopped database
 * simply means "no mirror", and the app keeps using the flat files.
 *
 * <p>Mode comes from SKILLBRIDGE_DATA_STORE = auto | file | mongo (default auto).</p>
 */
public final class DataSyncs {

    private DataSyncs() {
    }

    public static DataSync create(Path dataDir) {
        String mode = mode();
        if ("file".equals(mode)) {
            return null;
        }
        try {
            return MongoDataSync.connect(uri());
        } catch (Throwable problem) {
            String reason = problem.getClass().getSimpleName()
                    + (problem.getMessage() == null ? "" : ": " + firstLine(problem.getMessage()));
            System.out.println("  data store      : MongoDB unavailable (" + reason + ")");
            System.out.println("                    keeping data/*.txt as the only store");
            if ("mongo".equals(mode)) {
                System.out.println("                    SKILLBRIDGE_DATA_STORE=mongo was requested - "
                        + "start MongoDB or switch to 'auto'/'file'");
            }
            return null;
        }
    }

    static String mode() {
        return env("SKILLBRIDGE_DATA_STORE", "auto").toLowerCase();
    }

    static String uri() {
        return env("SKILLBRIDGE_DATA_URI", env("MONGODB_URI", "mongodb://localhost:27017"));
    }

    static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private static String firstLine(String text) {
        int cut = text.indexOf('\n');
        return cut < 0 ? text : text.substring(0, cut);
    }
}
