package com.skillbridge.auth;

import java.time.Instant;

/**
 * One login record. The password is never stored - only a PBKDF2 hash and its
 * salt - even though the password itself is the user's roll number.
 */
public class UserAccount {
    private final String email;
    private final String name;
    private final String rollNo;
    private final Role role;
    private final String organization;
    private final String passwordHash;
    private final String salt;
    private final int iterations;
    private final Instant createdAt;
    private Instant lastLoginAt;

    public UserAccount(String email, String name, String rollNo, Role role, String organization,
                       String passwordHash, String salt, int iterations, Instant createdAt) {
        this.email = email;
        this.name = name;
        this.rollNo = rollNo;
        this.role = role;
        this.organization = organization;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.iterations = iterations;
        this.createdAt = createdAt;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getRollNo() {
        return rollNo;
    }

    public Role getRole() {
        return role;
    }

    public String getOrganization() {
        return organization;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public int getIterations() {
        return iterations;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(Instant lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    @Override
    public String toString() {
        return email + " (" + role.label() + ")";
    }
}
