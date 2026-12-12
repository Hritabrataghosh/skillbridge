package com.skillbridge.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An internship, placement opening or faculty/FDP opportunity posted by industry. */
public class Opportunity {
    private final String id;
    private final OpportunityType type;
    private final String organization;
    private final String title;
    private final String location;
    private final int stipendPerMonth;
    private final List<SkillRequirement> requirements;
    private boolean open;

    public Opportunity(String id, OpportunityType type, String organization, String title,
                       String location, int stipendPerMonth, List<SkillRequirement> requirements) {
        this.id = id;
        this.type = type;
        this.organization = organization;
        this.title = title;
        this.location = location;
        this.stipendPerMonth = stipendPerMonth;
        this.requirements = new ArrayList<>(requirements);
        this.open = true;
    }

    public String getId() {
        return id;
    }

    public OpportunityType getType() {
        return type;
    }

    public String getOrganization() {
        return organization;
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public int getStipendPerMonth() {
        return stipendPerMonth;
    }

    public List<SkillRequirement> getRequirements() {
        return Collections.unmodifiableList(requirements);
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    /** Industry benchmark for a skill, 0 when the posting does not ask for it. */
    public int requiredLevel(String skillName) {
        for (SkillRequirement requirement : requirements) {
            if (requirement.getSkillName().equalsIgnoreCase(skillName)) {
                return requirement.getRequiredLevel();
            }
        }
        return 0;
    }

    public String describe() {
        return id + " | " + type.label() + " | " + organization + " - " + title
                + " | " + location + " | Rs." + stipendPerMonth + "/month | "
                + (open ? "OPEN" : "CLOSED");
    }

    @Override
    public String toString() {
        return describe();
    }
}
