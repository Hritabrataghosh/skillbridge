package com.skillbridge.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A student with an assessed skill profile and a verified credential wallet. */
public class Student {
    private final String rollNo;
    private final String name;
    private final String branch;
    private double cgpa;
    private final int graduationYear;
    private final Map<String, Integer> skillScores = new LinkedHashMap<>();
    private final Set<String> certifications = new LinkedHashSet<>();

    public Student(String rollNo, String name, String branch, double cgpa, int graduationYear) {
        this.rollNo = rollNo;
        this.name = name;
        this.branch = branch;
        this.cgpa = cgpa;
        this.graduationYear = graduationYear;
    }

    /** Copy constructor - used by the what-if simulator so the real profile is never mutated. */
    public Student(Student other) {
        this(other.rollNo, other.name, other.branch, other.cgpa, other.graduationYear);
        this.skillScores.putAll(other.skillScores);
        this.certifications.addAll(other.certifications);
    }

    public String getRollNo() {
        return rollNo;
    }

    public String getName() {
        return name;
    }

    public String getBranch() {
        return branch;
    }

    public double getCgpa() {
        return cgpa;
    }

    public void setCgpa(double cgpa) {
        this.cgpa = cgpa;
    }

    public int getGraduationYear() {
        return graduationYear;
    }

    public Map<String, Integer> getSkillScores() {
        return Collections.unmodifiableMap(skillScores);
    }

    public Set<String> getCertifications() {
        return Collections.unmodifiableSet(certifications);
    }

    public void addCertification(String certification) {
        if (certification != null && !certification.trim().isEmpty()) {
            certifications.add(certification.trim());
        }
    }

    /** Records an assessed level. Values outside 0-100 are clamped, never trusted blindly. */
    public void setSkillLevel(String skillName, int level) {
        int safeLevel = Math.max(0, Math.min(100, level));
        skillScores.put(skillName, safeLevel);
    }

    /** Missing skill means "not assessed yet", which the engine treats as level 0. */
    public int skillLevel(String skillName) {
        for (Map.Entry<String, Integer> entry : skillScores.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(skillName)) {
                return entry.getValue();
            }
        }
        return 0;
    }

    public double averageSkillLevel() {
        if (skillScores.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (int level : skillScores.values()) {
            sum += level;
        }
        return sum / skillScores.size();
    }

    @Override
    public String toString() {
        return rollNo + " | " + name + " | " + branch + " | CGPA " + cgpa
                + " | skills assessed: " + skillScores.size();
    }
}
