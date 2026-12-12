package com.skillbridge.repository;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Sorts;
import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.OpportunityType;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;
import org.bson.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * MongoDB implementation of the data mirror.
 *
 * <p>Collections inside database <code>skillbridge</code>:</p>
 * <pre>
 *   students       { _id: "21CSE001", rollNo, name, branch, cgpa, graduationYear,
 *                    skills: { Java: 85, ... }, certifications: [ ... ], updatedAt }
 *   opportunities  { _id: "OPP-001", id, type, organization, title, location,
 *                    stipendPerMonth, open, requirements: [ { skill, level, weight } ] }
 *   applications   { _id: 1, id, rollNo, opportunityId, matchScore, status, appliedOn }
 * </pre>
 *
 * <p>One document per record, so Compass shows real fields and you can query
 * them (e.g. {@code db.students.find({ "skills.Java": { $gte: 80 } })}).</p>
 */
public class MongoDataSync implements DataSync {

    public static final String DATABASE = "skillbridge";

    private final MongoClient client;
    private final MongoDatabase database;

    private MongoDataSync(MongoClient client, MongoDatabase database) {
        this.client = client;
        this.database = database;
    }

    static MongoDataSync connect(String uri) {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(2500, TimeUnit.MILLISECONDS))
                .build();
        MongoClient client = MongoClients.create(settings);
        MongoDatabase database = client.getDatabase(DATABASE);
        database.runCommand(new Document("ping", 1));
        return new MongoDataSync(client, database);
    }

    @Override
    public String describe() {
        return "MongoDB " + DATABASE + " (students, opportunities, applications)";
    }

    // ------------------------------------------------------------------
    // pull: database -> memory
    // ------------------------------------------------------------------

    @Override
    public boolean pull(DataStore store) {
        List<Student> students = readStudents();
        List<Opportunity> opportunities = readOpportunities();
        List<Application> applications = readApplications();
        if (students.isEmpty() && opportunities.isEmpty() && applications.isEmpty()) {
            return false;
        }
        store.replaceAll(students, opportunities, applications);
        return true;
    }

    private List<Student> readStudents() {
        List<Student> students = new ArrayList<>();
        for (Document doc : collection("students").find().sort(Sorts.ascending("rollNo"))) {
            Student student = new Student(text(doc, "rollNo"), text(doc, "name"),
                    text(doc, "branch"), number(doc.get("cgpa"), 0).doubleValue(),
                    (int) number(doc.get("graduationYear"), 0).intValue());
            Document skills = doc.get("skills", Document.class);
            if (skills != null) {
                for (Map.Entry<String, Object> entry : skills.entrySet()) {
                    student.setSkillLevel(entry.getKey(), number(entry.getValue(), 0).intValue());
                }
            }
            Object certifications = doc.get("certifications");
            if (certifications instanceof List) {
                for (Object value : (List<?>) certifications) {
                    if (value != null) {
                        student.addCertification(String.valueOf(value));
                    }
                }
            }
            students.add(student);
        }
        return students;
    }

    private List<Opportunity> readOpportunities() {
        List<Opportunity> opportunities = new ArrayList<>();
        for (Document doc : collection("opportunities").find().sort(Sorts.ascending("id"))) {
            List<SkillRequirement> requirements = new ArrayList<>();
            Object raw = doc.get("requirements");
            if (raw instanceof List) {
                for (Object item : (List<?>) raw) {
                    if (item instanceof Document) {
                        Document requirement = (Document) item;
                        String skill = requirement.getString("skill");
                        if (skill == null || skill.trim().isEmpty()) {
                            continue;
                        }
                        requirements.add(new SkillRequirement(skill,
                                number(requirement.get("level"), 60).intValue(),
                                number(requirement.get("weight"), 1.0).doubleValue()));
                    }
                }
            }
            Opportunity opportunity = new Opportunity(text(doc, "id"),
                    OpportunityType.fromString(text(doc, "type")),
                    text(doc, "organization"), text(doc, "title"), text(doc, "location"),
                    number(doc.get("stipendPerMonth"), 0).intValue(), requirements);
            opportunity.setOpen(Boolean.TRUE.equals(doc.get("open")));
            opportunities.add(opportunity);
        }
        return opportunities;
    }

    private List<Application> readApplications() {
        List<Application> applications = new ArrayList<>();
        for (Document doc : collection("applications").find().sort(Sorts.ascending("id"))) {
            String appliedOn = text(doc, "appliedOn");
            applications.add(new Application(number(doc.get("id"), 0).intValue(),
                    text(doc, "rollNo"), text(doc, "opportunityId"),
                    number(doc.get("matchScore"), 0).doubleValue(),
                    ApplicationStatus.fromString(text(doc, "status")),
                    appliedOn.isEmpty() ? LocalDate.now() : LocalDate.parse(appliedOn)));
        }
        return applications;
    }

    // ------------------------------------------------------------------
    // push: memory -> database
    // ------------------------------------------------------------------

    @Override
    public void push(DataStore store) {
        String now = Instant.now().toString();

        List<Document> studentDocs = new ArrayList<>();
        for (Student student : store.getStudents()) {
            Document skills = new Document();
            for (Map.Entry<String, Integer> entry : student.getSkillScores().entrySet()) {
                skills.put(entry.getKey(), entry.getValue());
            }
            studentDocs.add(new Document("_id", student.getRollNo())
                    .append("rollNo", student.getRollNo())
                    .append("name", student.getName())
                    .append("branch", student.getBranch())
                    .append("cgpa", student.getCgpa())
                    .append("graduationYear", student.getGraduationYear())
                    .append("skills", skills)
                    .append("certifications", new ArrayList<>(student.getCertifications()))
                    .append("updatedAt", now));
        }

        List<Document> opportunityDocs = new ArrayList<>();
        for (Opportunity opportunity : store.getOpportunities()) {
            List<Document> requirements = new ArrayList<>();
            for (SkillRequirement requirement : opportunity.getRequirements()) {
                requirements.add(new Document("skill", requirement.getSkillName())
                        .append("level", requirement.getRequiredLevel())
                        .append("weight", requirement.getWeight()));
            }
            opportunityDocs.add(new Document("_id", opportunity.getId())
                    .append("id", opportunity.getId())
                    .append("type", opportunity.getType().name())
                    .append("organization", opportunity.getOrganization())
                    .append("title", opportunity.getTitle())
                    .append("location", opportunity.getLocation())
                    .append("stipendPerMonth", opportunity.getStipendPerMonth())
                    .append("open", opportunity.isOpen())
                    .append("requirements", requirements)
                    .append("updatedAt", now));
        }

        List<Document> applicationDocs = new ArrayList<>();
        for (Application application : store.getApplications()) {
            applicationDocs.add(new Document("_id", application.getId())
                    .append("id", application.getId())
                    .append("rollNo", application.getStudentRollNo())
                    .append("opportunityId", application.getOpportunityId())
                    .append("matchScore", application.getMatchScoreAtApply())
                    .append("status", application.getStatus().name())
                    .append("appliedOn", application.getAppliedOn().toString())
                    .append("updatedAt", now));
        }

        replace("students", studentDocs);
        replace("opportunities", opportunityDocs);
        replace("applications", applicationDocs);
    }

    private void replace(String name, List<Document> documents) {
        MongoCollection<Document> collection = collection(name);
        collection.deleteMany(new Document());
        if (!documents.isEmpty()) {
            collection.insertMany(documents);
        }
    }

    private MongoCollection<Document> collection(String name) {
        return database.getCollection(name);
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static String text(Document doc, String key) {
        Object value = doc.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private static Number number(Object value, double fallback) {
        if (value instanceof Number) {
            return (Number) value;
        }
        if (value != null) {
            try {
                return Double.valueOf(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return Double.valueOf(fallback);
            }
        }
        return Double.valueOf(fallback);
    }
}
