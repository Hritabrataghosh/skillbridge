package com.skillbridge.auth;

import java.time.Instant;
import java.util.List;

/**
 * Storage contract for login records. Two implementations exist so the demo never
 * dies: MongoDB (used when a server is reachable) and a flat-file store (fallback).
 * Everything above this interface - AuthService, ApiServer, the React app - is
 * identical either way.
 */
public interface UserStore {

    UserAccount findByEmail(String email);

    boolean exists(String email);

    void insert(UserAccount account);

    void updateLastLogin(String email, Instant when);

    List<UserAccount> all();

    /** Human-readable description shown in the startup banner. */
    String describe();
}
