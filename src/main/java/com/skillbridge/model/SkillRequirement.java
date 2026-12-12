package com.skillbridge.model;

/**
 * One line of a job / internship posting: which skill, how much of it
 * (0-100 industry benchmark) and how important it is (weight >= 0.1).
 */
public class SkillRequirement {
    private final String skillName;
    private final int requiredLevel;
    private final double weight;

    public SkillRequirement(String skillName, int requiredLevel, double weight) {
        if (skillName == null || skillName.trim().isEmpty()) {
            throw new IllegalArgumentException("Required skill name cannot be blank");
        }
        if (requiredLevel < 0 || requiredLevel > 100) {
            throw new IllegalArgumentException("requiredLevel must be between 0 and 100");
        }
        if (weight <= 0) {
            throw new IllegalArgumentException("weight must be greater than 0");
        }
        this.skillName = skillName.trim();
        this.requiredLevel = requiredLevel;
        this.weight = weight;
    }

    public String getSkillName() {
        return skillName;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public double getWeight() {
        return weight;
    }

    @Override
    public String toString() {
        return skillName + " >= " + requiredLevel + " (weight " + weight + ")";
    }
}
