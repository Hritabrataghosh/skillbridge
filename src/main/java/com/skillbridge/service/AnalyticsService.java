package com.skillbridge.service;

import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the whole cohort, not one student: readiness tiers, branch comparison,
 * skill-shortage heatmap and the recruitment funnel. This is the layer the
 * placement officer (and the institution's dashboard) consumes.
 */
public class AnalyticsService {

    /** Readiness of one branch against a target drive. */
    public static class BranchStat {
        private final String branch;
        private final int studentCount;
        private final double averageCgpa;
        private final double averageReadiness;
        private final int readyCount;

        public BranchStat(String branch, int studentCount, double averageCgpa,
                          double averageReadiness, int readyCount) {
            this.branch = branch;
            this.studentCount = studentCount;
            this.averageCgpa = averageCgpa;
            this.averageReadiness = averageReadiness;
            this.readyCount = readyCount;
        }

        public String getBranch() {
            return branch;
        }

        public int getStudentCount() {
            return studentCount;
        }

        public double getAverageCgpa() {
            return averageCgpa;
        }

        public double getAverageReadiness() {
            return averageReadiness;
        }

        public int getReadyCount() {
            return readyCount;
        }
    }

    /** Aggregate shortage for one skill across the cohort. */
    public static class SkillShortage {
        private final String skillName;
        private final double averageDeficit;
        private final int affectedStudents;

        public SkillShortage(String skillName, double averageDeficit, int affectedStudents) {
            this.skillName = skillName;
            this.averageDeficit = averageDeficit;
            this.affectedStudents = affectedStudents;
        }

        public String getSkillName() {
            return skillName;
        }

        public double getAverageDeficit() {
            return averageDeficit;
        }

        public int getAffectedStudents() {
            return affectedStudents;
        }
    }

    public static String readinessTier(double score) {
        if (score >= 80) {
            return "Ready";
        }
        if (score >= 60) {
            return "Almost Ready";
        }
        return "Needs Work";
    }

    /** rollNo -> readiness score against the focus drive, best first. */
    public Map<String, Double> readinessScores(List<Student> students, Opportunity focus,
                                               SkillMatchEngine engine) {
        List<ScoredCandidate> ranked = engine.rank(students, focus);
        Map<String, Double> result = new LinkedHashMap<>();
        for (ScoredCandidate candidate : ranked) {
            result.put(candidate.getStudent().getRollNo(), candidate.getScore());
        }
        return result;
    }

    public List<BranchStat> branchStats(List<Student> students, Opportunity focus,
                                        SkillMatchEngine engine) {
        Map<String, List<Student>> byBranch = new LinkedHashMap<>();
        for (Student student : students) {
            byBranch.computeIfAbsent(student.getBranch(), key -> new ArrayList<>()).add(student);
        }
        List<BranchStat> stats = new ArrayList<>();
        for (Map.Entry<String, List<Student>> entry : byBranch.entrySet()) {
            List<Student> group = entry.getValue();
            double cgpaTotal = 0;
            double scoreTotal = 0;
            int ready = 0;
            for (Student student : group) {
                cgpaTotal += student.getCgpa();
                double score = engine.evaluate(student, focus).getScore();
                scoreTotal += score;
                if (score >= 80) {
                    ready++;
                }
            }
            stats.add(new BranchStat(entry.getKey(), group.size(),
                    SkillMatchEngine.round(cgpaTotal / group.size()),
                    SkillMatchEngine.round(scoreTotal / group.size()), ready));
        }
        stats.sort((left, right) -> Double.compare(right.getAverageReadiness(), left.getAverageReadiness()));
        return stats;
    }

    public List<SkillShortage> shortages(List<Student> students, Opportunity focus,
                                         SkillMatchEngine engine) {
        List<SkillShortage> result = new ArrayList<>();
        for (SkillRequirement requirement : focus.getRequirements()) {
            double deficitTotal = 0;
            int affected = 0;
            for (Student student : students) {
                int achieved = student.skillLevel(requirement.getSkillName());
                int deficit = Math.max(0, requirement.getRequiredLevel() - achieved);
                deficitTotal += deficit;
                if (deficit > 0) {
                    affected++;
                }
            }
            result.add(new SkillShortage(requirement.getSkillName(),
                    SkillMatchEngine.round(deficitTotal / Math.max(1, students.size())), affected));
        }
        result.sort((left, right) -> Double.compare(right.getAverageDeficit(), left.getAverageDeficit()));
        return result;
    }

    public Map<String, Integer> tierDistribution(List<Student> students, Opportunity focus,
                                                 SkillMatchEngine engine) {
        Map<String, Integer> tiers = new LinkedHashMap<>();
        tiers.put("Ready", 0);
        tiers.put("Almost Ready", 0);
        tiers.put("Needs Work", 0);
        for (Student student : students) {
            String tier = readinessTier(engine.evaluate(student, focus).getScore());
            tiers.put(tier, tiers.get(tier) + 1);
        }
        return tiers;
    }

    public Map<ApplicationStatus, Integer> funnel(List<Application> applications) {
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0);
        }
        for (Application application : applications) {
            counts.put(application.getStatus(), counts.get(application.getStatus()) + 1);
        }
        return counts;
    }

    public double conversionRate(List<Application> applications) {
        if (applications.isEmpty()) {
            return 0;
        }
        int selected = 0;
        for (Application application : applications) {
            if (application.getStatus() == ApplicationStatus.SELECTED
                    || application.getStatus() == ApplicationStatus.INTERVIEW) {
                selected++;
            }
        }
        return SkillMatchEngine.round(selected * 100.0 / applications.size());
    }
}
