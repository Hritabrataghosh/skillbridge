package com.skillbridge.auth;

import java.util.List;

/**
 * Append-only trail of who registered, signed in, failed to sign in and signed
 * out. Stored in MongoDB collection <code>skillbridge.authlog</code> when the
 * database is available, otherwise in <code>data/auth.log</code>.
 */
public interface AuditLog {

    String REGISTER = "REGISTER";
    String REGISTER_FAILED = "REGISTER_FAILED";
    String LOGIN_OK = "LOGIN_OK";
    String LOGIN_FAILED = "LOGIN_FAILED";
    String LOGOUT = "LOGOUT";

    void record(String event, String email, String role, String detail, String ip, String userAgent);

    /** Newest first. */
    List<AuditEntry> recent(int limit);

    String describe();
}
