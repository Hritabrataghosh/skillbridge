package com.skillbridge.model;

/** The three opportunity types the SIH-26044 statement asks for. */
public enum OpportunityType {
    INTERNSHIP("Internship"),
    PLACEMENT("Placement / Job"),
    FACULTY_FDP("Faculty / FDP");

    private final String label;

    OpportunityType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static OpportunityType fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("type is required");
        }
        String key = raw.trim().toUpperCase();
        for (OpportunityType type : values()) {
            if (type.name().equals(key) || type.label().toUpperCase().equals(key)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown opportunity type: " + raw);
    }
}
