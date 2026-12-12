package com.skillbridge.model;

/** Broad bucket a skill belongs to, used by the analytics and UI layers. */
public enum SkillCategory {
    TECHNICAL("Technical"),
    TOOLING("Tool / Platform"),
    SOFT_SKILL("Soft Skill");

    private final String label;

    SkillCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
