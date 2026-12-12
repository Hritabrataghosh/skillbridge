package com.skillbridge.web;

import com.skillbridge.auth.AuditEntry;
import com.skillbridge.auth.AuditLog;
import com.skillbridge.auth.AuditLogs;
import com.skillbridge.auth.AuthService;
import com.skillbridge.auth.Role;
import com.skillbridge.auth.UserStore;
import com.skillbridge.auth.UserStoreFactory;
import com.skillbridge.model.Application;
import com.skillbridge.model.ApplicationStatus;
import com.skillbridge.model.Opportunity;
import com.skillbridge.model.OpportunityType;
import com.skillbridge.model.SkillRequirement;
import com.skillbridge.model.Student;
import com.skillbridge.repository.DataStore;
import com.skillbridge.repository.DataSync;
import com.skillbridge.repository.DataSyncs;
import com.skillbridge.repository.SkillCatalog;
import com.skillbridge.service.AnalyticsService;
import com.skillbridge.service.GapStatus;
import com.skillbridge.service.MatchResult;
import com.skillbridge.service.RecommendationService;
import com.skillbridge.service.ReportService;
import com.skillbridge.service.ScoredCandidate;
import com.skillbridge.service.SeedData;
import com.skillbridge.service.SkillGap;
import com.skillbridge.service.SkillMatchEngine;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

/**
 * REST API + static file server for the React front-end, using only the JDK's
 * built-in {@code com.sun.net.httpserver}. No Spring, no Maven, no internet:
 * {@code javac} compiles it and {@code java} serves it on port 8080.
 *
 * <p>The Java core (matching engine, analytics, reports) is reused untouched -
 * the browser only ever sees JSON, so the same business rules drive both the
 * console app and the web app.</p>
 */
public class ApiServer {

    private final DataStore store;
    private final Path root;
    private final Path dist;
    private final Path reportsDir;
    private final SkillMatchEngine engine = new SkillMatchEngine();
    private final AnalyticsService analytics = new AnalyticsService();
    private final RecommendationService recommender = new RecommendationService();
    private final AssessmentBank assessments = new AssessmentBank();
    private final ReportService reports = new ReportService();
    private final AuthService auth;

    public ApiServer(DataStore store, Path root, AuthService auth) {
        this.store = store;
        this.root = root;
        this.auth = auth;
        this.dist = root.resolve("web").resolve("dist");
        this.reportsDir = root.resolve("reports");
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path root = Paths.get(".").toAbsolutePath().normalize();
        DataStore store = new DataStore(root.resolve("data"));
        DataSync mirror = DataSyncs.create(root.resolve("data"));
        store.attachSync(mirror);
        boolean reset = args.length > 1 && "--reset".equalsIgnoreCase(args[1]);
        if (!reset) {
            try {
                store.load();
            } catch (IOException exception) {
                System.out.println("(no saved data yet: " + exception.getMessage() + ")");
            }
        }
        if (store.getStudents().isEmpty()) {
            SeedData.seed(store);
            store.save();
            System.out.println("(demo dataset seeded)");
        }
        UserStore userStore = UserStoreFactory.create(root.resolve("data"));
        AuditLog auditLog = AuditLogs.create(root.resolve("data"));
        AuthService auth = new AuthService(userStore, auditLog);
        List<String> demo = auth.seedDemoAccounts();
        if (!demo.isEmpty()) {
            System.out.println();
            System.out.println("  Demo logins created   (email  /  password)");
            for (String credential : demo) {
                System.out.println("    " + credential);
            }
        }
        new ApiServer(store, root, auth).start(port);
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/api/", this::handleApi);
        server.createContext("/reports/", this::handleReports);
        server.createContext("/", this::handleStatic);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println();
        System.out.println("  SkillBridge API + web UI");
        System.out.println("  ------------------------------------------------------");
        System.out.println("  http://localhost:" + port);
        System.out.println("  students: " + store.getStudents().size()
                + " | postings: " + store.getOpportunities().size()
                + " | applications: " + store.getApplications().size());
        System.out.println("  auth            : " + auth.storeDescription());
        System.out.println("  data mirror     : " + store.syncDescription());
        System.out.println("  audit trail     : " + auth.auditDescription());
        System.out.println("  front-end bundle: " + (Files.isDirectory(dist)
                ? "web/dist found" : "web/dist MISSING - run: cd web && npm install && npm run build"));
        System.out.println("  stop with Ctrl+C");
        System.out.println();
    }

    // ======================================================================
    // API routing
    // ======================================================================

    private synchronized void handleApi(HttpExchange exchange) throws IOException {
        addCors(exchange);
        String method = exchange.getRequestMethod();
        if ("OPTIONS".equalsIgnoreCase(method)) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }
        String path = exchange.getRequestURI().getPath();
        String tail = path.length() > 5 ? path.substring(5) : "";
        String[] parts = tail.split("/");
        try {
            if (parts.length == 0 || parts[0].isEmpty()) {
                sendJson(exchange, 200, Json.obj().put("name", "SkillBridge API").put("status", "ok").done());
                return;
            }
            if ("health".equals(parts[0])) {
                sendJson(exchange, 200, Json.obj().put("status", "ok")
                        .put("students", store.getStudents().size())
                        .put("postings", store.getOpportunities().size())
                        .put("auth", auth.storeDescription())
                        .put("data", store.syncDescription()).done());
                return;
            }
            if ("auth".equals(parts[0])) {
                handleAuth(exchange, method, parts);
                return;
            }

            AuthService.Session session = currentSession(exchange);
            if (session == null) {
                sendError(exchange, 401, "Sign in required. POST /api/auth/login first.");
                return;
            }

            switch (parts[0]) {
                case "students":
                    if (parts.length == 1) {
                        if (deny(exchange, session, Role.OFFICER)) {
                            return;
                        }
                    } else if (!ownsStudent(session, parts[1])) {
                        sendError(exchange, 403, "You can only open your own student profile.");
                        return;
                    }
                    if (parts.length > 2 && isStudentOnlyAction(parts[2]) && session.getRole() != Role.STUDENT) {
                        sendError(exchange, 403, "Only a student can run that action.");
                        return;
                    }
                    handleStudents(exchange, method, parts);
                    return;
                case "opportunities":
                    if (parts.length == 1 && "POST".equalsIgnoreCase(method)
                            && deny(exchange, session, Role.RECRUITER)) {
                        return;
                    }
                    if (parts.length > 2 && deny(exchange, session, Role.RECRUITER, Role.OFFICER)) {
                        return;
                    }
                    handleOpportunities(exchange, method, parts, session);
                    return;
                case "applications":
                    if (deny(exchange, session, Role.RECRUITER, Role.OFFICER)) {
                        return;
                    }
                    handleApplications(exchange, method, parts, session);
                    return;
                case "analytics":
                    if (deny(exchange, session, Role.OFFICER)) {
                        return;
                    }
                    handleAnalytics(exchange, parts);
                    return;
                case "assessments":
                    handleAssessments(exchange);
                    return;
                case "reports":
                    if (deny(exchange, session, Role.OFFICER)) {
                        return;
                    }
                    handleReportExport(exchange);
                    return;
                default:
                    sendError(exchange, 404, "Unknown endpoint: " + path);
            }
        } catch (IllegalArgumentException exception) {
            sendError(exchange, 400, exception.getMessage());
        } catch (RuntimeException exception) {
            sendError(exchange, 500, exception.getClass().getSimpleName() + ": " + exception.getMessage());
        }
    }

    // ======================================================================
    // Authentication
    // ======================================================================

    /** Best-effort caller IP (honours a proxy header when one is present). */
    private String clientIp(HttpExchange exchange) {
        String forwarded = exchange.getRequestHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            int comma = forwarded.indexOf(',');
            return (comma < 0 ? forwarded : forwarded.substring(0, comma)).trim();
        }
        return exchange.getRemoteAddress() == null
                ? "-" : exchange.getRemoteAddress().getAddress().getHostAddress();
    }

    private String userAgent(HttpExchange exchange) {
        String agent = exchange.getRequestHeaders().getFirst("User-Agent");
        if (agent == null) {
            return "-";
        }
        return agent.length() > 120 ? agent.substring(0, 120) : agent;
    }

    private double queryNumber(HttpExchange exchange, String key, double fallback) {
        try {
            String value = queryParam(exchange, key);
            return value == null || value.trim().isEmpty() ? fallback : Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private AuthService.Session currentSession(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return auth.resolve(header.substring(7).trim());
        }
        return auth.resolve(queryParam(exchange, "token"));
    }

    private void handleAuth(HttpExchange exchange, String method, String[] parts) throws IOException {
        String action = parts.length > 1 ? parts[1] : "";
        boolean post = "POST".equalsIgnoreCase(method);

        if ("login".equals(action) && post) {
            Map<String, Object> body = Json.parseObject(readBody(exchange));
            AuthService.Session session = auth.login(Json.string(body, "email", ""),
                    Json.string(body, "password", ""), clientIp(exchange), userAgent(exchange));
            sendJson(exchange, 200, sessionJson(session).put("ok", true).done());
            return;
        }
        if ("register".equals(action) && post) {
            Map<String, Object> body = Json.parseObject(readBody(exchange));
            Role role = Role.fromString(Json.string(body, "role", "STUDENT"));
            AuthService.Session session = auth.register(
                    Json.string(body, "name", ""),
                    Json.string(body, "email", ""),
                    Json.string(body, "rollNo", ""),
                    role,
                    Json.string(body, "organization", ""), clientIp(exchange), userAgent(exchange));
            boolean createdProfile = false;
            if (role == Role.STUDENT && !store.findStudent(session.getRollNo()).isPresent()) {
                Student student = new Student(session.getRollNo(), session.getName(),
                        Json.string(body, "branch", "CSE"),
                        Math.max(0, Json.number(body, "cgpa", 7.0)), 2027);
                store.addStudent(student);
                store.save();
                createdProfile = true;
            }
            sendJson(exchange, 200, sessionJson(session).put("ok", true)
                    .put("createdStudentProfile", createdProfile).done());
            return;
        }
        if ("me".equals(action)) {
            AuthService.Session session = currentSession(exchange);
            if (session == null) {
                sendError(exchange, 401, "Not signed in.");
                return;
            }
            sendJson(exchange, 200, sessionJson(session).put("ok", true).done());
            return;
        }
        if ("logout".equals(action) && post) {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
                auth.logout(header.substring(7).trim(), clientIp(exchange), userAgent(exchange));
            }
            sendJson(exchange, 200, Json.obj().put("ok", true).done());
            return;
        }
        if ("activity".equals(action)) {
            AuthService.Session session = currentSession(exchange);
            if (session == null) {
                sendError(exchange, 401, "Not signed in.");
                return;
            }
            if (deny(exchange, session, Role.OFFICER)) {
                return;
            }
            int limit = Math.max(1, Math.min(200, (int) queryNumber(exchange, "limit", 40)));
            Json.Arr entries = Json.arr();
            AuditLog log = auth.auditLog();
            if (log != null) {
                for (AuditEntry entry : log.recent(limit)) {
                    entries.add(Json.obj()
                            .put("event", entry.getEvent())
                            .put("email", entry.getEmail())
                            .put("role", entry.getRole())
                            .put("detail", entry.getDetail())
                            .put("ip", entry.getIp())
                            .put("at", entry.getAt())
                            .done());
                }
            }
            sendJson(exchange, 200, Json.obj().put("ok", true)
                    .put("store", auth.auditDescription())
                    .put("entries", entries).done());
            return;
        }
        if ("users".equals(action)) {
            AuthService.Session session = currentSession(exchange);
            if (session == null) {
                sendError(exchange, 401, "Not signed in.");
                return;
            }
            if (deny(exchange, session, Role.OFFICER)) {
                return;
            }
            Json.Arr users = Json.arr();
            for (com.skillbridge.auth.UserAccount account : auth.accounts()) {
                users.add(Json.obj()
                        .put("email", account.getEmail())
                        .put("name", account.getName())
                        .put("rollNo", account.getRollNo())
                        .put("role", account.getRole().label())
                        .put("roleCode", account.getRole().name())
                        .put("organization", account.getOrganization())
                        .put("createdAt", account.getCreatedAt() == null ? null
                                : account.getCreatedAt().toString())
                        .put("lastLoginAt", account.getLastLoginAt() == null ? null
                                : account.getLastLoginAt().toString())
                        .done());
            }
            sendJson(exchange, 200, Json.obj().put("ok", true)
                    .put("store", auth.storeDescription())
                    .put("users", users).done());
            return;
        }
        sendError(exchange, 404, "Unknown auth action: /api/auth/" + action);
    }

    private Json.Obj sessionJson(AuthService.Session session) {
        return Json.obj()
                .put("token", session.getToken())
                .put("email", session.getEmail())
                .put("name", session.getName())
                .put("rollNo", session.getRollNo())
                .put("role", session.getRole().label())
                .put("roleCode", session.getRole().name())
                .put("organization", session.getOrganization())
                .putRaw("expiresAt", String.valueOf(session.getExpiresAt()));
    }

    /** Sends a 403 and returns true when the session's role is not allowed. */
    private boolean deny(HttpExchange exchange, AuthService.Session session, Role... allowed) throws IOException {
        for (Role role : allowed) {
            if (session.getRole() == role) {
                return false;
            }
        }
        sendError(exchange, 403, "Your role (" + session.getRole().label()
                + ") cannot access this resource.");
        return true;
    }

    private boolean ownsStudent(AuthService.Session session, String roll) {
        return session.getRole() == Role.OFFICER
                || (session.getRole() == Role.STUDENT && session.getRollNo().equalsIgnoreCase(roll));
    }

    private boolean isStudentOnlyAction(String action) {
        return "apply".equals(action) || "whatif".equals(action) || "assessment".equals(action);
    }

    private void handleStudents(HttpExchange exchange, String method, String[] parts) throws IOException {
        if (parts.length == 1) {
            Json.Arr array = Json.arr();
            for (Student student : store.getStudents()) {
                array.add(studentJson(student, true));
            }
            sendJson(exchange, 200, Json.obj().put("students", array)
                    .put("opportunities", opportunitiesArr()).done());
            return;
        }
        String roll = parts[1];
        Optional<Student> found = store.findStudent(roll);
        if (!found.isPresent()) {
            sendError(exchange, 404, "No student with roll number " + roll);
            return;
        }
        Student student = found.get();

        if (parts.length == 2) {
            sendJson(exchange, 200, studentJson(student, false).done());
            return;
        }
        String action = parts[2];
        if ("matches".equals(action)) {
            Json.Arr arr = Json.arr();
            for (Opportunity opportunity : store.getOpportunities()) {
                arr.add(matchJson(student, opportunity, false));
            }
            sendJson(exchange, 200, Json.obj().put("matches", arr)
                    .put("student", studentJson(student, false)).done());
            return;
        }
        if ("match".equals(action) && parts.length > 3) {
            Optional<Opportunity> opportunity = store.findOpportunity(parts[3]);
            if (!opportunity.isPresent()) {
                sendError(exchange, 404, "No posting " + parts[3]);
                return;
            }
            sendJson(exchange, 200, matchJson(student, opportunity.get(), true).done());
            return;
        }
        if ("applications".equals(action)) {
            sendJson(exchange, 200, Json.obj().put("applications", applicationsArr(student)).done());
            return;
        }
        if ("assessment".equals(action) && "POST".equalsIgnoreCase(method)) {
            submitAssessment(exchange, student);
            return;
        }
        if ("whatif".equals(action) && "POST".equalsIgnoreCase(method)) {
            Map<String, Object> body = Json.parseObject(readBody(exchange));
            Optional<Opportunity> opportunity = store.findOpportunity(
                    Json.string(body, "opportunityId", ""));
            if (!opportunity.isPresent()) {
                sendError(exchange, 400, "opportunityId is required");
                return;
            }
            String skill = Json.string(body, "skill", "");
            if (skill.isEmpty()) {
                sendError(exchange, 400, "skill is required");
                return;
            }
            int level = (int) Json.number(body, "level", 0);
            double before = engine.evaluate(student, opportunity.get()).getScore();
            double after = recommender.whatIf(student, opportunity.get(), engine, skill, level);
            sendJson(exchange, 200, Json.obj().put("before", before).put("after", after)
                    .put("delta", SkillMatchEngine.round(after - before)).done());
            return;
        }
        if ("apply".equals(action) && "POST".equalsIgnoreCase(method)) {
            Map<String, Object> body = Json.parseObject(readBody(exchange));
            Optional<Opportunity> opportunity = store.findOpportunity(
                    Json.string(body, "opportunityId", ""));
            if (!opportunity.isPresent()) {
                sendError(exchange, 400, "opportunityId is required");
                return;
            }
            if (!opportunity.get().isOpen()) {
                sendError(exchange, 409, "This posting is closed.");
                return;
            }
            if (store.hasAlreadyApplied(student.getRollNo(), opportunity.get().getId())) {
                sendError(exchange, 409, "You have already applied to " + opportunity.get().getId() + ".");
                return;
            }
            double score = engine.evaluate(student, opportunity.get()).getScore();
            Application application = store.createApplication(student.getRollNo(),
                    opportunity.get().getId(), score);
            store.save();
            sendJson(exchange, 200, Json.obj().put("ok", true)
                    .put("application", applicationJson(application)).done());
            return;
        }
        sendError(exchange, 404, "Unknown student action: " + action);
    }

    private void submitAssessment(HttpExchange exchange, Student student) throws IOException {
        Map<String, Object> body = Json.parseObject(readBody(exchange));
        AssessmentBank.QuestionSet set = assessments.byId(Json.string(body, "setId", ""));
        if (set == null) {
            sendError(exchange, 400, "Unknown assessment set.");
            return;
        }
        Map<String, Integer> answers = new LinkedHashMap<>();
        for (Object raw : Json.list(body, "answers")) {
            if (!(raw instanceof Map)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> entry = (Map<String, Object>) raw;
            answers.put(Json.string(entry, "questionId", ""), (int) Json.number(entry, "band", 0));
        }
        Map<String, Integer> scored = assessments.score(set, answers);
        if (scored.isEmpty()) {
            sendError(exchange, 400, "No answers received.");
            return;
        }
        Json.Arr changes = Json.arr();
        for (Map.Entry<String, Integer> entry : scored.entrySet()) {
            int before = student.skillLevel(entry.getKey());
            student.setSkillLevel(entry.getKey(), entry.getValue());
            changes.add(Json.obj().put("name", entry.getKey())
                    .put("before", before).put("after", entry.getValue())
                    .put("category", SkillCatalog.resolve(entry.getKey()).getCategory().label()));
        }
        store.save();
        sendJson(exchange, 200, Json.obj().put("ok", true)
                .put("set", Json.obj().put("id", set.getId()).put("title", set.getTitle()))
                .put("changes", changes)
                .put("avgSkill", SkillMatchEngine.round(student.averageSkillLevel()))
                .put("employability", engine.employabilityIndex(student, store.getOpportunities()))
                .put("student", studentJson(student, false)).done());
    }

    private void handleOpportunities(HttpExchange exchange, String method, String[] parts,
                                     AuthService.Session session) throws IOException {
        if (parts.length == 1 && "POST".equalsIgnoreCase(method)) {
            Map<String, Object> body = Json.parseObject(readBody(exchange));
            // a recruiter can only post on behalf of their own registered company
            String organization = session.getOrganization() != null && !session.getOrganization().isEmpty()
                    ? session.getOrganization()
                    : Json.string(body, "organization", "").trim();
            String title = Json.string(body, "title", "").trim();
            if (organization.isEmpty() || title.isEmpty()) {
                sendError(exchange, 400, "organization and title are required.");
                return;
            }
            List<SkillRequirement> requirements = new ArrayList<>();
            for (Object raw : Json.list(body, "requirements")) {
                if (!(raw instanceof Map)) {
                    continue;
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> entry = (Map<String, Object>) raw;
                String skill = Json.string(entry, "skill", "").trim();
                if (skill.isEmpty()) {
                    continue;
                }
                requirements.add(new SkillRequirement(SkillCatalog.resolve(skill).getName(),
                        (int) Json.number(entry, "level", 60),
                        Math.max(0.1, Json.number(entry, "weight", 1.0))));
            }
            if (requirements.isEmpty()) {
                sendError(exchange, 400, "At least one skill requirement is needed.");
                return;
            }
            OpportunityType type;
            try {
                type = OpportunityType.fromString(Json.string(body, "type", "INTERNSHIP"));
            } catch (IllegalArgumentException exception) {
                type = OpportunityType.INTERNSHIP;
            }
            Opportunity opportunity = new Opportunity(store.newOpportunityId(), type, organization,
                    title, Json.string(body, "location", "Not specified"),
                    (int) Json.number(body, "stipend", 0), requirements);
            store.addOpportunity(opportunity);
            store.save();
            Json.Arr top = Json.arr();
            for (ScoredCandidate candidate : engine.rank(store.getStudents(), opportunity).subList(0,
                    Math.min(3, store.getStudents().size()))) {
                top.add(Json.obj().put("roll", candidate.getStudent().getRollNo())
                        .put("name", candidate.getStudent().getName())
                        .put("score", candidate.getScore())
                        .put("reason", candidate.getMatch().oneLineReason()));
            }
            sendJson(exchange, 200, Json.obj().put("ok", true)
                    .put("opportunity", opportunityJson(opportunity)).put("topMatches", top).done());
            return;
        }
        if (parts.length == 1) {
            sendJson(exchange, 200, Json.obj().put("opportunities", opportunitiesArr()).done());
            return;
        }
        Optional<Opportunity> found = store.findOpportunity(parts[1]);
        if (!found.isPresent()) {
            sendError(exchange, 404, "No posting " + parts[1]);
            return;
        }
        Opportunity opportunity = found.get();
        if (session.getRole() == Role.RECRUITER && (session.getOrganization() == null
                || !opportunity.getOrganization().equalsIgnoreCase(session.getOrganization()))) {
            sendError(exchange, 403, "That posting belongs to another company.");
            return;
        }
        if (parts.length == 2) {
            sendJson(exchange, 200, opportunityJson(opportunity).done());
            return;
        }
        if ("shortlist".equals(parts[2])) {
            Json.Arr candidates = Json.arr();
            int qualified = 0;
            for (ScoredCandidate candidate : engine.rank(store.getStudents(), opportunity)) {
                if (candidate.getMatch().isFullyQualified()) {
                    qualified++;
                }
                candidates.add(Json.obj()
                        .put("roll", candidate.getStudent().getRollNo())
                        .put("name", candidate.getStudent().getName())
                        .put("branch", candidate.getStudent().getBranch())
                        .put("cgpa", candidate.getStudent().getCgpa())
                        .put("score", candidate.getScore())
                        .put("tier", AnalyticsService.readinessTier(candidate.getScore()))
                        .put("reason", candidate.getMatch().oneLineReason())
                        .put("gaps", gapsArr(candidate.getMatch())));
            }
            sendJson(exchange, 200, Json.obj().put("opportunity", opportunityJson(opportunity))
                    .put("candidates", candidates).put("qualified", qualified)
                    .put("total", store.getStudents().size()).done());
            return;
        }
        if ("applications".equals(parts[2])) {
            Json.Arr arr = Json.arr();
            for (Application application : store.applicationsFor(opportunity.getId())) {
                arr.add(applicationJson(application));
            }
            sendJson(exchange, 200, Json.obj().put("applications", arr).done());
            return;
        }
        sendError(exchange, 404, "Unknown opportunity action.");
    }

    private void handleApplications(HttpExchange exchange, String method, String[] parts,
                                    AuthService.Session session) throws IOException {
        if (parts.length < 2) {
            sendError(exchange, 400, "Application id required.");
            return;
        }
        int id;
        try {
            id = Integer.parseInt(parts[1]);
        } catch (NumberFormatException exception) {
            sendError(exchange, 400, "Application id must be a number.");
            return;
        }
        Optional<Application> found = store.findApplication(id);
        if (!found.isPresent()) {
            sendError(exchange, 404, "No application #" + id);
            return;
        }
        if (parts.length > 2 && "stage".equals(parts[2]) && "POST".equalsIgnoreCase(method)) {
            if (session.getRole() == Role.RECRUITER) {
                Optional<Opportunity> posting = store.findOpportunity(found.get().getOpportunityId());
                if (!posting.isPresent() || session.getOrganization() == null
                        || !posting.get().getOrganization().equalsIgnoreCase(session.getOrganization())) {
                    sendError(exchange, 403, "That application belongs to another company.");
                    return;
                }
            }
            Map<String, Object> body = Json.parseObject(readBody(exchange));
            String raw = Json.string(body, "status", "");
            ApplicationStatus status;
            if ("NEXT".equalsIgnoreCase(raw)) {
                status = found.get().getStatus().next();
                if (status == null) {
                    sendError(exchange, 409, "Already at the final stage.");
                    return;
                }
            } else {
                try {
                    status = ApplicationStatus.fromString(raw);
                } catch (IllegalArgumentException exception) {
                    sendError(exchange, 400, "Unknown status: " + raw);
                    return;
                }
            }
            found.get().setStatus(status);
            store.save();
            sendJson(exchange, 200, Json.obj().put("ok", true)
                    .put("application", applicationJson(found.get())).done());
            return;
        }
        sendError(exchange, 404, "Unknown application action.");
    }

    private void handleAnalytics(HttpExchange exchange, String[] parts) throws IOException {
        if (parts.length < 2 || !"overview".equals(parts[1])) {
            sendError(exchange, 404, "Try /api/analytics/overview?drive=OPP-001");
            return;
        }
        Opportunity drive = resolveDrive(queryParam(exchange, "drive"));
        if (drive == null) {
            sendError(exchange, 404, "No postings to analyse yet.");
            return;
        }
        List<Student> students = store.getStudents();
        Map<String, Double> readiness = analytics.readinessScores(students, drive, engine);
        double total = 0;
        for (double score : readiness.values()) {
            total += score;
        }
        double cohortAverage = readiness.isEmpty() ? 0
                : SkillMatchEngine.round(total / readiness.size());

        Json.Arr branches = Json.arr();
        for (AnalyticsService.BranchStat stat : analytics.branchStats(students, drive, engine)) {
            branches.add(Json.obj().put("branch", stat.getBranch())
                    .put("students", stat.getStudentCount())
                    .put("avgCgpa", stat.getAverageCgpa())
                    .put("avgReadiness", stat.getAverageReadiness())
                    .put("ready", stat.getReadyCount()));
        }
        Json.Arr shortages = Json.arr();
        for (AnalyticsService.SkillShortage shortage : analytics.shortages(students, drive, engine)) {
            shortages.add(Json.obj().put("skill", shortage.getSkillName())
                    .put("avgDeficit", shortage.getAverageDeficit())
                    .put("affected", shortage.getAffectedStudents()));
        }
        Json.Arr funnel = Json.arr();
        for (Map.Entry<ApplicationStatus, Integer> entry
                : analytics.funnel(store.getApplications()).entrySet()) {
            funnel.add(Json.obj().put("stage", entry.getKey().label())
                    .put("code", entry.getKey().name()).put("count", entry.getValue()));
        }
        Json.Arr roster = Json.arr();
        for (Map.Entry<String, Double> entry : readiness.entrySet()) {
            Student student = store.findStudent(entry.getKey()).orElse(null);
            if (student == null) {
                continue;
            }
            roster.add(Json.obj().put("roll", student.getRollNo()).put("name", student.getName())
                    .put("branch", student.getBranch()).put("cgpa", student.getCgpa())
                    .put("score", entry.getValue())
                    .put("tier", AnalyticsService.readinessTier(entry.getValue())));
        }
        Json.Arr top = Json.arr();
        List<ScoredCandidate> ranked = engine.rank(students, drive);
        for (int i = 0; i < Math.min(5, ranked.size()); i++) {
            ScoredCandidate candidate = ranked.get(i);
            top.add(Json.obj().put("roll", candidate.getStudent().getRollNo())
                    .put("name", candidate.getStudent().getName())
                    .put("branch", candidate.getStudent().getBranch())
                    .put("cgpa", candidate.getStudent().getCgpa())
                    .put("score", candidate.getScore())
                    .put("tier", AnalyticsService.readinessTier(candidate.getScore()))
                    .put("reason", candidate.getMatch().oneLineReason()));
        }
        Json.Arr drives = Json.arr();
        for (Opportunity opportunity : store.getOpportunities()) {
            drives.add(Json.obj().put("id", opportunity.getId())
                    .put("title", opportunity.getTitle())
                    .put("organization", opportunity.getOrganization()));
        }
        Json.Obj tiers = Json.obj()
                .put("Ready", analytics.tierDistribution(students, drive, engine).get("Ready"))
                .put("Almost Ready", analytics.tierDistribution(students, drive, engine).get("Almost Ready"))
                .put("Needs Work", analytics.tierDistribution(students, drive, engine).get("Needs Work"));

        sendJson(exchange, 200, Json.obj()
                .put("drive", Json.obj().put("id", drive.getId()).put("title", drive.getTitle())
                        .put("organization", drive.getOrganization()))
                .put("drives", drives)
                .put("totals", Json.obj()
                        .put("students", students.size())
                        .put("postings", store.getOpportunities().size())
                        .put("openPostings", countOpen())
                        .put("applications", store.getApplications().size()))
                .put("cohortAverage", cohortAverage)
                .put("branches", branches)
                .put("tiers", tiers)
                .put("shortages", shortages)
                .put("funnel", funnel)
                .put("conversion", analytics.conversionRate(store.getApplications()))
                .put("topStudents", top)
                .put("roster", roster)
                .done());
    }

    private void handleAssessments(HttpExchange exchange) throws IOException {
        Json.Arr sets = Json.arr();
        for (AssessmentBank.QuestionSet set : assessments.getSets()) {
            Json.Arr questions = Json.arr();
            for (AssessmentBank.Question question : set.getQuestions()) {
                questions.add(Json.obj().put("id", question.getId())
                        .put("skill", question.getSkill()).put("prompt", question.getPrompt()));
            }
            sets.add(Json.obj().put("id", set.getId()).put("title", set.getTitle())
                    .put("blurb", set.getBlurb()).put("icon", set.getIcon())
                    .put("questions", questions));
        }
        sendJson(exchange, 200, Json.obj().put("sets", sets).put("bands",
                Json.arr().addStrings(java.util.Arrays.asList(
                        "Never used it", "Only in class / tutorials", "Small practice programs",
                        "Built and debugged a project alone", "Internship / production experience")))
                .done());
    }

    private void handleReportExport(HttpExchange exchange) throws IOException {
        Opportunity drive = resolveDrive(queryParam(exchange, "drive"));
        if (drive == null) {
            sendError(exchange, 404, "No postings to report on yet.");
            return;
        }
        String type = queryParam(exchange, "type");
        Path file = "html".equalsIgnoreCase(type)
                ? reports.exportHtml(reportsDir, store, drive)
                : reports.exportCsv(reportsDir, store, drive);
        sendJson(exchange, 200, Json.obj().put("ok", true)
                .put("file", file.getFileName().toString())
                .put("url", "/reports/" + file.getFileName()).done());
    }

    // ======================================================================
    // Static file serving (web/dist + generated reports)
    // ======================================================================

    private void handleReports(HttpExchange exchange) throws IOException {
        addCors(exchange);
        String path = exchange.getRequestURI().getPath().substring("/reports/".length());
        serveFile(exchange, reportsDir.resolve(path), null);
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if ("/".equals(path)) {
            path = "/index.html";
        }
        Path candidate = dist.resolve(path.substring(1)).normalize();
        if (!candidate.startsWith(dist)) {
            sendError(exchange, 403, "Forbidden");
            return;
        }
        if (!Files.isRegularFile(candidate)) {
            Path index = dist.resolve("index.html");
            if (Files.isRegularFile(index)) {
                serveFile(exchange, index, "text/html; charset=utf-8");
            } else {
                sendHtml(exchange, 503, missingBundlePage());
            }
            return;
        }
        serveFile(exchange, candidate, null);
    }

    private void serveFile(HttpExchange exchange, Path file, String forcedType) throws IOException {
        if (!Files.isRegularFile(file)) {
            sendError(exchange, 404, "Not found: " + file.getFileName());
            return;
        }
        byte[] bytes = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type",
                forcedType != null ? forcedType : mimeType(file.toString()));
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private String missingBundlePage() {
        return "<!DOCTYPE html><html><head><meta charset='utf-8'><title>SkillBridge API</title></head>"
                + "<body style='font-family:system-ui;background:#0b1020;color:#e2e8f0;padding:48px'>"
                + "<h1>API is running, front-end bundle not found</h1>"
                + "<p style='color:#94a3b8'>Build the React app once:</p>"
                + "<pre style='background:#131a2e;padding:16px;border-radius:8px'>cd web\nnpm install\nnpm run build\n"
                + "# then restart this server</pre>"
                + "<p>API check: <a style='color:#38bdf8' href='/api/health'>/api/health</a></p>"
                + "</body></html>";
    }

    private String mimeType(String name) {
        String lower = name.toLowerCase();
        if (lower.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (lower.endsWith(".js") || lower.endsWith(".mjs")) {
            return "text/javascript; charset=utf-8";
        }
        if (lower.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (lower.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        if (lower.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".woff2")) {
            return "font/woff2";
        }
        if (lower.endsWith(".csv")) {
            return "text/csv; charset=utf-8";
        }
        return "application/octet-stream";
    }

    // ======================================================================
    // JSON shaping
    // ======================================================================

    private Json.Obj studentJson(Student student, boolean brief) {
        Json.Obj obj = Json.obj()
                .put("roll", student.getRollNo())
                .put("name", student.getName())
                .put("branch", student.getBranch())
                .put("cgpa", student.getCgpa())
                .put("year", student.getGraduationYear())
                .put("avgSkill", SkillMatchEngine.round(student.averageSkillLevel()))
                .put("employability", engine.employabilityIndex(student, store.getOpportunities()))
                .put("applicationCount", store.applicationsOf(student.getRollNo()).size());
        if (!brief) {
            Json.Arr skills = Json.arr();
            for (Map.Entry<String, Integer> entry : student.getSkillScores().entrySet()) {
                skills.add(Json.obj().put("name", entry.getKey())
                        .put("category", SkillCatalog.resolve(entry.getKey()).getCategory().label())
                        .put("level", entry.getValue()));
            }
            obj.put("skills", skills);
            obj.put("certifications", Json.arr().addStrings(new ArrayList<>(student.getCertifications())));
        }
        return obj;
    }

    private Json.Arr opportunitiesArr() {
        Json.Arr array = Json.arr();
        for (Opportunity opportunity : store.getOpportunities()) {
            array.add(opportunityJson(opportunity));
        }
        return array;
    }

    private Json.Obj opportunityJson(Opportunity opportunity) {
        Json.Arr requirements = Json.arr();
        for (SkillRequirement requirement : opportunity.getRequirements()) {
            requirements.add(Json.obj().put("skill", requirement.getSkillName())
                    .put("level", requirement.getRequiredLevel())
                    .put("weight", requirement.getWeight()));
        }
        return Json.obj()
                .put("id", opportunity.getId())
                .put("type", opportunity.getType().label())
                .put("organization", opportunity.getOrganization())
                .put("title", opportunity.getTitle())
                .put("location", opportunity.getLocation())
                .put("stipend", opportunity.getStipendPerMonth())
                .put("open", opportunity.isOpen())
                .put("requirements", requirements)
                .put("applications", store.applicationsFor(opportunity.getId()).size());
    }

    private Json.Obj matchJson(Student student, Opportunity opportunity, boolean detailed) {
        MatchResult match = engine.evaluate(student, opportunity);
        Json.Obj obj = Json.obj()
                .put("opportunityId", opportunity.getId())
                .put("organization", opportunity.getOrganization())
                .put("title", opportunity.getTitle())
                .put("type", opportunity.getType().label())
                .put("location", opportunity.getLocation())
                .put("stipend", opportunity.getStipendPerMonth())
                .put("open", opportunity.isOpen())
                .put("applied", store.hasAlreadyApplied(student.getRollNo(), opportunity.getId()))
                .put("score", match.getScore())
                .put("tier", AnalyticsService.readinessTier(match.getScore()))
                .put("reason", match.oneLineReason())
                .put("fullyQualified", match.isFullyQualified())
                .put("gaps", gapsArr(match));
        if (detailed) {
            Json.Arr recommendations = Json.arr();
            for (String suggestion : recommender.recommend(match, 6)) {
                recommendations.add(Json.quote(suggestion));
            }
            obj.put("recommendations", recommendations);
            obj.put("priorityCount", match.gapsByStatus(GapStatus.PRIORITY).size());
            obj.put("moderateCount", match.gapsByStatus(GapStatus.MODERATE).size());
        }
        return obj;
    }

    private Json.Arr gapsArr(MatchResult match) {
        Json.Arr gaps = Json.arr();
        for (SkillGap gap : match.getGaps()) {
            gaps.add(Json.obj().put("skill", gap.getSkillName())
                    .put("you", gap.getStudentLevel())
                    .put("required", gap.getRequiredLevel())
                    .put("weight", gap.getWeight())
                    .put("status", gap.status().label())
                    .put("deficit", gap.deficit())
                    .put("surplus", gap.surplus()));
        }
        return gaps;
    }

    private Json.Obj applicationJson(Application application) {
        Optional<Opportunity> opportunity = store.findOpportunity(application.getOpportunityId());
        Optional<Student> student = store.findStudent(application.getStudentRollNo());
        return Json.obj()
                .put("id", application.getId())
                .put("roll", application.getStudentRollNo())
                .put("name", student.map(Student::getName).orElse("-"))
                .put("branch", student.map(Student::getBranch).orElse("-"))
                .put("opportunityId", application.getOpportunityId())
                .put("title", opportunity.map(Opportunity::getTitle).orElse("-"))
                .put("organization", opportunity.map(Opportunity::getOrganization).orElse("-"))
                .put("score", application.getMatchScoreAtApply())
                .put("status", application.getStatus().label())
                .put("code", application.getStatus().name())
                .put("date", application.getAppliedOn().toString());
    }

    private Json.Arr applicationsArr(Student student) {
        Json.Arr array = Json.arr();
        for (Application application : store.applicationsOf(student.getRollNo())) {
            array.add(applicationJson(application));
        }
        return array;
    }

    // ======================================================================
    // Plumbing
    // ======================================================================

    private Opportunity resolveDrive(String id) {
        if (id != null && !id.isEmpty()) {
            Optional<Opportunity> found = store.findOpportunity(id);
            if (found.isPresent()) {
                return found.get();
            }
        }
        for (Opportunity opportunity : store.getOpportunities()) {
            if (opportunity.isOpen()) {
                return opportunity;
            }
        }
        return store.getOpportunities().isEmpty() ? null : store.getOpportunities().get(0);
    }

    private int countOpen() {
        int open = 0;
        for (Opportunity opportunity : store.getOpportunities()) {
            if (opportunity.isOpen()) {
                open++;
            }
        }
        return open;
    }

    private String queryParam(HttpExchange exchange, String key) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) {
            return null;
        }
        for (String pair : query.split("&")) {
            int index = pair.indexOf('=');
            if (index > 0 && pair.substring(0, index).equals(key)) {
                return java.net.URLDecoder.decode(pair.substring(index + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void addCors(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers",
                "Content-Type, Authorization, X-Requested-With");
    }

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void sendError(HttpExchange exchange, int status, String message) throws IOException {
        sendJson(exchange, status, Json.obj().put("error", message).done());
    }

    private void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
