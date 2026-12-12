package com.skillbridge.model;

/** Recruitment pipeline stages used by students and recruiters. */
public enum ApplicationStatus {
    APPLIED("Applied"),
    UNDER_REVIEW("Under Review"),
    SHORTLISTED("Shortlisted"),
    INTERVIEW("Interview"),
    SELECTED("Selected"),
    REJECTED("Rejected");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Next stage in the happy path, or null when the application is finished. */
    public ApplicationStatus next() {
        switch (this) {
            case APPLIED:
                return UNDER_REVIEW;
            case UNDER_REVIEW:
                return SHORTLISTED;
            case SHORTLISTED:
                return INTERVIEW;
            case INTERVIEW:
                return SELECTED;
            default:
                return null;
        }
    }

    public static ApplicationStatus fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("status is required");
        }
        String key = raw.trim().toUpperCase().replace(' ', '_');
        for (ApplicationStatus status : values()) {
            if (status.name().equals(key)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown status: " + raw);
    }
}
