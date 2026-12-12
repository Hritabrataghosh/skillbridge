package com.skillbridge.service;

import com.skillbridge.model.Opportunity;
import com.skillbridge.model.Student;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns a gap analysis into next actions. The catalogue is a plain map so a
 * placement cell can plug in its own NPTEL / SWAYAM / vendor courses, and the
 * what-if simulator lets a student see the payoff before spending 6 weeks.
 */
public class RecommendationService {

    private static final Map<String, String[]> CATALOG = new HashMap<>();

    static {
        CATALOG.put("Java", new String[]{"NPTEL: Programming in Java (12 weeks)",
                "Build a console CRUD app with JDBC"});
        CATALOG.put("SQL", new String[]{"SQLBolt interactive joins track",
                "Practise 50 window-function queries on a sample HR schema"});
        CATALOG.put("DSA", new String[]{"Striver A2Z DSA sheet (300 problems)",
                "Solve 2 array/graph problems daily on a judge"});
        CATALOG.put("Spring Boot", new String[]{"Spring Boot + REST crash course",
                "Ship a 3-endpoint service with validation and tests"});
        CATALOG.put("Git", new String[]{"Git branching interactive tutorial",
                "Contribute one pull request to an open-source repo"});
        CATALOG.put("Machine Learning", new String[]{"Kaggle Learn: Intro to ML + Feature Engineering",
                "Reproduce one paper's baseline on a public dataset"});
        CATALOG.put("Communication", new String[]{"Toastmasters / college speaking club",
                "Record a 3-minute project demo and get peer feedback"});
        CATALOG.put("Problem Solving", new String[]{"Structured problem-solving worksheet",
                "Write a design note before every coding task for a month"});
        CATALOG.put("REST API", new String[]{"HTTP and REST fundamentals module",
                "Document your project API with an OpenAPI spec"});
        CATALOG.put("React", new String[]{"React official tutorial + hooks deep dive",
                "Rebuild your project front-end as a SPA"});
        CATALOG.put("Linux", new String[]{"Linux Journey (grasshopper to networking)",
                "Deploy and run your project on a cloud VM"});
        CATALOG.put("Unit Testing", new String[]{"JUnit 5 and assertions workshop",
                "Take one service to 80% line coverage"});
        CATALOG.put("Data Cleaning", new String[]{"Pandas data-cleaning track",
                "Clean one messy government dataset end to end"});
        CATALOG.put("Cloud (AWS)", new String[]{"AWS Cloud Practitioner essentials",
                "Host a REST API on a free-tier instance"});
        CATALOG.put("OOP Design", new String[]{"Head First Design Patterns (selected chapters)",
                "Refactor one module to Strategy + Repository pattern"});
        CATALOG.put("Teamwork", new String[]{"Agile / scrum basics",
                "Run a 2-week sprint on a team project with stand-ups"});
        CATALOG.put("Documentation", new String[]{"Technical writing for engineers",
                "Write a README and ADR for every project you ship"});
        CATALOG.put("Python", new String[]{"Automate the Boring Stuff (chapters 1-9)",
                "Automate one repetitive task in your lab"});
    }

    /** Prioritises real deficits, capped at five suggestions so it stays actionable. */
    public List<String> recommend(MatchResult match, int limit) {
        List<String> suggestions = new ArrayList<>();
        List<SkillGap> gaps = new ArrayList<>(match.getGaps());
        gaps.sort((left, right) -> {
            int byStatus = right.status().ordinal() - left.status().ordinal();
            if (byStatus != 0) {
                return -byStatus;
            }
            return Integer.compare(right.deficit(), left.deficit());
        });
        for (SkillGap gap : gaps) {
            if (gap.status() == GapStatus.STRONG) {
                continue;
            }
            String[] resources = CATALOG.get(gap.getSkillName());
            String headline = gap.getSkillName() + " (need +" + gap.deficit() + " points)";
            if (resources == null) {
                suggestions.add(headline + " -> find a course aligned to this skill");
            } else {
                for (String resource : resources) {
                    suggestions.add(headline + " -> " + resource);
                }
            }
            if (suggestions.size() >= limit) {
                break;
            }
        }
        if (suggestions.isEmpty()) {
            suggestions.add("No actionable gap for this role - apply and prepare for interviews.");
        }
        return suggestions;
    }

    /**
     * Projects the match score if the student lifts one skill to a new level.
     * Works on a copy so the saved profile is untouched.
     */
    public double whatIf(Student student, Opportunity opportunity, SkillMatchEngine engine,
                         String skillName, int newLevel) {
        Student simulated = new Student(student);
        simulated.setSkillLevel(skillName, newLevel);
        return engine.evaluate(simulated, opportunity).getScore();
    }
}
