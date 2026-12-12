package com.skillbridge.service;

import com.skillbridge.model.Student;

/** A student paired with their match result against one opportunity. */
public class ScoredCandidate {
    private final Student student;
    private final MatchResult match;

    public ScoredCandidate(Student student, MatchResult match) {
        this.student = student;
        this.match = match;
    }

    public Student getStudent() {
        return student;
    }

    public MatchResult getMatch() {
        return match;
    }

    public double getScore() {
        return match.getScore();
    }
}
