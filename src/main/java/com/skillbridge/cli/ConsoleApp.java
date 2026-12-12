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
