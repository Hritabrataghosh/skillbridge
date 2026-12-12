# SkillBridge — complete code sheet (every file, in build order)

Create the folders first (see README Step 2), then create each file below and paste its code.

Files marked *(auto-generated)* are created by the program at run time — you do **not** type them.


Total: **31 files, 3070 lines**. Build check after every 3-4 files is not needed; just compile once at the end.

## Index

| # | File | Lines |
|---|---|---|
| 1 | `.vscode/settings.json` | 8 |
| 2 | `.vscode/launch.json` | 21 |
| 3 | `src/main/java/com/skillbridge/Main.java` | 62 |
| 4 | `src/main/java/com/skillbridge/model/SkillCategory.java` | 18 |
| 5 | `src/main/java/com/skillbridge/model/Skill.java` | 46 |
| 6 | `src/main/java/com/skillbridge/model/SkillRequirement.java` | 43 |
| 7 | `src/main/java/com/skillbridge/model/OpportunityType.java` | 31 |
| 8 | `src/main/java/com/skillbridge/model/Opportunity.java` | 86 |
| 9 | `src/main/java/com/skillbridge/model/Student.java` | 104 |
| 10 | `src/main/java/com/skillbridge/model/ApplicationStatus.java` | 50 |
| 11 | `src/main/java/com/skillbridge/model/Application.java` | 57 |
| 12 | `src/main/java/com/skillbridge/repository/SkillCatalog.java` | 91 |
| 13 | `src/main/java/com/skillbridge/repository/Csv.java` | 23 |
| 14 | `src/main/java/com/skillbridge/repository/DataStore.java` | 399 |
| 15 | `src/main/java/com/skillbridge/repository/DataSync.java` | 21 |
| 16 | `src/main/java/com/skillbridge/repository/DataSyncs.java` | 53 |
| 17 | `src/main/java/com/skillbridge/repository/MongoDataSync.java` | 249 |
| 18 | `src/main/java/com/skillbridge/service/GapStatus.java` | 18 |
| 19 | `src/main/java/com/skillbridge/service/SkillGap.java` | 67 |
| 20 | `src/main/java/com/skillbridge/service/MatchResult.java` | 64 |
| 21 | `src/main/java/com/skillbridge/service/ScoredCandidate.java` | 26 |
| 22 | `src/main/java/com/skillbridge/service/SkillMatchEngine.java` | 73 |
| 23 | `src/main/java/com/skillbridge/service/AssessmentService.java` | 85 |
| 24 | `src/main/java/com/skillbridge/service/RecommendationService.java` | 103 |
| 25 | `src/main/java/com/skillbridge/service/AnalyticsService.java` | 192 |
| 26 | `src/main/java/com/skillbridge/service/ReportService.java` | 195 |
| 27 | `src/main/java/com/skillbridge/service/SeedData.java` | 139 |
| 28 | `src/main/java/com/skillbridge/cli/ConsoleUtils.java` | 155 |
| 29 | `src/main/java/com/skillbridge/cli/ConsoleApp.java` | 756 |
| 30 | `src/main/java/com/skillbridge/test/SelfTest.java` | 181 |
| 31 | `run.sh` | 9 |
| 32 | `run.bat` | 12 |
| 33 | `test.sh` | 8 |
| 34 | `test.bat` | 11 |
| 35 | `run-web.sh` | 10 |
| 36 | `run-web.bat` | 17 |

---

## 1. `.vscode/settings.json`

```json
{
  "java.project.sourcePaths": ["src/main/java"],
  "java.project.outputPath": "out",
  "java.project.referencedLibraries": [],
  "files.encoding": "utf8",
  "editor.detectIndentation": false,
  "java.configuration.updateBuildConfiguration": "automatic"
}
```

---

## 2. `.vscode/launch.json`

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Run SkillBridge (Main)",
      "request": "launch",
      "mainClass": "com.skillbridge.Main",
      "cwd": "${workspaceFolder}",
      "console": "integratedTerminal"
    },
    {
      "type": "java",
      "name": "Run SelfTest suite",
      "request": "launch",
      "mainClass": "com.skillbridge.test.SelfTest",
      "cwd": "${workspaceFolder}",
      "console": "integratedTerminal"
    }
  ]
}
```

---

## 3. `src/main/java/com/skillbridge/Main.java`

```java
package com.skillbridge;

import com.skillbridge.cli.ConsoleApp;
import com.skillbridge.repository.DataStore;
import com.skillbridge.repository.DataSync;
import com.skillbridge.repository.DataSyncs;
import com.skillbridge.service.SeedData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Entry point. Run it from the project root so that data/ and reports/
 * resolve correctly:
 *
 * <pre>
 *   javac -d out $(find src -name "*.java")   (macOS / Linux)
 *   java -cp out com.skillbridge.Main
 * </pre>
 *
 * Flags: --reset deletes the saved flat files and re-seeds the demo dataset.
 */
public class Main {

    public static void main(String[] args) {
        Path dataDir = Paths.get("data");
        Path reportsDir = Paths.get("reports");
        boolean reset = args.length > 0 && "--reset".equalsIgnoreCase(args[0]);
        DataStore store = new DataStore(dataDir);
        DataSync mirror = DataSyncs.create(dataDir);
        store.attachSync(mirror);

        try {
            if (reset) {
                deleteIfExists(dataDir.resolve("students.txt"));
                deleteIfExists(dataDir.resolve("opportunities.txt"));
                deleteIfExists(dataDir.resolve("applications.txt"));
            } else {
                store.load();
            }
        } catch (IOException exception) {
            System.out.println("(starting fresh - could not read saved data: "
                    + exception.getMessage() + ")");
        }

        if (store.getStudents().isEmpty()) {
            SeedData.seed(store);
            System.out.println("(demo dataset seeded: 12 students, 5 postings, 7 applications)");
        }

        System.out.println("(data store: " + store.syncDescription() + ")");
        new ConsoleApp(store, reportsDir).run();
    }

    private static void deleteIfExists(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.delete(path);
        }
    }
}
```

---

## 4. `src/main/java/com/skillbridge/model/SkillCategory.java`

```java
package com.skillbridge.model;

/** Broad bucket a skill belongs to, used by the analytics and UI layers. */
public enum SkillCategory {
    TECHNICAL("Technical"),
    TOOLING("Tool / Platform"),
    SOFT_SKILL("Soft Skill");

    private final String label;

    SkillCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
```

---

## 5. `src/main/java/com/skillbridge/model/Skill.java`

```java
package com.skillbridge.model;

import java.util.Objects;

/** A canonical, industry-recognised skill in the portal's skill taxonomy. */
public class Skill {
    private final String name;
    private final SkillCategory category;

    public Skill(String name, SkillCategory category) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill name cannot be blank");
        }
        this.name = name.trim();
        this.category = Objects.requireNonNull(category, "category");
    }

    public String getName() {
        return name;
    }

    public SkillCategory getCategory() {
        return category;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Skill)) {
            return false;
        }
        return name.equalsIgnoreCase(((Skill) other).name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase().hashCode();
    }

    @Override
    public String toString() {
        return name + " [" + category.label() + "]";
    }
}
```

---

## 6. `src/main/java/com/skillbridge/model/SkillRequirement.java`

```java
package com.skillbridge.model;

/**
 * One line of a job / internship posting: which skill, how much of it
 * (0-100 industry benchmark) and how important it is (weight >= 0.1).
 */
public class SkillRequirement {
    private final String skillName;
    private final int requiredLevel;
    private final double weight;

    public SkillRequirement(String skillName, int requiredLevel, double weight) {
        if (skillName == null || skillName.trim().isEmpty()) {
            throw new IllegalArgumentException("Required skill name cannot be blank");
        }
        if (requiredLevel < 0 || requiredLevel > 100) {
            throw new IllegalArgumentException("requiredLevel must be between 0 and 100");
        }
        if (weight <= 0) {
            throw new IllegalArgumentException("weight must be greater than 0");
        }
        this.skillName = skillName.trim();
        this.requiredLevel = requiredLevel;
        this.weight = weight;
    }

    public String getSkillName() {
        return skillName;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public double getWeight() {
        return weight;
    }

    @Override
    public String toString() {
        return skillName + " >= " + requiredLevel + " (weight " + weight + ")";
    }
}
```

---

## 7. `src/main/java/com/skillbridge/model/OpportunityType.java`

```java
package com.skillbridge.model;

/** The three opportunity types the SIH-26044 statement asks for. */
public enum OpportunityType {
    INTERNSHIP("Internship"),
    PLACEMENT("Placement / Job"),
    FACULTY_FDP("Faculty / FDP");

    private final String label;

    OpportunityType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static OpportunityType fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("type is required");
        }
        String key = raw.trim().toUpperCase();
        for (OpportunityType type : values()) {
            if (type.name().equals(key) || type.label().toUpperCase().equals(key)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown opportunity type: " + raw);
    }
}
```

---

## 8. `src/main/java/com/skillbridge/model/Opportunity.java`

```java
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
```

---

## 9. `src/main/java/com/skillbridge/model/Student.java`

```java
package com.skillbridge.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A student with an assessed skill profile and a verified credential wallet. */
public class Student {
    private final String rollNo;
    private final String name;
    private final String branch;
    private double cgpa;
    private final int graduationYear;
    private final Map<String, Integer> skillScores = new LinkedHashMap<>();
    private final Set<String> certifications = new LinkedHashSet<>();

    public Student(String rollNo, String name, String branch, double cgpa, int graduationYear) {
        this.rollNo = rollNo;
        this.name = name;
        this.branch = branch;
        this.cgpa = cgpa;
        this.graduationYear = graduationYear;
    }

    /** Copy constructor - used by the what-if simulator so the real profile is never mutated. */
    public Student(Student other) {
        this(other.rollNo, other.name, other.branch, other.cgpa, other.graduationYear);
        this.skillScores.putAll(other.skillScores);
        this.certifications.addAll(other.certifications);
    }

    public String getRollNo() {
        return rollNo;
    }

    public String getName() {
        return name;
    }

    public String getBranch() {
        return branch;
    }

    public double getCgpa() {
        return cgpa;
    }

    public void setCgpa(double cgpa) {
        this.cgpa = cgpa;
    }

    public int getGraduationYear() {
        return graduationYear;
    }

    public Map<String, Integer> getSkillScores() {
        return Collections.unmodifiableMap(skillScores);
    }

    public Set<String> getCertifications() {
        return Collections.unmodifiableSet(certifications);
    }

    public void addCertification(String certification) {
        if (certification != null && !certification.trim().isEmpty()) {
            certifications.add(certification.trim());
        }
    }

    /** Records an assessed level. Values outside 0-100 are clamped, never trusted blindly. */
    public void setSkillLevel(String skillName, int level) {
        int safeLevel = Math.max(0, Math.min(100, level));
        skillScores.put(skillName, safeLevel);
    }

    /** Missing skill means "not assessed yet", which the engine treats as level 0. */
    public int skillLevel(String skillName) {
        for (Map.Entry<String, Integer> entry : skillScores.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(skillName)) {
                return entry.getValue();
            }
        }
        return 0;
    }

    public double averageSkillLevel() {
        if (skillScores.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (int level : skillScores.values()) {
            sum += level;
        }
        return sum / skillScores.size();
    }

    @Override
    public String toString() {
        return rollNo + " | " + name + " | " + branch + " | CGPA " + cgpa
                + " | skills assessed: " + skillScores.size();
    }
}
```

---

## 10. `src/main/java/com/skillbridge/model/ApplicationStatus.java`

```java
package com.skillbridge.model;

/** Recruitment pipeline stages used by students and recruiters. */
public enum ApplicationStatus {
    APPLIED("Applied"),
    UNDER_REVIEW("Under Review"),
    SHORTLISTED("Shortlisted"),
    INTERVIEW("Interview"),
    SELECTED("Selected"),
    REJECTED("Rejected");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Next stage in the happy path, or null when the application is finished. */
    public ApplicationStatus next() {
        switch (this) {
            case APPLIED:
                return UNDER_REVIEW;
            case UNDER_REVIEW:
                return SHORTLISTED;
            case SHORTLISTED:
                return INTERVIEW;
            case INTERVIEW:
                return SELECTED;
            default:
                return null;
        }
    }

    public static ApplicationStatus fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("status is required");
        }
        String key = raw.trim().toUpperCase().replace(' ', '_');
        for (ApplicationStatus status : values()) {
            if (status.name().equals(key)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown status: " + raw);
    }
}
```

---

## 11. `src/main/java/com/skillbridge/model/Application.java`

```java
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
```

---

## 12. `src/main/java/com/skillbridge/repository/SkillCatalog.java`

```java
package com.skillbridge.repository;

import com.skillbridge.model.Skill;
import com.skillbridge.model.SkillCategory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Canonical skill taxonomy of the portal. Recruiters and students both pick from
 * this list so that matching never compares "Java" with "JAVA programming".
 */
public final class SkillCatalog {
    private static final Map<String, Skill> SKILLS = new LinkedHashMap<>();

    static {
        add("Java", SkillCategory.TECHNICAL);
        add("Python", SkillCategory.TECHNICAL);
        add("SQL", SkillCategory.TECHNICAL);
        add("DSA", SkillCategory.TECHNICAL);
        add("OOP Design", SkillCategory.TECHNICAL);
        add("Spring Boot", SkillCategory.TOOLING);
        add("REST API", SkillCategory.TOOLING);
        add("Git", SkillCategory.TOOLING);
        add("Linux", SkillCategory.TOOLING);
        add("React", SkillCategory.TOOLING);
        add("Machine Learning", SkillCategory.TECHNICAL);
        add("Data Cleaning", SkillCategory.TECHNICAL);
        add("Cloud (AWS)", SkillCategory.TOOLING);
        add("Unit Testing", SkillCategory.TOOLING);
        add("Communication", SkillCategory.SOFT_SKILL);
        add("Problem Solving", SkillCategory.SOFT_SKILL);
        add("Teamwork", SkillCategory.SOFT_SKILL);
        add("Documentation", SkillCategory.SOFT_SKILL);
    }

    private SkillCatalog() {
    }

    private static void add(String name, SkillCategory category) {
        Skill skill = new Skill(name, category);
        SKILLS.put(skill.getName().toLowerCase(), skill);
    }

    /** Looks a skill up case-insensitively and registers unknown ones as technical. */
    public static Skill resolve(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill name cannot be blank");
        }
        String key = name.trim().toLowerCase();
        Skill existing = SKILLS.get(key);
        if (existing != null) {
            return existing;
        }
        Skill created = new Skill(name.trim(), SkillCategory.TECHNICAL);
        SKILLS.put(key, created);
        return created;
    }

    public static boolean exists(String name) {
        return name != null && SKILLS.containsKey(name.trim().toLowerCase());
    }

    public static List<Skill> all() {
        return Collections.unmodifiableList(new ArrayList<>(SKILLS.values()));
    }

    public static List<Skill> byCategory(SkillCategory category) {
        List<Skill> result = new ArrayList<>();
        for (Skill skill : SKILLS.values()) {
            if (skill.getCategory() == category) {
                result.add(skill);
            }
        }
        return result;
    }

    public static String asCsvList() {
        StringBuilder builder = new StringBuilder();
        for (Skill skill : SKILLS.values()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(skill.getName());
        }
        return builder.toString();
    }
}
```

---

## 13. `src/main/java/com/skillbridge/repository/Csv.java`

```java
package com.skillbridge.repository;

import java.util.List;

/**
 * Tiny pipe-delimited record helper. Real projects would use OpenCSV/Jackson;
 * for a placement-grade prototype a 20-line helper keeps the project
 * dependency-free (important when the demo machine has no internet).
 */
public final class Csv {
    public static final String DELIMITER = "|";

    private Csv() {
    }

    public static String join(List<String> fields) {
        return String.join(DELIMITER, fields);
    }

    public static String[] split(String line) {
        return line.split("\\|", -1);
    }
}
```

---

## 14. `src/main/java/com/skillbridge/repository/DataStore.java`

```java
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
```

---

## 15. `src/main/java/com/skillbridge/repository/DataSync.java`

```java
package com.skillbridge.repository;

/**
 * Optional mirror of the three collections into a real database.
 *
 * <p>The flat files in /data stay the local truth (the app must run offline),
 * but when a database is available every save() is pushed to it and the next
 * start-up reads from it instead. That is what makes the data visible in
 * MongoDB Compass while the console app keeps working without a server.</p>
 */
public interface DataSync {

    /** @return true if the in-memory store was replaced with database documents. */
    boolean pull(DataStore store);

    /** Overwrites the database copy with what is currently in memory. */
    void push(DataStore store);

    /** One line for the start-up banner. */
    String describe();
}
```

---

## 16. `src/main/java/com/skillbridge/repository/DataSyncs.java`

```java
package com.skillbridge.repository;

import java.nio.file.Path;

/**
 * Builds the data mirror. Never throws: a missing driver or a stopped database
 * simply means "no mirror", and the app keeps using the flat files.
 *
 * <p>Mode comes from SKILLBRIDGE_DATA_STORE = auto | file | mongo (default auto).</p>
 */
public final class DataSyncs {

    private DataSyncs() {
    }

    public static DataSync create(Path dataDir) {
        String mode = mode();
        if ("file".equals(mode)) {
            return null;
        }
        try {
            return MongoDataSync.connect(uri());
        } catch (Throwable problem) {
            String reason = problem.getClass().getSimpleName()
                    + (problem.getMessage() == null ? "" : ": " + firstLine(problem.getMessage()));
            System.out.println("  data store      : MongoDB unavailable (" + reason + ")");
            System.out.println("                    keeping data/*.txt as the only store");
            if ("mongo".equals(mode)) {
                System.out.println("                    SKILLBRIDGE_DATA_STORE=mongo was requested - "
                        + "start MongoDB or switch to 'auto'/'file'");
            }
            return null;
        }
    }

    static String mode() {
        return env("SKILLBRIDGE_DATA_STORE", "auto").toLowerCase();
    }

    static String uri() {
        return env("SKILLBRIDGE_DATA_URI", env("MONGODB_URI", "mongodb://localhost:27017"));
    }

    static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private static String firstLine(String text) {
        int cut = text.indexOf('\n');
        return cut < 0 ? text : text.substring(0, cut);
    }
}
```

---

## 17. `src/main/java/com/skillbridge/repository/MongoDataSync.java`

```java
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
```

---

## 18. `src/main/java/com/skillbridge/service/GapStatus.java`

```java
package com.skillbridge.service;

/** How far a student is from one industry benchmark. */
public enum GapStatus {
    STRONG("Strong"),
    MODERATE("Moderate gap"),
    PRIORITY("Priority deficit");

    private final String label;

    GapStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
```

---

## 19. `src/main/java/com/skillbridge/service/SkillGap.java`

```java
package com.skillbridge.service;

/** One explainable line of a match result: student vs industry requirement. */
public class SkillGap {
    private final String skillName;
    private final int requiredLevel;
    private final int studentLevel;
    private final double weight;

    public SkillGap(String skillName, int requiredLevel, int studentLevel, double weight) {
        this.skillName = skillName;
        this.requiredLevel = requiredLevel;
        this.studentLevel = studentLevel;
        this.weight = weight;
    }

    public String getSkillName() {
        return skillName;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public int getStudentLevel() {
        return studentLevel;
    }

    public double getWeight() {
        return weight;
    }

    public int deficit() {
        return Math.max(0, requiredLevel - studentLevel);
    }

    public int surplus() {
        return Math.max(0, studentLevel - requiredLevel);
    }

    /**
     * Same thresholds the SIH statement implies: meeting the benchmark is strong,
     * a small shortfall is bridgeable, a large one is the student's top priority.
     */
    public GapStatus status() {
        if (studentLevel >= requiredLevel) {
            return GapStatus.STRONG;
        }
        if (deficit() <= 20) {
            return GapStatus.MODERATE;
        }
        return GapStatus.PRIORITY;
    }

    public String explain() {
        if (status() == GapStatus.STRONG) {
            return skillName + ": " + studentLevel + "/" + requiredLevel + " met (+" + surplus() + ")";
        }
        return skillName + ": " + studentLevel + "/" + requiredLevel + " short by " + deficit()
                + " (" + status().label() + ")";
    }

    @Override
    public String toString() {
        return explain();
    }
}
```

---

## 20. `src/main/java/com/skillbridge/service/MatchResult.java`

```java
package com.skillbridge.service;

import java.util.ArrayList;
import java.util.List;

/** Weighted compatibility score plus the evidence behind it. */
public class MatchResult {
    private final double score;
    private final List<SkillGap> gaps;

    public MatchResult(double score, List<SkillGap> gaps) {
        this.score = score;
        this.gaps = new ArrayList<>(gaps);
    }

    public double getScore() {
        return score;
    }

    public List<SkillGap> getGaps() {
        return gaps;
    }

    /** True when every benchmark of the posting is met. */
    public boolean isFullyQualified() {
        for (SkillGap gap : gaps) {
            if (gap.status() != GapStatus.STRONG) {
                return false;
            }
        }
        return true;
    }

    public List<SkillGap> gapsByStatus(GapStatus status) {
        List<SkillGap> result = new ArrayList<>();
        for (SkillGap gap : gaps) {
            if (gap.status() == status) {
                result.add(gap);
            }
        }
        return result;
    }

    public String oneLineReason() {
        if (gaps.isEmpty()) {
            return "no skill requirements posted";
        }
        if (isFullyQualified()) {
            SkillGap tightest = gaps.get(0);
            for (SkillGap gap : gaps) {
                if (gap.surplus() < tightest.surplus()) {
                    tightest = gap;
                }
            }
            return "meets all " + gaps.size() + " benchmarks, tightest margin on "
                    + tightest.getSkillName() + " (+" + tightest.surplus() + ")";
        }
        SkillGap top = gaps.get(0);
        if (top.status() == GapStatus.STRONG) {
            return "meets every benchmark, strongest on " + top.getSkillName();
        }
        return "biggest gap in " + top.getSkillName() + " (" + top.deficit() + " points short)";
    }
}
```

---

## 21. `src/main/java/com/skillbridge/service/ScoredCandidate.java`

```java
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
```

---

## 22. `src/main/java/com/skillbridge/service/SkillMatchEngine.java`

```java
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
```

---

## 23. `src/main/java/com/skillbridge/service/AssessmentService.java`

```java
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
```

---

## 24. `src/main/java/com/skillbridge/service/RecommendationService.java`

```java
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
```

---

## 25. `src/main/java/com/skillbridge/service/AnalyticsService.java`

```java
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
```

---

## 26. `src/main/java/com/skillbridge/service/ReportService.java`

```java
package com.skillbridge.service;

import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;
import com.skillbridge.repository.DataStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Generates the two artefacts a placement cell actually files: a CSV that goes
 * into an Excel sheet and a self-contained HTML dashboard that opens in any
 * browser on the demo laptop (no CDN, no server, no internet needed).
 */
public class ReportService {

    private final SkillMatchEngine engine = new SkillMatchEngine();
    private final AnalyticsService analytics = new AnalyticsService();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    public Path exportCsv(Path directory, DataStore store, Opportunity focus) throws IOException {
        Files.createDirectories(directory);
        Path file = directory.resolve("placement_readiness.csv");
        List<String> lines = new ArrayList<>();
        lines.add("# SkillBridge readiness report, drive " + focus.getId() + " - " + focus.getTitle());
        lines.add("# Generated " + LocalDateTime.now().format(STAMP));
        lines.add("rollNo,name,branch,cgpa,readiness,scoredTier,focusDrive");
        for (Student student : store.getStudents()) {
            double score = engine.evaluate(student, focus).getScore();
            lines.add(String.join(",", student.getRollNo(), student.getName(), student.getBranch(),
                    String.valueOf(student.getCgpa()), String.valueOf(score),
                    AnalyticsService.readinessTier(score), focus.getId()));
        }
        lines.add("");
        lines.add("# skill shortage across cohort");
        lines.add("skill,averageDeficit,studentsAffected");
        for (AnalyticsService.SkillShortage shortage : analytics.shortages(store.getStudents(), focus, engine)) {
            lines.add(String.join(",", shortage.getSkillName(),
                    String.valueOf(shortage.getAverageDeficit()),
                    String.valueOf(shortage.getAffectedStudents())));
        }
        lines.add("");
        lines.add("# recruitment funnel");
        lines.add("stage,count");
        for (Map.Entry<ApplicationStatus, Integer> entry
                : analytics.funnel(store.getApplications()).entrySet()) {
            lines.add(entry.getKey().name() + "," + entry.getValue());
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
        return file;
    }

    public Path exportHtml(Path directory, DataStore store, Opportunity focus) throws IOException {
        Files.createDirectories(directory);
        Path file = directory.resolve("dashboard.html");
        List<Student> students = store.getStudents();
        Map<String, Double> readiness = analytics.readinessScores(students, focus, engine);
        List<AnalyticsService.BranchStat> branches = analytics.branchStats(students, focus, engine);
        List<AnalyticsService.SkillShortage> shortages = analytics.shortages(students, focus, engine);
        Map<ApplicationStatus, Integer> funnel = analytics.funnel(store.getApplications());
        int totalApplications = store.getApplications().size();
        double cohortAverage = 0;
        for (double score : readiness.values()) {
            cohortAverage += score;
        }
        cohortAverage = readiness.isEmpty() ? 0 : SkillMatchEngine.round(cohortAverage / readiness.size());

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">")
            .append("<title>SkillBridge Dashboard</title></head>")
            .append("<body style=\"margin:0;font-family:Segoe UI,Arial,sans-serif;background:#0f172a;color:#e2e8f0\">")
            .append("<div style=\"max-width:1000px;margin:0 auto;padding:28px\">")
            .append("<h1 style=\"margin:0 0 4px;font-size:26px\">SkillBridge - Placement Readiness</h1>")
            .append("<p style=\"margin:0 0 22px;color:#94a3b8;font-size:13px\">SIH 2026 - SIH26044 | Focus drive: ")
            .append(escape(focus.getId() + " " + focus.getTitle())).append(" | Generated ")
            .append(LocalDateTime.now().format(STAMP)).append("</p>");

        html.append("<div style=\"display:flex;gap:14px;flex-wrap:wrap;margin-bottom:26px\">");
        html.append(card("Students", String.valueOf(students.size()), "#38bdf8"));
        html.append(card("Open postings", String.valueOf(countOpen(store)), "#a78bfa"));
        html.append(card("Cohort readiness", cohortAverage + "%", "#34d399"));
        html.append(card("Applications", String.valueOf(totalApplications), "#fbbf24"));
        html.append("</div>");

        html.append(section("Skill shortage heatmap"));
        html.append("<table style=\"width:100%;border-collapse:collapse;font-size:13px\">");
        for (AnalyticsService.SkillShortage shortage : shortages) {
            int percent = (int) Math.min(100, shortage.getAverageDeficit());
            html.append("<tr><td style=\"padding:6px 10px;width:190px\">")
                .append(escape(shortage.getSkillName()))
                .append("</td><td style=\"padding:6px 0\">")
                .append("<div style=\"background:#1e293b;border-radius:5px;height:16px;width:100%\">")
                .append("<div style=\"background:linear-gradient(90deg,#f97316,#ef4444);height:16px;border-radius:5px;width:")
                .append(percent * 4).append("px\"></div></div></td>")
                .append("<td style=\"padding:6px 10px;text-align:right;color:#94a3b8\">+")
                .append(shortage.getAverageDeficit()).append(" pts / ")
                .append(shortage.getAffectedStudents()).append(" students</td></tr>");
        }
        html.append("</table>");

        html.append(section("Branch readiness"));
        html.append("<table style=\"width:100%;border-collapse:collapse;font-size:13px\">")
            .append("<tr style=\"color:#94a3b8;text-align:left\"><th style=\"padding:6px 10px\">Branch</th>")
            .append("<th>Students</th><th>Avg CGPA</th><th>Avg readiness</th><th>Ready</th></tr>");
        for (AnalyticsService.BranchStat stat : branches) {
            html.append("<tr style=\"border-top:1px solid #1e293b\"><td style=\"padding:8px 10px\">")
                .append(escape(stat.getBranch())).append("</td><td>").append(stat.getStudentCount())
                .append("</td><td>").append(stat.getAverageCgpa()).append("</td><td>")
                .append(stat.getAverageReadiness()).append("%</td><td>")
                .append(stat.getReadyCount()).append("</td></tr>");
        }
        html.append("</table>");

        html.append(section("Recruitment funnel"));
        html.append("<table style=\"width:100%;border-collapse:collapse;font-size:13px\">");
        for (Map.Entry<ApplicationStatus, Integer> entry : funnel.entrySet()) {
            html.append("<tr><td style=\"padding:6px 10px;width:190px\">")
                .append(entry.getKey().label()).append("</td><td style=\"padding:6px 0\">")
                .append("<div style=\"background:#1e293b;border-radius:5px;height:14px\">")
                .append("<div style=\"background:#38bdf8;height:14px;border-radius:5px;width:")
                .append(entry.getValue() * 40).append("px\"></div></div></td>")
                .append("<td style=\"padding:6px 10px;text-align:right;color:#94a3b8\">")
                .append(entry.getValue()).append("</td></tr>");
        }
        html.append("</table>");

        html.append(section("Student readiness (top 8)"));
        html.append("<table style=\"width:100%;border-collapse:collapse;font-size:13px\">")
            .append("<tr style=\"color:#94a3b8;text-align:left\"><th style=\"padding:6px 10px\">Roll</th>")
            .append("<th>Name</th><th>Branch</th><th>Score</th><th>Tier</th></tr>");
        int shown = 0;
        for (Map.Entry<String, Double> entry : readiness.entrySet()) {
            if (shown++ >= 8) {
                break;
            }
            Student student = store.findStudent(entry.getKey()).orElse(null);
            String name = student == null ? "-" : student.getName();
            String branch = student == null ? "-" : student.getBranch();
            html.append("<tr style=\"border-top:1px solid #1e293b\"><td style=\"padding:8px 10px\">")
                .append(escape(entry.getKey())).append("</td><td>").append(escape(name))
                .append("</td><td>").append(escape(branch)).append("</td><td>")
                .append(entry.getValue()).append("%</td><td>")
                .append(AnalyticsService.readinessTier(entry.getValue())).append("</td></tr>");
        }
        html.append("</table>");
        html.append("<p style=\"margin-top:26px;color:#64748b;font-size:12px\">"
                + "Generated by SkillBridge (Java 17, zero external dependencies). "
                + "Match score = weighted coverage of industry benchmarks.</p>");
        html.append("</div></body></html>");

        Files.write(file, html.toString().getBytes(StandardCharsets.UTF_8));
        return file;
    }

    private int countOpen(DataStore store) {
        int open = 0;
        for (Opportunity opportunity : store.getOpportunities()) {
            if (opportunity.isOpen()) {
                open++;
            }
        }
        return open;
    }

    private String card(String label, String value, String accent) {
        return "<div style=\"flex:1 1 180px;background:#1e293b;border-left:4px solid " + accent
                + ";border-radius:8px;padding:14px 16px\"><div style=\"color:#94a3b8;font-size:12px\">"
                + escape(label) + "</div><div style=\"font-size:24px;font-weight:600\">"
                + escape(value) + "</div></div>";
    }

    private String section(String title) {
        return "<h2 style=\"font-size:15px;text-transform:uppercase;letter-spacing:1px;color:#cbd5e1;"
                + "margin:26px 0 10px;border-bottom:1px solid #1e293b;padding-bottom:6px\">"
                + escape(title) + "</h2>";
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
```

---

## 27. `src/main/java/com/skillbridge/service/SeedData.java`

```java
package com.skillbridge.service;

import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.OpportunityType;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;
import com.skillbridge.repository.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo dataset so the portal is useful the very first time it starts:
 * 12 students across 4 branches, 5 live postings from the three roles the
 * SIH statement describes, and a few applications already in the pipeline.
 * Delete /data/*.txt if you want a clean slate - the seeder runs again.
 */
public final class SeedData {

    private SeedData() {
    }

    public static void seed(DataStore store) {
        // ------------------------------ students ------------------------------
        addStudent(store, "21CSE001", "Aarav Mehta", "CSE", 8.4, 2027,
                new int[]{70, 65, 60, 55, 60, 70, 65, 40},
                "Oracle Java Foundations", "AWS Cloud Practitioner");
        addStudent(store, "21CSE002", "Diya Sharma", "CSE", 9.1, 2027,
                new int[]{90, 80, 85, 75, 80, 85, 90, 60},
                "Spring Boot REST Certificate", "NPTEL DSA (Elite)");
        addStudent(store, "21CSE003", "Rohan Das", "CSE", 7.2, 2027,
                new int[]{45, 50, 40, 30, 55, 45, 50, 25},
                "Git Intermediate");
        addStudent(store, "21CSE004", "Priya Verma", "CSE", 8.0, 2027,
                new int[]{75, 60, 70, 50, 65, 70, 60, 45},
                "Placement-prep DSA Sprint");
        addStudent(store, "21IT001", "Sneha Iyer", "IT", 8.8, 2027,
                new int[]{85, 75, 80, 65, 75, 80, 70, 55},
                "Full Stack Internship Certificate");
        addStudent(store, "21IT002", "Kabir Nair", "IT", 6.9, 2027,
                new int[]{40, 45, 35, 25, 50, 40, 45, 20},
                "Linux Basics");
        addStudent(store, "21IT003", "Farhan Khan", "IT", 7.5, 2027,
                new int[]{60, 70, 55, 45, 60, 55, 60, 35},
                "SQL for Data Analysis");
        addStudent(store, "21AI001", "Ishita Roy", "AIML", 9.3, 2027,
                new int[]{80, 70, 90, 60, 70, 85, 80, 90},
                "ML Specialisation", "Kaggle Competition Top 10%");
        addStudent(store, "21AI002", "Aditya Bose", "AIML", 7.8, 2027,
                new int[]{55, 60, 65, 40, 60, 55, 60, 70},
                "Pandas Data Cleaning Track");
        addStudent(store, "21AI003", "Tanmay Joshi", "AIML", 7.0, 2027,
                new int[]{50, 55, 45, 30, 45, 50, 55, 65},
                "Python Automation");
        addStudent(store, "21EC001", "Ananya Ghosh", "ECE", 8.1, 2027,
                new int[]{65, 55, 60, 35, 50, 60, 55, 50},
                "Embedded C Workshop");
        addStudent(store, "21EC002", "Vivek Menon", "ECE", 6.4, 2027,
                new int[]{35, 40, 30, 20, 40, 35, 40, 25},
                "Communication Skills Workshop");

        // ---------------------------- opportunities ---------------------------
        store.addOpportunity(new Opportunity("OPP-001", OpportunityType.INTERNSHIP,
                "AyurTech AI Labs", "Backend Developer Intern (Java)", "Pune", 25000,
                requirements(new Object[][]{
                        {"Java", 75, 1.5}, {"SQL", 65, 1.2}, {"Spring Boot", 60, 1.3},
                        {"Git", 50, 0.8}, {"Communication", 60, 0.7}})));

        store.addOpportunity(new Opportunity("OPP-002", OpportunityType.PLACEMENT,
                "TechCorp Solutions", "Software Engineer Trainee", "Bengaluru", 45000,
                requirements(new Object[][]{
                        {"DSA", 70, 2.0}, {"Java", 70, 1.2}, {"SQL", 60, 1.0},
                        {"Problem Solving", 70, 1.0}})));

        store.addOpportunity(new Opportunity("OPP-003", OpportunityType.INTERNSHIP,
                "Infosys Springboard", "Data Analytics Intern", "Remote", 15000,
                requirements(new Object[][]{
                        {"Python", 60, 1.2}, {"SQL", 70, 1.5}, {"Data Cleaning", 55, 1.0},
                        {"Communication", 55, 0.6}})));

        store.addOpportunity(new Opportunity("OPP-004", OpportunityType.PLACEMENT,
                "All India Institute of Ayurveda", "Health Informatics Associate", "New Delhi", 38000,
                requirements(new Object[][]{
                        {"Python", 65, 1.2}, {"Machine Learning", 60, 1.4},
                        {"Data Cleaning", 60, 0.9}, {"Documentation", 55, 0.8}})));

        store.addOpportunity(new Opportunity("OPP-005", OpportunityType.FACULTY_FDP,
                "NIT Tiruchirappalli", "FDP: Health Informatics & Research Collaboration", "Tiruchirappalli", 0,
                requirements(new Object[][]{
                        {"Machine Learning", 55, 1.0}, {"Documentation", 65, 1.0},
                        {"Communication", 70, 1.0}})));

        // ---------------------------- applications ----------------------------
        addApplication(store, 1, "21CSE002", "OPP-002", 88.4, ApplicationStatus.INTERVIEW,
                LocalDate.now().minusDays(12));
        addApplication(store, 2, "21IT001", "OPP-001", 82.1, ApplicationStatus.SHORTLISTED,
                LocalDate.now().minusDays(9));
        addApplication(store, 3, "21AI001", "OPP-004", 86.7, ApplicationStatus.SELECTED,
                LocalDate.now().minusDays(21));
        addApplication(store, 4, "21CSE001", "OPP-001", 71.3, ApplicationStatus.UNDER_REVIEW,
                LocalDate.now().minusDays(7));
        addApplication(store, 5, "21AI002", "OPP-003", 74.9, ApplicationStatus.APPLIED,
                LocalDate.now().minusDays(3));
        addApplication(store, 6, "21EC002", "OPP-002", 41.2, ApplicationStatus.REJECTED,
                LocalDate.now().minusDays(15));
        addApplication(store, 7, "21IT003", "OPP-003", 78.6, ApplicationStatus.UNDER_REVIEW,
                LocalDate.now().minusDays(5));
    }

    private static void addStudent(DataStore store, String roll, String name, String branch,
                                   double cgpa, int year, int[] levels, String... certifications) {
        Student student = new Student(roll, name, branch, cgpa, year);
        String[] skills = {"Java", "SQL", "DSA", "Spring Boot", "Git", "Communication",
                "Problem Solving", "Machine Learning"};
        for (int i = 0; i < skills.length && i < levels.length; i++) {
            student.setSkillLevel(skills[i], levels[i]);
        }
        for (String certification : certifications) {
            student.addCertification(certification);
        }
        store.addStudent(student);
    }

    private static List<SkillRequirement> requirements(Object[][] rows) {
        List<SkillRequirement> list = new ArrayList<>();
        for (Object[] row : rows) {
            list.add(new SkillRequirement((String) row[0], (Integer) row[1], (Double) row[2]));
        }
        return list;
    }

    private static void addApplication(DataStore store, int id, String roll, String opportunityId,
                                       double score, ApplicationStatus status, LocalDate date) {
        store.addApplication(new Application(id, roll, opportunityId, score, status, date));
    }
}
```

---

## 28. `src/main/java/com/skillbridge/cli/ConsoleUtils.java`

```java
package com.skillbridge.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * All console I/O of the app lives here: safe prompting (never throws on bad
 * input), simple tables, and ASCII bars. Keeping it in one class means the
 * screens stay readable and a future web/JavaFX UI can replace it in a day.
 */
public class ConsoleUtils {

    private final BufferedReader reader;
    private boolean eof;

    public ConsoleUtils() {
        this.reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    }

    /** True once stdin is closed, so menus can stop instead of looping forever. */
    public boolean isEof() {
        return eof;
    }

    public void heading(String title) {
        System.out.println();
        System.out.println("==============================================================");
        System.out.println("  " + title);
        System.out.println("==============================================================");
    }

    public void sub(String title) {
        System.out.println();
        System.out.println("-- " + title + " " + repeat('-', Math.max(0, 56 - title.length())));
    }

    public String readText(String prompt) {
        System.out.print(prompt);
        try {
            String line = reader.readLine();
            if (line == null) {
                eof = true;
                return "";
            }
            return line.trim();
        } catch (IOException exception) {
            eof = true;
            return "";
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (!eof) {
            String raw = readText(prompt);
            if (eof) {
                return min;
            }
            try {
                int value = Integer.parseInt(raw);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the retry message
            }
            System.out.println("  ! Please enter a number between " + min + " and " + max + ".");
        }
        return min;
    }

    public double readDouble(String prompt, double min, double max) {
        while (!eof) {
            String raw = readText(prompt);
            if (eof) {
                return min;
            }
            try {
                double value = Double.parseDouble(raw);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the retry message
            }
            System.out.println("  ! Please enter a value between " + min + " and " + max + ".");
        }
        return min;
    }

    public boolean confirm(String prompt) {
        String answer = readText(prompt + " (y/n): ").toLowerCase();
        return answer.startsWith("y");
    }

    public void table(String[] headers, List<String[]> rows) {
        int[] widths = new int[headers.length];
        for (int i = 0; i < headers.length; i++) {
            widths[i] = headers[i].length();
        }
        for (String[] row : rows) {
            for (int i = 0; i < headers.length; i++) {
                widths[i] = Math.max(widths[i], cell(row, i).length());
            }
        }
        printRow(headers, widths);
        StringBuilder rule = new StringBuilder(" ");
        for (int i = 0; i < widths.length; i++) {
            rule.append(repeat('-', widths[i])).append(i == widths.length - 1 ? "-" : "-+-");
        }
        System.out.println(rule);
        for (String[] row : rows) {
            printRow(row, widths);
        }
        if (rows.isEmpty()) {
            System.out.println("  (nothing to show yet)");
        }
    }

    private void printRow(String[] row, int[] widths) {
        StringBuilder line = new StringBuilder(" ");
        for (int i = 0; i < widths.length; i++) {
            String value = cell(row, i);
            line.append(value).append(repeat(' ', widths[i] - value.length())).append(" | ");
        }
        System.out.println(line.toString().trim());
    }

    private String cell(String[] row, int index) {
        if (row == null || index >= row.length || row[index] == null) {
            return "";
        }
        return row[index];
    }

    /** "#" filled bar for scores, e.g. bar(75, 20) -> 15 hashes + 5 dots. */
    public String bar(double percent, int width) {
        int filled = (int) Math.round(Math.max(0, Math.min(100, percent)) / 100.0 * width);
        return repeat('#', filled) + repeat('.', width - filled);
    }

    public String repeat(char character, int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < Math.max(0, count); i++) {
            builder.append(character);
        }
        return builder.toString();
    }

    public void line() {
        System.out.println("--------------------------------------------------------------");
    }
}
```

---

## 29. `src/main/java/com/skillbridge/cli/ConsoleApp.java`

```java
package com.skillbridge.cli;

import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.OpportunityType;
import com.skillbridge.model.Skill;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;
import com.skillbridge.repository.DataStore;
import com.skillbridge.repository.SkillCatalog;
import com.skillbridge.service.AnalyticsService;
import com.skillbridge.service.AssessmentService;
import com.skillbridge.service.GapStatus;
import com.skillbridge.service.MatchResult;
import com.skillbridge.service.RecommendationService;
import com.skillbridge.service.ReportService;
import com.skillbridge.service.ScoredCandidate;
import com.skillbridge.service.SeedData;
import com.skillbridge.service.SkillGap;
import com.skillbridge.service.SkillMatchEngine;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Role-based console portal. Three actors from the SIH-26044 statement get three
 * menus: students (assess, match, apply), industry (post, shortlist, move the
 * pipeline) and the placement officer (cohort analytics and exports).
 */
public class ConsoleApp {

    private final DataStore store;
    private final Path reportsDir;
    private final ConsoleUtils io = new ConsoleUtils();
    private final SkillMatchEngine engine = new SkillMatchEngine();
    private final AssessmentService assessment = new AssessmentService();
    private final AnalyticsService analytics = new AnalyticsService();
    private final RecommendationService recommender = new RecommendationService();
    private final ReportService reports = new ReportService();
    private Opportunity focusDrive;

    public ConsoleApp(DataStore store, Path reportsDir) {
        this.store = store;
        this.reportsDir = reportsDir;
        if (!store.getOpportunities().isEmpty()) {
            this.focusDrive = store.getOpportunities().get(0);
        }
    }

    // ======================================================================
    // Shell
    // ======================================================================

    public void run() {
        banner();
        while (!io.isEof()) {
            io.heading("MAIN MENU");
            System.out.println("  1) Student portal");
            System.out.println("  2) Recruiter / industry portal");
            System.out.println("  3) Placement officer dashboard");
            System.out.println("  4) About this project (SIH26044)");
            System.out.println("  5) Save data and exit");
            int choice = io.readInt("Choose an option: ", 1, 5);
            switch (choice) {
                case 1:
                    studentMenu();
                    break;
                case 2:
                    recruiterMenu();
                    break;
                case 3:
                    officerMenu();
                    break;
                case 4:
                    about();
                    break;
                default:
                    shutdown();
                    return;
            }
        }
        shutdown();
    }

    private void banner() {
        System.out.println();
        System.out.println("  ####  #  #  #  #     #     ####  ####  #  ####  ####");
        System.out.println("  #     # #   #  ##   #     #  #  #  #  #  #  #  #");
        System.out.println("  ####  ##    #  # #  #     ####  ####  #  ####  ###");
        System.out.println("     #  # #   #  #  # #     #  #  #  #  #  #     #");
        System.out.println("  ####  #  #  #  #   ##     ####  #  #  #  #     ####");
        System.out.println();
        System.out.println("  Academia-Industry Skill Mapping, Internship & Placement Portal");
        System.out.println("  Smart India Hackathon 2026 | Problem Statement SIH26044");
        System.out.println("  Ministry of Ayush / All India Institute of Ayurveda (Software)");
        System.out.println("  Students: " + store.getStudents().size()
                + " | Postings: " + store.getOpportunities().size()
                + " | Applications: " + store.getApplications().size());
    }

    private void about() {
        io.heading("ABOUT SKILLBRIDGE");
        System.out.println("  Problem statement : SIH26044 - Portal for Academia-Industry collaboration");
        System.out.println("                      for Skill Mapping, Internships and Placement");
        System.out.println("  Category / theme  : Software / Smart Automation");
        System.out.println("  Core idea         : one auditable skill-exchange layer between students,");
        System.out.println("                      industry and the institution.");
        System.out.println();
        System.out.println("  Match formula     : score = SUM(min(student, required) x weight)");
        System.out.println("                              / SUM(required x weight) x 100");
        System.out.println("  Gap bands         : Strong (meets), Moderate (<=20 short), Priority (>20 short)");
        System.out.println("  Readiness tiers   : Ready >= 80, Almost Ready >= 60, else Needs Work");
        System.out.println();
        System.out.println("  Layers            : model -> repository (flat-file persistence) -> service");
        System.out.println("                      (matching, assessment, analytics, reports) -> cli");
        System.out.println("  Data files        : data/students.txt, opportunities.txt, applications.txt");
        System.out.println("  Outputs           : reports/placement_readiness.csv, reports/dashboard.html");
    }

    private void shutdown() {
        try {
            store.save();
            System.out.println();
            System.out.println("  Data saved to " + store.getStudents().size() + " students, "
                    + store.getApplications().size() + " applications. Goodbye!");
        } catch (IOException exception) {
            System.out.println("  ! Could not save data: " + exception.getMessage());
        }
    }

    // ======================================================================
    // Student portal
    // ======================================================================

    private void studentMenu() {
        io.heading("STUDENT LOGIN");
        List<String[]> rows = new ArrayList<>();
        for (Student student : store.getStudents()) {
            rows.add(new String[]{student.getRollNo(), student.getName(), student.getBranch(),
                    String.valueOf(student.getCgpa())});
        }
        io.table(new String[]{"Roll No", "Name", "Branch", "CGPA"}, rows);
        String roll = io.readText("Enter your roll number (blank to go back): ");
        if (roll.isEmpty()) {
            return;
        }
        Optional<Student> found = store.findStudent(roll);
        if (!found.isPresent()) {
            System.out.println("  ! No student found with roll number " + roll);
            return;
        }
        Student student = found.get();

        while (!io.isEof()) {
            io.heading("STUDENT PORTAL - " + student.getName() + " (" + student.getRollNo() + ")");
            System.out.println("  1) My skill profile");
            System.out.println("  2) Take / retake the skill assessment");
            System.out.println("  3) Opportunities ranked for me");
            System.out.println("  4) Skill-gap analysis for one opportunity");
            System.out.println("  5) What-if simulator (if I improve one skill...)");
            System.out.println("  6) Apply to an opportunity");
            System.out.println("  7) My applications");
            System.out.println("  8) Learning recommendations");
            System.out.println("  9) Back to main menu");
            int choice = io.readInt("Choose an option: ", 1, 9);
            switch (choice) {
                case 1:
                    printSkillProfile(student);
                    break;
                case 2:
                    runAssessment(student);
                    break;
                case 3:
                    rankedMatches(student);
                    break;
                case 4:
                    gapAnalysis(student);
                    break;
                case 5:
                    whatIfSimulator(student);
                    break;
                case 6:
                    applyToOpportunity(student);
                    break;
                case 7:
                    showMyApplications(student);
                    break;
                case 8:
                    showLearningPath(student);
                    break;
                default:
                    return;
            }
        }
    }

    private void printSkillProfile(Student student) {
        io.sub("Skill profile of " + student.getName());
        System.out.println("  Branch: " + student.getBranch() + " | CGPA: " + student.getCgpa()
                + " | Graduating: " + student.getGraduationYear());
        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : student.getSkillScores().entrySet()) {
            Skill skill = SkillCatalog.resolve(entry.getKey());
            rows.add(new String[]{skill.getName(), skill.getCategory().label(),
                    entry.getValue() + "/100", io.bar(entry.getValue(), 20)});
        }
        io.table(new String[]{"Skill", "Category", "Level", "0 ................ 100"}, rows);
        System.out.println("  Average skill level: " + String.format("%.1f", student.averageSkillLevel())
                + " | Employability index: "
                + engine.employabilityIndex(student, store.getOpportunities()) + "%");
        System.out.println("  Verified certifications: " + (student.getCertifications().isEmpty()
                ? "none yet" : String.join(", ", student.getCertifications())));
    }

    private void runAssessment(Student student) {
        io.sub("Skill assessment - answer 0 to 4 for each question");
        int[] answers = new int[assessment.getQuestions().size()];
        for (int i = 0; i < assessment.getQuestions().size(); i++) {
            AssessmentService.Question question = assessment.getQuestions().get(i);
            System.out.println();
            System.out.println("  Q" + (i + 1) + ". [" + question.getSkillName() + "] " + question.getPrompt());
            for (String band : assessment.getBands()) {
                System.out.println("      " + band);
            }
            answers[i] = io.readInt("  Your answer (0-4): ", 0, 4);
            if (io.isEof()) {
                return;
            }
        }
        Map<String, Integer> scores = assessment.score(answers);
        for (Map.Entry<String, Integer> entry : scores.entrySet()) {
            student.setSkillLevel(entry.getKey(), entry.getValue());
        }
        System.out.println();
        System.out.println("  Assessment saved. Updated profile:");
        printSkillProfile(student);
    }

    private void rankedMatches(Student student) {
        io.sub("Opportunities ranked by your skill match");
        List<String[]> rows = new ArrayList<>();
        for (Opportunity opportunity : store.getOpportunities()) {
            double score = engine.evaluate(student, opportunity).getScore();
            rows.add(new String[]{opportunity.getId(), opportunity.getOrganization(),
                    opportunity.getType().label(), opportunity.getTitle(),
                    score + "%", AnalyticsService.readinessTier(score)});
        }
        rows.sort((left, right) -> Double.compare(parsePercent(right[4]), parsePercent(left[4])));
        io.table(new String[]{"ID", "Organization", "Type", "Role", "Match", "Readiness"}, rows);
        System.out.println("  Tip: option 4 shows exactly which skills are holding each score back.");
    }

    private double parsePercent(String value) {
        try {
            return Double.parseDouble(value.replace("%", ""));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private void gapAnalysis(Student student) {
        Optional<Opportunity> chosen = chooseOpportunity("Skill-gap analysis");
        if (!chosen.isPresent()) {
            return;
        }
        Opportunity opportunity = chosen.get();
        MatchResult match = engine.evaluate(student, opportunity);
        io.sub(opportunity.getOrganization() + " - " + opportunity.getTitle());
        System.out.println("  Match score: " + match.getScore() + "% ("
                + AnalyticsService.readinessTier(match.getScore()) + ")");
        List<String[]> rows = new ArrayList<>();
        for (SkillGap gap : match.getGaps()) {
            rows.add(new String[]{gap.getSkillName(),
                    String.valueOf(gap.getStudentLevel()),
                    String.valueOf(gap.getRequiredLevel()),
                    String.valueOf(gap.getWeight()),
                    gap.status().label(),
                    gap.status() == GapStatus.STRONG ? "+" + gap.surplus() : "-" + gap.deficit()});
        }
        io.table(new String[]{"Skill", "You", "Required", "Weight", "Status", "Delta"}, rows);
        System.out.println("  Recommendation: " + match.oneLineReason());
    }

    private void whatIfSimulator(Student student) {
        Optional<Opportunity> chosen = chooseOpportunity("What-if simulator");
        if (!chosen.isPresent()) {
            return;
        }
        Opportunity opportunity = chosen.get();
        double before = engine.evaluate(student, opportunity).getScore();
        System.out.println("  Current match for " + opportunity.getId() + ": " + before + "%");
        System.out.println("  Skills asked by this role: ");
        for (SkillRequirement requirement : opportunity.getRequirements()) {
            System.out.println("    - " + requirement.getSkillName() + " (you: "
                    + student.skillLevel(requirement.getSkillName()) + ", required: "
                    + requirement.getRequiredLevel() + ")");
        }
        String skill = io.readText("Which skill do you want to improve? ");
        if (skill.isEmpty()) {
            return;
        }
        int level = io.readInt("New level after the course (0-100): ", 0, 100);
        double after = recommender.whatIf(student, opportunity, engine, skill, level);
        System.out.println();
        System.out.println("  " + opportunity.getId() + ": " + before + "%  ->  " + after + "%"
                + "  (" + (after >= before ? "+" : "") + SkillMatchEngine.round(after - before) + " points)");
        System.out.println("  " + io.bar(before, 30) + "  now");
        System.out.println("  " + io.bar(after, 30) + "  simulated");
        System.out.println("  This simulation is not saved - commit to the course first.");
    }

    private void applyToOpportunity(Student student) {
        Optional<Opportunity> chosen = chooseOpportunity("Apply to an opportunity");
        if (!chosen.isPresent()) {
            return;
        }
        Opportunity opportunity = chosen.get();
        if (!opportunity.isOpen()) {
            System.out.println("  ! This posting is closed.");
            return;
        }
        if (store.hasAlreadyApplied(student.getRollNo(), opportunity.getId())) {
            System.out.println("  ! You have already applied to " + opportunity.getId() + ".");
            return;
        }
        double score = engine.evaluate(student, opportunity).getScore();
        System.out.println("  Your match: " + score + "% (" + AnalyticsService.readinessTier(score) + ")");
        if (!io.confirm("  Submit application?")) {
            System.out.println("  Application cancelled.");
            return;
        }
        Application application = store.createApplication(student.getRollNo(), opportunity.getId(), score);
        System.out.println("  Done - application #" + application.getId()
                + " created with status " + application.getStatus().label() + ".");
    }

    private void showMyApplications(Student student) {
        io.sub("My applications");
        List<String[]> rows = new ArrayList<>();
        for (Application application : store.applicationsOf(student.getRollNo())) {
            Optional<Opportunity> opportunity = store.findOpportunity(application.getOpportunityId());
            rows.add(new String[]{"#" + application.getId(),
                    opportunity.map(Opportunity::getOrganization).orElse("-"),
                    opportunity.map(Opportunity::getTitle).orElse("-"),
                    application.getMatchScoreAtApply() + "%",
                    application.getStatus().label(),
                    application.getAppliedOn().toString()});
        }
        io.table(new String[]{"Id", "Organization", "Role", "Match", "Status", "Applied on"}, rows);
    }

    private void showLearningPath(Student student) {
        Optional<Opportunity> chosen = chooseOpportunity("Learning recommendations");
        if (!chosen.isPresent()) {
            return;
        }
        MatchResult match = engine.evaluate(student, chosen.get());
        io.sub("Next actions to become eligible for " + chosen.get().getId());
        int index = 1;
        for (String suggestion : recommender.recommend(match, 8)) {
            System.out.println("  " + (index++) + ". " + suggestion);
        }
    }

    // ======================================================================
    // Recruiter portal
    // ======================================================================

    private void recruiterMenu() {
        String organization = chooseOrganization();
        if (organization.isEmpty()) {
            return;
        }
        while (!io.isEof()) {
            io.heading("RECRUITER PORTAL - " + organization);
            System.out.println("  1) Post a new opportunity");
            System.out.println("  2) My postings");
            System.out.println("  3) Ranked shortlist for a posting");
            System.out.println("  4) Update an application stage");
            System.out.println("  5) Back to main menu");
            int choice = io.readInt("Choose an option: ", 1, 5);
            switch (choice) {
                case 1:
                    postOpportunity(organization);
                    break;
                case 2:
                    viewPostings(organization);
                    break;
                case 3:
                    shortlist(organization);
                    break;
                case 4:
                    updateStage(organization);
                    break;
                default:
                    return;
            }
        }
    }

    private String chooseOrganization() {
        io.heading("INDUSTRY LOGIN");
        Set<String> organizations = new LinkedHashSet<>();
        for (Opportunity opportunity : store.getOpportunities()) {
            organizations.add(opportunity.getOrganization());
        }
        int index = 1;
        for (String organization : organizations) {
            System.out.println("  " + (index++) + ") " + organization);
        }
        System.out.println("  0) Register a new company");
        int choice = io.readInt("Choose a company: ", 0, Math.max(1, organizations.size()));
        if (choice == 0) {
            return io.readText("Company name: ");
        }
        index = 1;
        for (String organization : organizations) {
            if (index++ == choice) {
                return organization;
            }
        }
        return "";
    }

    private void postOpportunity(String organization) {
        io.sub("New opportunity for " + organization);
        String title = io.readText("Role / title (blank to cancel): ");
        if (title.isEmpty()) {
            return;
        }
        System.out.println("  1) Internship   2) Placement / job   3) Faculty / FDP");
        int typeChoice = io.readInt("Type: ", 1, 3);
        OpportunityType type = typeChoice == 1 ? OpportunityType.INTERNSHIP
                : typeChoice == 2 ? OpportunityType.PLACEMENT : OpportunityType.FACULTY_FDP;
        String location = io.readText("Location: ");
        int stipend = io.readInt("Stipend / monthly pay in Rs. (0 if unpaid): ", 0, 500000);

        System.out.println();
        System.out.println("  Add skill requirements one by one. Known skills:");
        System.out.println("  " + SkillCatalog.asCsvList());
        List<SkillRequirement> requirements = new ArrayList<>();
        while (!io.isEof()) {
            String skillName = io.readText("Skill (blank to finish): ");
            if (skillName.isEmpty()) {
                break;
            }
            Skill skill = SkillCatalog.resolve(skillName);
            int level = io.readInt("  Industry benchmark 0-100: ", 0, 100);
            double weight = io.readDouble("  Importance weight 0.5-3.0: ", 0.1, 5.0);
            requirements.add(new SkillRequirement(skill.getName(), level, weight));
        }
        if (requirements.isEmpty()) {
            System.out.println("  ! A posting needs at least one skill requirement. Cancelled.");
            return;
        }
        Opportunity opportunity = new Opportunity(store.newOpportunityId(), type, organization,
                title, location.isEmpty() ? "Not specified" : location, stipend, requirements);
        store.addOpportunity(opportunity);
        System.out.println();
        System.out.println("  Posted " + opportunity.describe());
        List<ScoredCandidate> top = engine.rank(store.getStudents(), opportunity);
        io.sub("Best 3 matches already in the talent pool");
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < Math.min(3, top.size()); i++) {
            ScoredCandidate candidate = top.get(i);
            rows.add(new String[]{candidate.getStudent().getRollNo(),
                    candidate.getStudent().getName(),
                    candidate.getStudent().getBranch(),
                    candidate.getScore() + "%", candidate.getMatch().oneLineReason()});
        }
        io.table(new String[]{"Roll", "Name", "Branch", "Match", "Why"}, rows);
    }

    private void viewPostings(String organization) {
        io.sub("Postings by " + organization);
        List<String[]> rows = new ArrayList<>();
        for (Opportunity opportunity : store.getOpportunities()) {
            if (!opportunity.getOrganization().equalsIgnoreCase(organization)) {
                continue;
            }
            rows.add(new String[]{opportunity.getId(), opportunity.getType().label(),
                    opportunity.getTitle(), String.valueOf(opportunity.getRequirements().size()),
                    String.valueOf(store.applicationsFor(opportunity.getId()).size()),
                    opportunity.isOpen() ? "OPEN" : "CLOSED"});
        }
        io.table(new String[]{"ID", "Type", "Role", "Skills", "Applications", "Status"}, rows);
    }

    private void shortlist(String organization) {
        Optional<Opportunity> chosen = chooseOpportunityOf(organization, "Ranked shortlist");
        if (!chosen.isPresent()) {
            return;
        }
        Opportunity opportunity = chosen.get();
        List<ScoredCandidate> ranked = engine.rank(store.getStudents(), opportunity);
        io.sub(opportunity.getId() + " - " + opportunity.getTitle()
                + " | " + ranked.size() + " candidates ranked");
        List<String[]> rows = new ArrayList<>();
        int qualified = 0;
        for (ScoredCandidate candidate : ranked) {
            if (candidate.getMatch().isFullyQualified()) {
                qualified++;
            }
            rows.add(new String[]{candidate.getStudent().getRollNo(),
                    candidate.getStudent().getName(),
                    candidate.getStudent().getBranch(),
                    String.valueOf(candidate.getStudent().getCgpa()),
                    candidate.getScore() + "%",
                    AnalyticsService.readinessTier(candidate.getScore()),
                    candidate.getMatch().oneLineReason()});
        }
        io.table(new String[]{"Roll", "Name", "Branch", "CGPA", "Match", "Tier", "Explainable reason"}, rows);
        System.out.println("  Fully qualified candidates: " + qualified + " of " + ranked.size());
    }

    private void updateStage(String organization) {
        Optional<Opportunity> chosen = chooseOpportunityOf(organization, "Update pipeline");
        if (!chosen.isPresent()) {
            return;
        }
        List<Application> applications = store.applicationsFor(chosen.get().getId());
        if (applications.isEmpty()) {
            System.out.println("  No applications for " + chosen.get().getId() + " yet.");
            return;
        }
        List<String[]> rows = new ArrayList<>();
        for (Application application : applications) {
            Optional<Student> student = store.findStudent(application.getStudentRollNo());
            rows.add(new String[]{"#" + application.getId(), application.getStudentRollNo(),
                    student.map(Student::getName).orElse("-"),
                    application.getMatchScoreAtApply() + "%", application.getStatus().label()});
        }
        io.table(new String[]{"Id", "Roll", "Name", "Match", "Status"}, rows);
        int id = io.readInt("Application id to update (0 to cancel): ", 0, 9999);
        if (id == 0) {
            return;
        }
        Optional<Application> application = store.findApplication(id);
        if (!application.isPresent()) {
            System.out.println("  ! No application #" + id);
            return;
        }
        System.out.println("  1) Advance to next stage   2) Reject   3) Set a specific stage");
        int choice = io.readInt("Choice: ", 1, 3);
        ApplicationStatus newStatus;
        if (choice == 1) {
            newStatus = application.get().getStatus().next();
            if (newStatus == null) {
                System.out.println("  ! Already at the final stage.");
                return;
            }
        } else if (choice == 2) {
            newStatus = ApplicationStatus.REJECTED;
        } else {
            System.out.println("  1 Applied 2 Under Review 3 Shortlisted 4 Interview 5 Selected 6 Rejected");
            int stage = io.readInt("Stage: ", 1, 6);
            newStatus = ApplicationStatus.values()[stage - 1];
        }
        application.get().setStatus(newStatus);
        System.out.println("  Application #" + id + " is now " + newStatus.label() + ".");
    }

    // ======================================================================
    // Placement officer dashboard
    // ======================================================================

    private void officerMenu() {
        while (!io.isEof()) {
            io.heading("PLACEMENT OFFICER DASHBOARD");
            System.out.println("  Focus drive: " + (focusDrive == null ? "none"
                    : focusDrive.getId() + " - " + focusDrive.getTitle()));
            System.out.println("  1) Cohort readiness summary");
            System.out.println("  2) Skill shortage heatmap");
            System.out.println("  3) Recruitment funnel");
            System.out.println("  4) Top students for the focus drive");
            System.out.println("  5) Export CSV report");
            System.out.println("  6) Export HTML dashboard");
            System.out.println("  7) Change focus drive");
            System.out.println("  8) Back to main menu");
            int choice = io.readInt("Choose an option: ", 1, 8);
            switch (choice) {
                case 1:
                    readinessSummary();
                    break;
                case 2:
                    shortageHeatmap();
                    break;
                case 3:
                    funnelView();
                    break;
                case 4:
                    topStudents();
                    break;
                case 5:
                    exportCsv();
                    break;
                case 6:
                    exportHtml();
                    break;
                case 7:
                    chooseOpportunity("Focus drive").ifPresent(opportunity -> focusDrive = opportunity);
                    break;
                default:
                    return;
            }
        }
    }

    private void readinessSummary() {
        if (!ensureFocusDrive()) {
            return;
        }
        io.sub("Readiness vs " + focusDrive.getId());
        List<String[]> rows = new ArrayList<>();
        for (AnalyticsService.BranchStat stat
                : analytics.branchStats(store.getStudents(), focusDrive, engine)) {
            rows.add(new String[]{stat.getBranch(), String.valueOf(stat.getStudentCount()),
                    String.valueOf(stat.getAverageCgpa()),
                    stat.getAverageReadiness() + "%",
                    String.valueOf(stat.getReadyCount())});
        }
        io.table(new String[]{"Branch", "Students", "Avg CGPA", "Avg readiness", "Ready"}, rows);
        Map<String, Integer> tiers = analytics.tierDistribution(store.getStudents(), focusDrive, engine);
        for (Map.Entry<String, Integer> entry : tiers.entrySet()) {
            System.out.println("  " + entry.getKey() + ": " + entry.getValue()
                    + (entry.getValue() == 1 ? " student " : " students ")
                    + io.bar(entry.getValue() * 100.0 / Math.max(1, store.getStudents().size()), 20));
        }
    }

    private void shortageHeatmap() {
        if (!ensureFocusDrive()) {
            return;
        }
        io.sub("Skill shortage across the cohort");
        List<String[]> rows = new ArrayList<>();
        for (AnalyticsService.SkillShortage shortage
                : analytics.shortages(store.getStudents(), focusDrive, engine)) {
            rows.add(new String[]{shortage.getSkillName(),
                    "+" + shortage.getAverageDeficit() + " pts",
                    String.valueOf(shortage.getAffectedStudents()),
                    io.bar(shortage.getAverageDeficit(), 24)});
        }
        io.table(new String[]{"Skill", "Avg deficit", "Students short", "Severity"}, rows);
        System.out.println("  Use this to plan workshops: high deficit + many students = next FDP.");
    }

    private void funnelView() {
        io.sub("Recruitment funnel (all drives)");
        Map<ApplicationStatus, Integer> funnel = analytics.funnel(store.getApplications());
        for (Map.Entry<ApplicationStatus, Integer> entry : funnel.entrySet()) {
            System.out.println("  " + entry.getKey().label() + io.repeat('.', 16 - entry.getKey().label().length())
                    + " " + entry.getValue() + "  " + io.bar(entry.getValue() * 20, 20));
        }
        System.out.println("  Conversion to interview/selected: "
                + analytics.conversionRate(store.getApplications()) + "%");
    }

    private void topStudents() {
        if (!ensureFocusDrive()) {
            return;
        }
        io.sub("Top candidates for " + focusDrive.getId());
        List<ScoredCandidate> ranked = engine.rank(store.getStudents(), focusDrive);
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < Math.min(5, ranked.size()); i++) {
            ScoredCandidate candidate = ranked.get(i);
            rows.add(new String[]{String.valueOf(i + 1), candidate.getStudent().getRollNo(),
                    candidate.getStudent().getName(), candidate.getStudent().getBranch(),
                    candidate.getScore() + "%", candidate.getMatch().oneLineReason()});
        }
        io.table(new String[]{"#", "Roll", "Name", "Branch", "Match", "Why"}, rows);
    }

    private void exportCsv() {
        if (!ensureFocusDrive()) {
            return;
        }
        try {
            Path file = reports.exportCsv(reportsDir, store, focusDrive);
            System.out.println("  CSV written to " + file.toAbsolutePath());
        } catch (IOException exception) {
            System.out.println("  ! Export failed: " + exception.getMessage());
        }
    }

    private void exportHtml() {
        if (!ensureFocusDrive()) {
            return;
        }
        try {
            Path file = reports.exportHtml(reportsDir, store, focusDrive);
            System.out.println("  HTML dashboard written to " + file.toAbsolutePath());
            System.out.println("  Open it in any browser - no internet or server needed.");
        } catch (IOException exception) {
            System.out.println("  ! Export failed: " + exception.getMessage());
        }
    }

    private boolean ensureFocusDrive() {
        if (focusDrive != null) {
            return true;
        }
        Optional<Opportunity> chosen = chooseOpportunity("Choose a focus drive");
        if (!chosen.isPresent()) {
            return false;
        }
        focusDrive = chosen.get();
        return true;
    }

    // ======================================================================
    // Shared pickers
    // ======================================================================

    private Optional<Opportunity> chooseOpportunity(String label) {
        return chooseOpportunityOf(null, label);
    }

    private Optional<Opportunity> chooseOpportunityOf(String organization, String label) {
        List<Opportunity> visible = new ArrayList<>();
        for (Opportunity opportunity : store.getOpportunities()) {
            if (organization == null || opportunity.getOrganization().equalsIgnoreCase(organization)) {
                visible.add(opportunity);
            }
        }
        if (visible.isEmpty()) {
            System.out.println("  ! No postings available yet - ask industry to post one.");
            return Optional.empty();
        }
        io.sub(label + " - pick a posting");
        int index = 1;
        for (Opportunity opportunity : visible) {
            System.out.println("  " + (index++) + ") " + opportunity.describe());
        }
        int choice = io.readInt("Posting number (0 to cancel): ", 0, visible.size());
        if (choice == 0) {
            return Optional.empty();
        }
        return Optional.of(visible.get(choice - 1));
    }

    /** Convenience for Main: seeds demo data only when the data folder is empty. */
    public static void seedIfEmpty(DataStore store) {
        if (store.getStudents().isEmpty()) {
            SeedData.seed(store);
        }
    }
}
```

---

## 30. `src/main/java/com/skillbridge/test/SelfTest.java`

```java
package com.skillbridge.test;

import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.OpportunityType;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;
import com.skillbridge.repository.DataStore;
import com.skillbridge.service.AnalyticsService;
import com.skillbridge.service.AssessmentService;
import com.skillbridge.service.GapStatus;
import com.skillbridge.service.MatchResult;
import com.skillbridge.service.RecommendationService;
import com.skillbridge.service.SkillGap;
import com.skillbridge.service.SkillMatchEngine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Zero-dependency regression suite (no JUnit jar needed on a college lab PC).
 * Run with:  java -cp out com.skillbridge.test.SelfTest
 * Exit code 0 = all green, 1 = a check failed.
 */
public class SelfTest {

    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        matchEngineMath();
        gapBands();
        assessmentMapping();
        whatIfSimulation();
        rankingOrder();
        persistenceRoundTrip();
        analyticsTiers();

        System.out.println();
        System.out.println("Checks passed: " + passed + " | failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void matchEngineMath() {
        SkillMatchEngine engine = new SkillMatchEngine();
        Student student = new Student("T1", "Test", "CSE", 8.0, 2027);
        student.setSkillLevel("Java", 50);
        student.setSkillLevel("SQL", 100);

        Opportunity posting = posting(new Object[][]{{"Java", 100, 1.0}});
        check("half of one benchmark scores 50%", 50.0, engine.evaluate(student, posting).getScore());

        Opportunity easy = posting(new Object[][]{{"Java", 50, 1.0}});
        check("score is capped at 100 when student exceeds the benchmark", 100.0,
                engine.evaluate(student, easy).getScore());

        Opportunity two = posting(new Object[][]{{"Java", 100, 1.0}, {"SQL", 100, 3.0}});
        // (50*1 + 100*3) / (100*1 + 100*3) = 350/400 = 87.5
        check("weights change the outcome", 87.5, engine.evaluate(student, two).getScore());

        Opportunity gapOnly = posting(new Object[][]{{"Git", 100, 1.0}});
        check("unassessed skill counts as zero", 0.0, engine.evaluate(student, gapOnly).getScore());
    }

    private static void gapBands() {
        check("meeting the benchmark is Strong", GapStatus.STRONG,
                new SkillGap("Java", 60, 60, 1).status());
        check("20 points short is Moderate", GapStatus.MODERATE,
                new SkillGap("Java", 80, 60, 1).status());
        check("21 points short is Priority", GapStatus.PRIORITY,
                new SkillGap("Java", 81, 60, 1).status());
    }

    private static void assessmentMapping() {
        AssessmentService service = new AssessmentService();
        int[] answers = new int[service.getQuestions().size()];
        for (int i = 0; i < answers.length; i++) {
            answers[i] = 3;
        }
        Map<String, Integer> scores = service.score(answers);
        check("band 3 maps to 75", 75, scores.get(service.getQuestions().get(0).getSkillName()));
        check("every question produces one score", service.getQuestions().size(), scores.size());
    }

    private static void whatIfSimulation() {
        SkillMatchEngine engine = new SkillMatchEngine();
        RecommendationService recommender = new RecommendationService();
        Student student = new Student("T2", "Test", "IT", 7.5, 2027);
        student.setSkillLevel("Java", 40);
        Opportunity posting = posting(new Object[][]{{"Java", 80, 1.0}});
        double before = engine.evaluate(student, posting).getScore();
        double after = recommender.whatIf(student, posting, engine, "Java", 80);
        check("baseline is 50% against an 80-point benchmark", 50.0, before);
        check("what-if projects 100% after the course", 100.0, after);
        check("what-if never mutates the real profile", 40, student.skillLevel("Java"));
    }

    private static void rankingOrder() {
        SkillMatchEngine engine = new SkillMatchEngine();
        Student strong = new Student("T3", "Strong", "CSE", 9.0, 2027);
        strong.setSkillLevel("Java", 90);
        Student weak = new Student("T4", "Weak", "CSE", 7.0, 2027);
        weak.setSkillLevel("Java", 30);
        List<Student> students = new ArrayList<>();
        students.add(weak);
        students.add(strong);
        Opportunity posting = posting(new Object[][]{{"Java", 80, 1.0}});
        List<com.skillbridge.service.ScoredCandidate> ranked = engine.rank(students, posting);
        check("best candidate is ranked first", "T3",
                ranked.get(0).getStudent().getRollNo());
        check("fully qualified is detected", true, ranked.get(0).getMatch().isFullyQualified());
    }

    private static void persistenceRoundTrip() throws Exception {
        Path tempDir = Files.createTempDirectory("skillbridge-test");
        DataStore store = new DataStore(tempDir);
        Student student = new Student("T5", "Roundtrip", "AIML", 8.2, 2027);
        student.setSkillLevel("Python", 85);
        student.setSkillLevel("Data Cleaning", 60);
        student.addCertification("Kaggle Intro to ML");
        store.addStudent(student);
        Opportunity posting = posting(new Object[][]{{"Python", 70, 1.5}, {"SQL", 60, 1.0}});
        store.addOpportunity(posting);
        Application application = store.createApplication("T5", posting.getId(), 73.3);
        application.setStatus(ApplicationStatus.SHORTLISTED);
        store.save();

        DataStore reloaded = new DataStore(tempDir);
        reloaded.load();
        Student loaded = reloaded.findStudent("T5").orElseThrow(IllegalStateException::new);
        check("skills survive save/load", 85, loaded.skillLevel("Python"));
        check("certifications survive save/load", 1, loaded.getCertifications().size());
        check("requirements survive save/load", 2,
                reloaded.findOpportunity(posting.getId()).orElseThrow(IllegalStateException::new)
                        .getRequirements().size());
        check("application status survives save/load", ApplicationStatus.SHORTLISTED,
                reloaded.getApplications().get(0).getStatus());
        check("application date survives save/load", LocalDate.now(),
                reloaded.getApplications().get(0).getAppliedOn());
    }

    private static void analyticsTiers() {
        check("80 is Ready", "Ready", AnalyticsService.readinessTier(80));
        check("79.9 is Almost Ready", "Almost Ready", AnalyticsService.readinessTier(79.9));
        check("below 60 needs work", "Needs Work", AnalyticsService.readinessTier(59.9));
        MatchResult empty = new MatchResult(0, new ArrayList<>());
        check("empty match is explained, not crashed", "no skill requirements posted",
                empty.oneLineReason());
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static Opportunity posting(Object[][] rows) {
        List<SkillRequirement> requirements = new ArrayList<>();
        for (Object[] row : rows) {
            requirements.add(new SkillRequirement((String) row[0], (Integer) row[1], (Double) row[2]));
        }
        return new Opportunity("T-OPP", OpportunityType.INTERNSHIP, "TestCorp", "Test Role",
                "Remote", 10000, requirements);
    }

    private static void check(String label, Object expected, Object actual) {
        boolean ok = expected == null ? actual == null : expected.equals(actual);
        if (ok) {
            passed++;
            System.out.println("  PASS  " + label);
        } else {
            failed++;
            System.out.println("  FAIL  " + label + "  expected=" + expected + " actual=" + actual);
        }
    }
}
```

---

## 31. `run.sh`

```bash
#!/usr/bin/env bash
# macOS / Linux: compile everything (console app + API) and start the console UI
set -e
cd "$(dirname "$0")"
mkdir -p out
find src -name "*.java" > sources.txt
javac -cp "lib/*" -d out @sources.txt
echo "Build OK -> out/  (mongodb driver jars from lib/)"
java -cp "out:lib/*" com.skillbridge.Main "$@"
```

---

## 32. `run.bat`

```bat
@echo off
REM Windows: compile everything (console app + API) and start the console UI
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -cp "lib/*" -d out @sources.txt
if errorlevel 1 goto :fail
echo Build OK -^> out\  (mongodb driver jars from lib\)
java -cp "out;lib/*" com.skillbridge.Main %*
goto :eof
:fail
echo Build failed. Check that the JDK is installed and javac is on PATH.
```

---

## 33. `test.sh`

```bash
#!/usr/bin/env bash
# macOS / Linux: compile and run the self-test suite
set -e
cd "$(dirname "$0")"
mkdir -p out
find src -name "*.java" > sources.txt
javac -cp "lib/*" -d out @sources.txt
java -cp "out:lib/*" com.skillbridge.test.SelfTest
```

---

## 34. `test.bat`

```bat
@echo off
REM Windows: compile and run the self-test suite
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -cp "lib/*" -d out @sources.txt
if errorlevel 1 goto :fail
java -cp "out;lib/*" com.skillbridge.test.SelfTest
goto :eof
:fail
echo Build failed. Check that the JDK is installed and javac is on PATH.
```

---

## 35. `run-web.sh`

```bash
#!/usr/bin/env bash
# macOS / Linux: build nothing, just start the REST API + web UI on :8080
# (run ./run.sh --reset once first if you have never compiled)
set -e
cd "$(dirname "$0")"
if [ ! -d out/com/skillbridge ]; then
  echo "First build the classes:  ./run.sh  (or: javac -cp \"lib/*\" -d out @sources.txt)"
  exit 1
fi
java -cp "out:lib/*" com.skillbridge.web.ApiServer "${1:-8080}" "${2:-}"
```

---

## 36. `run-web.bat`

```bat
@echo off
REM Windows: start the REST API + web UI on port 8080
cd /d "%~dp0"
if not exist out\com\skillbridge (
  echo First build the classes: run.bat  ^(or: javac -cp "lib/*" -d out @sources.txt^)
  exit /b 1
)
set PORT=%1
if "%PORT%"=="" set PORT=8080
if not exist web\dist (
  echo web\dist not found - building the front-end...
  pushd web
  call npm install
  call npm run build
  popd
)
java -cp "out;lib/*" com.skillbridge.web.ApiServer %PORT%
```
