package com.skillbridge.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Question sets for the browser assessment wizard.
 *
 * <p>Each set targets a different industry lane, and every question is tagged with
 * a skill from the catalog so a finished quiz writes straight into the student's
 * 0-100 skill profile. Answers are self-reported bands (0-4) that map to
 * 0/25/50/75/100, the same scale the console quiz uses - one scoring model,
 * two front-ends.</p>
 */
public class AssessmentBank {

    public static class Question {
        private final String id;
        private final String skill;
        private final String prompt;

        Question(String id, String skill, String prompt) {
            this.id = id;
            this.skill = skill;
            this.prompt = prompt;
        }

        public String getId() {
            return id;
        }

        public String getSkill() {
            return skill;
        }

        public String getPrompt() {
            return prompt;
        }
    }

    public static class QuestionSet {
        private final String id;
        private final String title;
        private final String blurb;
        private final String icon;
        private final List<Question> questions = new ArrayList<>();

        QuestionSet(String id, String title, String blurb, String icon) {
            this.id = id;
            this.title = title;
            this.blurb = blurb;
            this.icon = icon;
        }

        QuestionSet add(String skill, String prompt) {
            questions.add(new Question(id + "-" + (questions.size() + 1), skill, prompt));
            return this;
        }

        public String getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public String getBlurb() {
            return blurb;
        }

        public String getIcon() {
            return icon;
        }

        public List<Question> getQuestions() {
            return questions;
        }
    }

    private final List<QuestionSet> sets = new ArrayList<>();

    public AssessmentBank() {
        sets.add(new QuestionSet("backend", "Backend Engineering", "Java, design, databases and delivery - the lane most service companies hire for.", "server")
                .add("Java", "How comfortable are you with core Java: collections, generics, exceptions and streams?")
                .add("OOP Design", "Can you explain and apply SOLID principles or a design pattern such as Strategy or Repository?")
                .add("SQL", "Can you write joins, group-by and sub-queries without help?")
                .add("Spring Boot", "Have you built and run a REST service with Spring Boot or another framework?")
                .add("Unit Testing", "Have you written unit tests (JUnit or similar) and read a coverage report?")
                .add("Git", "Do you use branches, pull requests and resolve merge conflicts regularly?"));

        sets.add(new QuestionSet("data", "Data & AI", "Analytics and ML roles: Python, SQL, cleaning and model evaluation.", "chart")
                .add("Python", "Can you write Python scripts (pandas/numpy) beyond classroom exercises?")
                .add("SQL", "How well do you handle window functions and query tuning?")
                .add("Data Cleaning", "Have you cleaned a real, messy dataset end to end?")
                .add("Machine Learning", "Have you trained, evaluated and explained a model on real data?")
                .add("Machine Learning", "Can you reason about overfitting, leakage and the right evaluation metric?")
                .add("Documentation", "Do you document notebooks and decisions so someone else can rerun them?"));

        sets.add(new QuestionSet("workplace", "Workplace & Communication", "The soft-skill half of every interview scorecard.", "users")
                .add("Communication", "Can you explain a technical decision clearly to a non-technical panel?")
                .add("Teamwork", "Have you shipped something in a team with real code review and deadlines?")
                .add("Problem Solving", "Do you break an unfamiliar problem into testable steps before coding?")
                .add("Documentation", "Do you write READMEs, ADRs or API docs for your own projects?")
                .add("Communication", "Are you comfortable presenting a 5-minute demo and taking questions?"));
    }

    public List<QuestionSet> getSets() {
        return sets;
    }

    public QuestionSet byId(String id) {
        for (QuestionSet set : sets) {
            if (set.getId().equalsIgnoreCase(id)) {
                return set;
            }
        }
        return null;
    }

    /** questionId -> band (0-4) becomes skill -> 0-100, averaged when a skill repeats. */
    public Map<String, Integer> score(QuestionSet set, Map<String, Integer> answers) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Question question : set.getQuestions()) {
            Integer band = answers.get(question.getId());
            if (band == null) {
                continue;
            }
            int safe = Math.max(0, Math.min(4, band)) * 25;
            totals.merge(question.getSkill(), safe, Integer::sum);
            counts.merge(question.getSkill(), 1, Integer::sum);
        }
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : totals.entrySet()) {
            int count = counts.getOrDefault(entry.getKey(), 1);
            scores.put(entry.getKey(), Math.round(entry.getValue() / (float) count));
        }
        return scores;
    }
}
