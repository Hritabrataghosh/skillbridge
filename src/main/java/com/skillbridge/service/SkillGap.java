package com.skillbridge.service;

/** One explainable line of a match result: student vs industry requirement. */
public class SkillGap {
    private final String skillName;
    private final int requiredLevel;
    private final int studentLevel;
    private final double weight;

    public SkillGap(String skillName, int requiredLevel, int studentLevel, double weight) {
        this.skillName = skillName;
        this.requiredLevel = requiredLevel;
        this.studentLevel = studentLevel;
        this.weight = weight;
    }

    public String getSkillName() {
        return skillName;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public int getStudentLevel() {
        return studentLevel;
    }

    public double getWeight() {
        return weight;
    }

    public int deficit() {
        return Math.max(0, requiredLevel - studentLevel);
    }

    public int surplus() {
        return Math.max(0, studentLevel - requiredLevel);
    }

    /**
     * Same thresholds the SIH statement implies: meeting the benchmark is strong,
     * a small shortfall is bridgeable, a large one is the student's top priority.
     */
    public GapStatus status() {
        if (studentLevel >= requiredLevel) {
            return GapStatus.STRONG;
        }
        if (deficit() <= 20) {
            return GapStatus.MODERATE;
        }
        return GapStatus.PRIORITY;
    }

    public String explain() {
        if (status() == GapStatus.STRONG) {
            return skillName + ": " + studentLevel + "/" + requiredLevel + " met (+" + surplus() + ")";
        }
        return skillName + ": " + studentLevel + "/" + requiredLevel + " short by " + deficit()
                + " (" + status().label() + ")";
    }

    @Override
    public String toString() {
        return explain();
    }
}
