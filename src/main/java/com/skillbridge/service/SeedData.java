package com.skillbridge.service;

import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.OpportunityType;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;
import com.skillbridge.repository.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo dataset so the portal is useful the very first time it starts:
 * 12 students across 4 branches, 5 live postings from the three roles the
 * SIH statement describes, and a few applications already in the pipeline.
 * Delete /data/*.txt if you want a clean slate - the seeder runs again.
 */
public final class SeedData {

    private SeedData() {
    }

    public static void seed(DataStore store) {
        // ------------------------------ students ------------------------------
        addStudent(store, "21CSE001", "Aarav Mehta", "CSE", 8.4, 2027,
                new int[]{70, 65, 60, 55, 60, 70, 65, 40},
                "Oracle Java Foundations", "AWS Cloud Practitioner");
        addStudent(store, "21CSE002", "Diya Sharma", "CSE", 9.1, 2027,
                new int[]{90, 80, 85, 75, 80, 85, 90, 60},
                "Spring Boot REST Certificate", "NPTEL DSA (Elite)");
        addStudent(store, "21CSE003", "Rohan Das", "CSE", 7.2, 2027,
                new int[]{45, 50, 40, 30, 55, 45, 50, 25},
                "Git Intermediate");
        addStudent(store, "21CSE004", "Priya Verma", "CSE", 8.0, 2027,
                new int[]{75, 60, 70, 50, 65, 70, 60, 45},
                "Placement-prep DSA Sprint");
        addStudent(store, "21IT001", "Sneha Iyer", "IT", 8.8, 2027,
                new int[]{85, 75, 80, 65, 75, 80, 70, 55},
                "Full Stack Internship Certificate");
        addStudent(store, "21IT002", "Kabir Nair", "IT", 6.9, 2027,
                new int[]{40, 45, 35, 25, 50, 40, 45, 20},
                "Linux Basics");
        addStudent(store, "21IT003", "Farhan Khan", "IT", 7.5, 2027,
                new int[]{60, 70, 55, 45, 60, 55, 60, 35},
                "SQL for Data Analysis");
        addStudent(store, "21AI001", "Ishita Roy", "AIML", 9.3, 2027,
                new int[]{80, 70, 90, 60, 70, 85, 80, 90},
                "ML Specialisation", "Kaggle Competition Top 10%");
        addStudent(store, "21AI002", "Aditya Bose", "AIML", 7.8, 2027,
                new int[]{55, 60, 65, 40, 60, 55, 60, 70},
                "Pandas Data Cleaning Track");
        addStudent(store, "21AI003", "Tanmay Joshi", "AIML", 7.0, 2027,
                new int[]{50, 55, 45, 30, 45, 50, 55, 65},
                "Python Automation");
        addStudent(store, "21EC001", "Ananya Ghosh", "ECE", 8.1, 2027,
                new int[]{65, 55, 60, 35, 50, 60, 55, 50},
                "Embedded C Workshop");
        addStudent(store, "21EC002", "Vivek Menon", "ECE", 6.4, 2027,
                new int[]{35, 40, 30, 20, 40, 35, 40, 25},
                "Communication Skills Workshop");

        // ---------------------------- opportunities ---------------------------
        store.addOpportunity(new Opportunity("OPP-001", OpportunityType.INTERNSHIP,
                "AyurTech AI Labs", "Backend Developer Intern (Java)", "Pune", 25000,
                requirements(new Object[][]{
                        {"Java", 75, 1.5}, {"SQL", 65, 1.2}, {"Spring Boot", 60, 1.3},
                        {"Git", 50, 0.8}, {"Communication", 60, 0.7}})));

        store.addOpportunity(new Opportunity("OPP-002", OpportunityType.PLACEMENT,
                "TechCorp Solutions", "Software Engineer Trainee", "Bengaluru", 45000,
                requirements(new Object[][]{
                        {"DSA", 70, 2.0}, {"Java", 70, 1.2}, {"SQL", 60, 1.0},
                        {"Problem Solving", 70, 1.0}})));

        store.addOpportunity(new Opportunity("OPP-003", OpportunityType.INTERNSHIP,
                "Infosys Springboard", "Data Analytics Intern", "Remote", 15000,
                requirements(new Object[][]{
                        {"Python", 60, 1.2}, {"SQL", 70, 1.5}, {"Data Cleaning", 55, 1.0},
                        {"Communication", 55, 0.6}})));

        store.addOpportunity(new Opportunity("OPP-004", OpportunityType.PLACEMENT,
                "All India Institute of Ayurveda", "Health Informatics Associate", "New Delhi", 38000,
                requirements(new Object[][]{
                        {"Python", 65, 1.2}, {"Machine Learning", 60, 1.4},
                        {"Data Cleaning", 60, 0.9}, {"Documentation", 55, 0.8}})));

        store.addOpportunity(new Opportunity("OPP-005", OpportunityType.FACULTY_FDP,
                "NIT Tiruchirappalli", "FDP: Health Informatics & Research Collaboration", "Tiruchirappalli", 0,
                requirements(new Object[][]{
                        {"Machine Learning", 55, 1.0}, {"Documentation", 65, 1.0},
                        {"Communication", 70, 1.0}})));

        // ---------------------------- applications ----------------------------
        addApplication(store, 1, "21CSE002", "OPP-002", 88.4, ApplicationStatus.INTERVIEW,
                LocalDate.now().minusDays(12));
        addApplication(store, 2, "21IT001", "OPP-001", 82.1, ApplicationStatus.SHORTLISTED,
                LocalDate.now().minusDays(9));
        addApplication(store, 3, "21AI001", "OPP-004", 86.7, ApplicationStatus.SELECTED,
                LocalDate.now().minusDays(21));
        addApplication(store, 4, "21CSE001", "OPP-001", 71.3, ApplicationStatus.UNDER_REVIEW,
                LocalDate.now().minusDays(7));
        addApplication(store, 5, "21AI002", "OPP-003", 74.9, ApplicationStatus.APPLIED,
                LocalDate.now().minusDays(3));
        addApplication(store, 6, "21EC002", "OPP-002", 41.2, ApplicationStatus.REJECTED,
                LocalDate.now().minusDays(15));
        addApplication(store, 7, "21IT003", "OPP-003", 78.6, ApplicationStatus.UNDER_REVIEW,
                LocalDate.now().minusDays(5));
    }

    private static void addStudent(DataStore store, String roll, String name, String branch,
                                   double cgpa, int year, int[] levels, String... certifications) {
        Student student = new Student(roll, name, branch, cgpa, year);
        String[] skills = {"Java", "SQL", "DSA", "Spring Boot", "Git", "Communication",
                "Problem Solving", "Machine Learning"};
        for (int i = 0; i < skills.length && i < levels.length; i++) {
            student.setSkillLevel(skills[i], levels[i]);
        }
        for (String certification : certifications) {
            student.addCertification(certification);
        }
        store.addStudent(student);
    }

    private static List<SkillRequirement> requirements(Object[][] rows) {
        List<SkillRequirement> list = new ArrayList<>();
        for (Object[] row : rows) {
            list.add(new SkillRequirement((String) row[0], (Integer) row[1], (Double) row[2]));
        }
        return list;
    }

    private static void addApplication(DataStore store, int id, String roll, String opportunityId,
                                       double score, ApplicationStatus status, LocalDate date) {
        store.addApplication(new Application(id, roll, opportunityId, score, status, date));
    }
}
