package com.skillbridge.repository;

import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.OpportunityType;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory repository + flat-file persistence.
 *
 * <p>Everything lives in ArrayLists while the app runs; on exit the three
 * collections are serialised to pipe-delimited text files inside /data so that
 * the next run starts exactly where the previous one stopped. Nested values
 * (skill -> score, requirement list) are folded into single fields with a
 * secondary separator.</p>
 */
public class DataStore {
    private final Path dataDir;
    private final List<Student> students = new ArrayList<>();
    private final List<Opportunity> opportunities = new ArrayList<>();
    private final List<Application> applications = new ArrayList<>();
    private int nextApplicationId = 1;
    private int nextOpportunitySerial = 1;
    private DataSync sync;

    public DataStore(Path dataDir) {
        this.dataDir = dataDir;
    }

    /**
     * Attaches an optional database mirror (MongoDB). Call it <em>before</em>
     * {@link #load()} so the database copy wins when it already has documents.
     */
    public void attachSync(DataSync mirror) {
        this.sync = mirror;
    }

    /** True when a database mirror is attached and reachable. */
    public boolean hasSync() {
        return sync != null;
    }

    public String syncDescription() {
        return sync == null ? "flat files only (data/*.txt)" : sync.describe();
    }

    /** Replaces every collection at once - used when the database is the source. */
    public void replaceAll(List<Student> newStudents, List<Opportunity> newOpportunities,
                           List<Application> newApplications) {
        students.clear();
        students.addAll(newStudents);
        opportunities.clear();
        opportunities.addAll(newOpportunities);
        applications.clear();
        applications.addAll(newApplications);
        nextApplicationId = 1;
        nextOpportunitySerial = 1;
        for (Application application : applications) {
            nextApplicationId = Math.max(nextApplicationId, application.getId() + 1);
        }
        for (Opportunity opportunity : opportunities) {
            nextOpportunitySerial = Math.max(nextOpportunitySerial, serialOf(opportunity.getId()) + 1);
        }
    }

    public List<Student> getStudents() {
        return students;
    }

    public List<Opportunity> getOpportunities() {
        return opportunities;
    }

    public List<Application> getApplications() {
        return applications;
    }

    public void addStudent(Student student) {
        students.add(student);
    }

    public void addOpportunity(Opportunity opportunity) {
        opportunities.add(opportunity);
    }

    public Optional<Student> findStudent(String rollNo) {
        for (Student student : students) {
            if (student.getRollNo().equalsIgnoreCase(rollNo)) {
                return Optional.of(student);
            }
        }
        return Optional.empty();
    }

    public Optional<Opportunity> findOpportunity(String id) {
        for (Opportunity opportunity : opportunities) {
            if (opportunity.getId().equalsIgnoreCase(id)) {
                return Optional.of(opportunity);
            }
        }
        return Optional.empty();
    }

    /** All applications for one drive - used by the recruiter shortlist screen. */
    public List<Application> applicationsFor(String opportunityId) {
        List<Application> result = new ArrayList<>();
        for (Application application : applications) {
            if (application.getOpportunityId().equalsIgnoreCase(opportunityId)) {
                result.add(application);
            }
        }
        return result;
    }

    public List<Application> applicationsOf(String rollNo) {
        List<Application> result = new ArrayList<>();
        for (Application application : applications) {
            if (application.getStudentRollNo().equalsIgnoreCase(rollNo)) {
                result.add(application);
            }
        }
        return result;
    }

    public boolean hasAlreadyApplied(String rollNo, String opportunityId) {
        for (Application application : applications) {
            if (application.getStudentRollNo().equalsIgnoreCase(rollNo)
                    && application.getOpportunityId().equalsIgnoreCase(opportunityId)) {
                return true;
            }
        }
        return false;
    }

    /** Used by the seeder and by replay tests; keeps the id counter in sync. */
    public void addApplication(Application application) {
        applications.add(application);
        nextApplicationId = Math.max(nextApplicationId, application.getId() + 1);
    }

    public Application createApplication(String rollNo, String opportunityId, double matchScore) {
        Application application = new Application(nextApplicationId++, rollNo, opportunityId,
                matchScore, ApplicationStatus.APPLIED, LocalDate.now());
        applications.add(application);
        return application;
    }

    public String newOpportunityId() {
        return String.format("OPP-%03d", nextOpportunitySerial++);
    }

    public Optional<Application> findApplication(int id) {
        for (Application application : applications) {
            if (application.getId() == id) {
                return Optional.of(application);
            }
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    public void load() throws IOException {
        Files.createDirectories(dataDir);
        loadStudents(dataDir.resolve("students.txt"));
        loadOpportunities(dataDir.resolve("opportunities.txt"));
        loadApplications(dataDir.resolve("applications.txt"));
        if (sync != null) {
            try {
                if (sync.pull(this)) {
                    System.out.println("(data loaded from the database mirror)");
                } else {
                    // first run against an empty database: seed it from data/*.txt
                    sync.push(this);
                }
            } catch (RuntimeException problem) {
                System.out.println("(database mirror read failed, using data/*.txt: "
                        + problem.getClass().getSimpleName() + ")");
            }
        }
    }

    public void save() throws IOException {
        Files.createDirectories(dataDir);
        saveStudents(dataDir.resolve("students.txt"));
        saveOpportunities(dataDir.resolve("opportunities.txt"));
        saveApplications(dataDir.resolve("applications.txt"));
        if (sync != null) {
            try {
                sync.push(this);
            } catch (RuntimeException problem) {
                System.out.println("(database mirror write failed: "
                        + problem.getClass().getSimpleName() + ")");
            }
        }
    }

    private void loadStudents(Path path) throws IOException {
        students.clear();
        if (!Files.exists(path)) {
            return;
        }
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            if (line.trim().isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] f = Csv.split(line);
            if (f.length < 6) {
                continue;
            }
            Student student = new Student(f[0], f[1], f[2], Double.parseDouble(f[3]),
                    Integer.parseInt(f[4]));
            for (Map.Entry<String, Integer> entry : decodeSkillScores(f[5]).entrySet()) {
                student.setSkillLevel(entry.getKey(), entry.getValue());
            }
            for (String certification : decodeList(f.length > 6 ? f[6] : "")) {
                student.addCertification(certification);
            }
            students.add(student);
        }
    }

    private void loadOpportunities(Path path) throws IOException {
        opportunities.clear();
        if (!Files.exists(path)) {
            return;
        }
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            if (line.trim().isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] f = Csv.split(line);
            if (f.length < 8) {
                continue;
            }
            Opportunity opportunity = new Opportunity(f[0], OpportunityType.fromString(f[1]), f[2],
                    f[3], f[4], Integer.parseInt(f[5]), decodeRequirements(f[6]));
            opportunity.setOpen(Boolean.parseBoolean(f[7]));
            opportunities.add(opportunity);
            nextOpportunitySerial = Math.max(nextOpportunitySerial, serialOf(f[0]) + 1);
        }
    }

    private void loadApplications(Path path) throws IOException {
        applications.clear();
        if (!Files.exists(path)) {
            return;
        }
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            if (line.trim().isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] f = Csv.split(line);
            if (f.length < 6) {
                continue;
            }
            Application application = new Application(Integer.parseInt(f[0]), f[1], f[2],
                    Double.parseDouble(f[3]), ApplicationStatus.fromString(f[4]),
                    LocalDate.parse(f[5]));
            applications.add(application);
            nextApplicationId = Math.max(nextApplicationId, application.getId() + 1);
        }
    }

    private void saveStudents(Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# rollNo | name | branch | cgpa | graduationYear | Skill=Score;... | certifications");
        for (Student student : students) {
            lines.add(Csv.join(listOf(student.getRollNo(), student.getName(), student.getBranch(),
                    String.valueOf(student.getCgpa()), String.valueOf(student.getGraduationYear()),
                    encodeSkillScores(student.getSkillScores()),
                    String.join(";", student.getCertifications()))));
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    private void saveOpportunities(Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# id | type | organization | title | location | stipend | Skill:Level:Weight;... | open");
        for (Opportunity opportunity : opportunities) {
            lines.add(Csv.join(listOf(opportunity.getId(), opportunity.getType().name(),
                    opportunity.getOrganization(), opportunity.getTitle(), opportunity.getLocation(),
                    String.valueOf(opportunity.getStipendPerMonth()),
                    encodeRequirements(opportunity.getRequirements()),
                    String.valueOf(opportunity.isOpen()))));
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    private void saveApplications(Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# id | studentRollNo | opportunityId | matchScore | status | appliedOn");
        for (Application application : applications) {
            lines.add(Csv.join(listOf(String.valueOf(application.getId()),
                    application.getStudentRollNo(), application.getOpportunityId(),
                    String.valueOf(application.getMatchScoreAtApply()),
                    application.getStatus().name(), application.getAppliedOn().toString())));
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------
    // Encoding helpers
    // ------------------------------------------------------------------

    static String encodeSkillScores(Map<String, Integer> scores) {
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, Integer> entry : scores.entrySet()) {
            if (builder.length() > 0) {
                builder.append(';');
            }
            builder.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return builder.toString();
    }

    static Map<String, Integer> decodeSkillScores(String raw) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (String pair : decodeList(raw)) {
            int index = pair.lastIndexOf('=');
            if (index <= 0) {
                continue;
            }
            scores.put(pair.substring(0, index).trim(),
                    Integer.parseInt(pair.substring(index + 1).trim()));
        }
        return scores;
    }

    static String encodeRequirements(List<SkillRequirement> requirements) {
        StringBuilder builder = new StringBuilder();
        for (SkillRequirement requirement : requirements) {
            if (builder.length() > 0) {
                builder.append(';');
            }
            builder.append(requirement.getSkillName()).append(':')
                    .append(requirement.getRequiredLevel()).append(':')
                    .append(requirement.getWeight());
        }
        return builder.toString();
    }

    static List<SkillRequirement> decodeRequirements(String raw) {
        List<SkillRequirement> requirements = new ArrayList<>();
        for (String chunk : decodeList(raw)) {
            String[] parts = chunk.split(":");
            if (parts.length < 3) {
                continue;
            }
            requirements.add(new SkillRequirement(parts[0].trim(), Integer.parseInt(parts[1].trim()),
                    Double.parseDouble(parts[2].trim())));
        }
        return requirements;
    }

    private static List<String> decodeList(String raw) {
        List<String> items = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return items;
        }
        for (String item : raw.split(";")) {
            if (!item.trim().isEmpty()) {
                items.add(item.trim());
            }
        }
        return items;
    }

    private static List<String> listOf(String... values) {
        List<String> list = new ArrayList<>();
        for (String value : values) {
            list.add(value == null ? "" : value);
        }
        return list;
    }

    private static int serialOf(String opportunityId) {
        try {
            return Integer.parseInt(opportunityId.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
