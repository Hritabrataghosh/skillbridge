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
