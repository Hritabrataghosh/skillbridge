package com.skillbridge.model;

import java.util.Objects;

/** A canonical, industry-recognised skill in the portal's skill taxonomy. */
public class Skill {
    private final String name;
    private final SkillCategory category;

    public Skill(String name, SkillCategory category) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill name cannot be blank");
        }
        this.name = name.trim();
        this.category = Objects.requireNonNull(category, "category");
    }

    public String getName() {
        return name;
    }

    public SkillCategory getCategory() {
        return category;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Skill)) {
            return false;
        }
        return name.equalsIgnoreCase(((Skill) other).name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase().hashCode();
    }

    @Override
    public String toString() {
        return name + " [" + category.label() + "]";
    }
}
