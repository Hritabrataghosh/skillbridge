package com.skillbridge.repository;

import com.skillbridge.model.Skill;
import com.skillbridge.model.SkillCategory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Canonical skill taxonomy of the portal. Recruiters and students both pick from
 * this list so that matching never compares "Java" with "JAVA programming".
 */
public final class SkillCatalog {
    private static final Map<String, Skill> SKILLS = new LinkedHashMap<>();

    static {
        add("Java", SkillCategory.TECHNICAL);
        add("Python", SkillCategory.TECHNICAL);
        add("SQL", SkillCategory.TECHNICAL);
        add("DSA", SkillCategory.TECHNICAL);
        add("OOP Design", SkillCategory.TECHNICAL);
        add("Spring Boot", SkillCategory.TOOLING);
        add("REST API", SkillCategory.TOOLING);
        add("Git", SkillCategory.TOOLING);
        add("Linux", SkillCategory.TOOLING);
        add("React", SkillCategory.TOOLING);
        add("Machine Learning", SkillCategory.TECHNICAL);
        add("Data Cleaning", SkillCategory.TECHNICAL);
        add("Cloud (AWS)", SkillCategory.TOOLING);
        add("Unit Testing", SkillCategory.TOOLING);
        add("Communication", SkillCategory.SOFT_SKILL);
        add("Problem Solving", SkillCategory.SOFT_SKILL);
        add("Teamwork", SkillCategory.SOFT_SKILL);
        add("Documentation", SkillCategory.SOFT_SKILL);
    }

    private SkillCatalog() {
    }

    private static void add(String name, SkillCategory category) {
        Skill skill = new Skill(name, category);
        SKILLS.put(skill.getName().toLowerCase(), skill);
    }

    /** Looks a skill up case-insensitively and registers unknown ones as technical. */
    public static Skill resolve(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill name cannot be blank");
        }
        String key = name.trim().toLowerCase();
        Skill existing = SKILLS.get(key);
        if (existing != null) {
            return existing;
        }
        Skill created = new Skill(name.trim(), SkillCategory.TECHNICAL);
        SKILLS.put(key, created);
        return created;
    }

    public static boolean exists(String name) {
        return name != null && SKILLS.containsKey(name.trim().toLowerCase());
    }

    public static List<Skill> all() {
        return Collections.unmodifiableList(new ArrayList<>(SKILLS.values()));
    }

    public static List<Skill> byCategory(SkillCategory category) {
        List<Skill> result = new ArrayList<>();
        for (Skill skill : SKILLS.values()) {
            if (skill.getCategory() == category) {
                result.add(skill);
            }
        }
        return result;
    }

    public static String asCsvList() {
        StringBuilder builder = new StringBuilder();
        for (Skill skill : SKILLS.values()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(skill.getName());
        }
        return builder.toString();
    }
}
