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
