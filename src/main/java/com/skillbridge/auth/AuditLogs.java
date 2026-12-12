package com.skillbridge.auth;

import java.nio.file.Path;

/**
 * Picks the audit trail: MongoDB when reachable, otherwise data/auth.log.
 * Accepts no configuration beyond the usual connection variables, and never
 * throws - auditing is best effort.
 */
public final class AuditLogs {

    private AuditLogs() {
    }

    public static AuditLog create(Path dataDir) {
        String mode = System.getenv("SKILLBRIDGE_AUDIT_STORE");
        if (mode == null || mode.trim().isEmpty()) {
            mode = System.getenv("SKILLBRIDGE_USER_STORE");
        }
        if (mode == null || mode.trim().isEmpty()) {
            mode = "auto";
        }
        mode = mode.trim().toLowerCase();
        if (!"file".equals(mode)) {
            try {
                return MongoAuditLog.connect(UserStoreFactory.mongoUri());
            } catch (Throwable problem) {
                // fall through to the file log; the user-store banner already says Mongo is down
            }
        }
        return new FileAuditLog(dataDir);
    }
}
