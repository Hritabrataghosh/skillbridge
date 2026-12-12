package com.skillbridge.auth;

import java.nio.file.Path;

/**
 * Chooses the login store: MongoDB when reachable, otherwise the flat-file
 * fallback. Override with the environment variables
 * {@code SKILLBRIDGE_USER_STORE=file|mongo} and {@code MONGODB_URI}.
 */
public final class UserStoreFactory {

    private UserStoreFactory() {
    }

    /** Connection string used by every Mongo-backed component. */
    public static String mongoUri() {
        String uri = System.getenv("MONGODB_URI");
        return uri == null || uri.trim().isEmpty() ? MongoUserStore.DEFAULT_URI : uri.trim();
    }

    public static UserStore create(Path dataDir) {
        String preference = System.getenv().getOrDefault("SKILLBRIDGE_USER_STORE", "auto");
        String uri = mongoUri();
        if ("file".equalsIgnoreCase(preference)) {
            return new FileUserStore(dataDir.resolve("users.txt"));
        }
        try {
            MongoUserStore store = new MongoUserStore(uri);
            System.out.println("  user store      : MongoDB at " + uri);
            return store;
        } catch (RuntimeException exception) {
            String reason = exception.getClass().getSimpleName();
            System.out.println("  user store      : MongoDB unavailable (" + reason + " at " + uri + ")");
            System.out.println("                    falling back to data/users.txt");
            if ("mongo".equalsIgnoreCase(preference)) {
                throw new IllegalStateException("MongoDB required but unreachable: " + uri, exception);
            }
            return new FileUserStore(dataDir.resolve("users.txt"));
        }
    }
}
