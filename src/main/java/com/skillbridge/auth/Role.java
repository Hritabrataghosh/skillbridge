package com.skillbridge.auth;

/** The three actors of the SIH26044 statement, now enforced by the API. */
public enum Role {
    STUDENT("Student"),
    RECRUITER("Recruiter"),
    OFFICER("Placement Officer");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Role fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Role is required");
        }
        String key = raw.trim().toUpperCase().replace(' ', '_');
        for (Role role : values()) {
            if (role.name().equals(key) || role.label().toUpperCase().equals(key)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + raw);
    }
}
