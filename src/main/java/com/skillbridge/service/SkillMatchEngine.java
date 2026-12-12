package com.skillbridge.service;

import com.skillbridge.model.Opportunity;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * The heart of the portal: a deterministic, explainable matching engine.
 *
 * <pre>
 *   skillMatch% = sum( min(studentLevel, requiredLevel) * weight )
 *                 ------------------------------------------------ * 100
 *                          sum( requiredLevel * weight )
 * </pre>
 *
 * <p>Using min() means a student cannot "over-credit" one strong skill to hide a
 * weak one, and the weights let a recruiter say that DSA matters more than
 * Git for a particular role. Every score ships with the per-skill evidence,
 * so a rejection is never a black box - which is exactly the criticism
 * SIH-26044 raises about existing portals.</p>
 */
public class SkillMatchEngine {

    public MatchResult evaluate(Student student, Opportunity opportunity) {
        List<SkillGap> gaps = new ArrayList<>();
        double numerator = 0;
        double denominator = 0;
        for (SkillRequirement requirement : opportunity.getRequirements()) {
            int achieved = student.skillLevel(requirement.getSkillName());
            int target = requirement.getRequiredLevel();
            numerator += Math.min(achieved, target) * requirement.getWeight();
            denominator += target * requirement.getWeight();
            gaps.add(new SkillGap(requirement.getSkillName(), target, achieved, requirement.getWeight()));
        }
        double score = denominator == 0 ? 0 : round(numerator / denominator * 100);
        gaps.sort(Comparator.comparingInt(SkillGap::deficit).reversed()
                .thenComparing(SkillGap::getSkillName));
        return new MatchResult(score, gaps);
    }

    /** Ranks every student against one drive, best match first. */
    public List<ScoredCandidate> rank(List<Student> students, Opportunity opportunity) {
        List<ScoredCandidate> candidates = new ArrayList<>();
        for (Student student : students) {
            candidates.add(new ScoredCandidate(student, evaluate(student, opportunity)));
        }
        candidates.sort(Comparator.comparingDouble(ScoredCandidate::getScore).reversed()
                .thenComparing(candidate -> candidate.getStudent().getRollNo()));
        return Collections.unmodifiableList(candidates);
    }

    /** Overall employability index: average match across all open postings. */
    public double employabilityIndex(Student student, List<Opportunity> opportunities) {
        double total = 0;
        int counted = 0;
        for (Opportunity opportunity : opportunities) {
            if (opportunity.isOpen() && !opportunity.getRequirements().isEmpty()) {
                total += evaluate(student, opportunity).getScore();
                counted++;
            }
        }
        return counted == 0 ? 0 : round(total / counted);
    }

    public static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
