package com.skillbridge.service;

/** How far a student is from one industry benchmark. */
public enum GapStatus {
    STRONG("Strong"),
    MODERATE("Moderate gap"),
    PRIORITY("Priority deficit");

    private final String label;

    GapStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
