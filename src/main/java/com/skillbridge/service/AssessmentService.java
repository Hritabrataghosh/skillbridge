package com.skillbridge.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Skill assessment engine. Each question maps to one skill of the catalog and the
 * answer is a self-reported proficiency band (0-4) that converts to a 0-100 score.
 * The questionnaire is deliberately data-driven so a placement cell can extend it
 * without touching any scoring code.
 */
public class AssessmentService {

    /** One question of the assessment bank. */
    public static class Question {
        private final String skillName;
        private final String prompt;

        public Question(String skillName, String prompt) {
            this.skillName = skillName;
            this.prompt = prompt;
        }

        public String getSkillName() {
            return skillName;
        }

        public String getPrompt() {
            return prompt;
        }
    }

    private static final String[] BANDS = {
            "0 - never used it",
            "1 - seen it in class / tutorials",
            "2 - built small practice programs",
            "3 - built a project and debugged it alone",
            "4 - production / internship experience, can mentor others"
    };

    private final List<Question> questions = new ArrayList<>();

    public AssessmentService() {
        questions.add(new Question("Java",
                "How comfortable are you with core Java (collections, exceptions, streams)?"));
        questions.add(new Question("SQL",
                "How comfortable are you writing joins, group-by and sub-queries?"));
        questions.add(new Question("DSA",
                "Can you pick the right data structure and reason about time complexity?"));
        questions.add(new Question("Spring Boot",
                "Have you built and run a REST service with Spring Boot?"));
        questions.add(new Question("Git",
                "Do you use branches, pull requests and merge-conflict resolution daily?"));
        questions.add(new Question("Machine Learning",
                "Have you trained, evaluated and explained a model on real data?"));
        questions.add(new Question("Communication",
                "Can you explain a technical decision clearly to a non-technical panel?"));
        questions.add(new Question("Problem Solving",
                "Do you break an unfamiliar problem into testable steps before coding?"));
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public String[] getBands() {
        return BANDS.clone();
    }

    /** Maps raw answers (0-4, in question order) to assessed skill scores. */
    public Map<String, Integer> score(int[] answers) {
        if (answers.length != questions.size()) {
            throw new IllegalArgumentException("Expected " + questions.size()
                    + " answers but received " + answers.length);
        }
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (int i = 0; i < answers.length; i++) {
            int band = Math.max(0, Math.min(4, answers[i]));
            scores.put(questions.get(i).getSkillName(), band * 25);
        }
        return scores;
    }
}
