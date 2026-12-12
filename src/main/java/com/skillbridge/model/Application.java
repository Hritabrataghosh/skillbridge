package com.skillbridge.model;

import java.time.LocalDate;

/** One student applying to one opportunity, freezing the match score at apply time. */
public class Application {
    private final int id;
    private final String studentRollNo;
    private final String opportunityId;
    private final double matchScoreAtApply;
    private ApplicationStatus status;
    private final LocalDate appliedOn;

    public Application(int id, String studentRollNo, String opportunityId,
                       double matchScoreAtApply, ApplicationStatus status, LocalDate appliedOn) {
        this.id = id;
        this.studentRollNo = studentRollNo;
        this.opportunityId = opportunityId;
        this.matchScoreAtApply = matchScoreAtApply;
        this.status = status;
        this.appliedOn = appliedOn;
    }

    public int getId() {
        return id;
    }

    public String getStudentRollNo() {
        return studentRollNo;
    }

    public String getOpportunityId() {
        return opportunityId;
    }

    public double getMatchScoreAtApply() {
        return matchScoreAtApply;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public LocalDate getAppliedOn() {
        return appliedOn;
    }

    @Override
    public String toString() {
        return "#" + id + " | " + studentRollNo + " -> " + opportunityId
                + " | match " + matchScoreAtApply + "% | " + status.label() + " | " + appliedOn;
    }
}
