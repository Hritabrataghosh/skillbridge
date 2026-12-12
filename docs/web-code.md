# SkillBridge — Web UI, auth and MongoDB code sheet (every relevant file)

Everything added on top of the original console app: the REST API, login/roles, the MongoDB stores (users, students, opportunities, applications, audit log) and the React front-end.


Total: **38 files, 6842 lines** (plus the three MongoDB driver jars in `lib/`).


## Index

| # | File | Lines |
|---|---|---|
| 1 | `src/main/java/com/skillbridge/auth/AuditEntry.java` | 52 |
| 2 | `src/main/java/com/skillbridge/auth/AuditLog.java` | 24 |
| 3 | `src/main/java/com/skillbridge/auth/AuditLogs.java` | 33 |
| 4 | `src/main/java/com/skillbridge/auth/AuthService.java` | 342 |
| 5 | `src/main/java/com/skillbridge/auth/FileAuditLog.java` | 63 |
| 6 | `src/main/java/com/skillbridge/auth/FileUserStore.java` | 106 |
| 7 | `src/main/java/com/skillbridge/auth/MongoAuditLog.java` | 80 |
| 8 | `src/main/java/com/skillbridge/auth/MongoUserStore.java` | 126 |
| 9 | `src/main/java/com/skillbridge/auth/PasswordHasher.java` | 52 |
| 10 | `src/main/java/com/skillbridge/auth/Role.java` | 31 |
| 11 | `src/main/java/com/skillbridge/auth/UserAccount.java` | 82 |
| 12 | `src/main/java/com/skillbridge/auth/UserStore.java` | 26 |
| 13 | `src/main/java/com/skillbridge/auth/UserStoreFactory.java` | 41 |
| 14 | `src/main/java/com/skillbridge/repository/Csv.java` | 23 |
| 15 | `src/main/java/com/skillbridge/repository/DataStore.java` | 399 |
| 16 | `src/main/java/com/skillbridge/repository/DataSync.java` | 21 |
| 17 | `src/main/java/com/skillbridge/repository/DataSyncs.java` | 53 |
| 18 | `src/main/java/com/skillbridge/repository/MongoDataSync.java` | 249 |
| 19 | `src/main/java/com/skillbridge/repository/SkillCatalog.java` | 91 |
| 20 | `src/main/java/com/skillbridge/web/ApiServer.java` | 1122 |
| 21 | `src/main/java/com/skillbridge/web/AssessmentBank.java` | 143 |
| 22 | `src/main/java/com/skillbridge/web/Json.java` | 372 |
| 23 | `web/package.json` | 20 |
| 24 | `web/vite.config.js` | 24 |
| 25 | `web/index.html` | 13 |
| 26 | `web/src/main.jsx` | 10 |
| 27 | `web/src/api.js` | 101 |
| 28 | `web/src/styles.css` | 504 |
| 29 | `web/src/components/Icons.jsx` | 51 |
| 30 | `web/src/components/Charts.jsx` | 176 |
| 31 | `web/src/components/Ui.jsx` | 124 |
| 32 | `web/src/App.jsx` | 330 |
| 33 | `web/src/pages/Auth.jsx` | 289 |
| 34 | `web/src/pages/Dashboard.jsx` | 219 |
| 35 | `web/src/pages/Student.jsx` | 368 |
| 36 | `web/src/pages/Assessment.jsx` | 279 |
| 37 | `web/src/pages/Recruiter.jsx` | 460 |
| 38 | `web/src/pages/Officer.jsx` | 343 |

---

## 1. `src/main/java/com/skillbridge/auth/AuditEntry.java`

```java
package com.skillbridge.auth;

/** One line of the sign-in audit trail. */
public class AuditEntry {

    private final String event;
    private final String email;
    private final String role;
    private final String detail;
    private final String ip;
    private final String userAgent;
    private final String at;

    public AuditEntry(String event, String email, String role, String detail, String ip,
                      String userAgent, String at) {
        this.event = event == null ? "" : event;
        this.email = email == null ? "" : email;
        this.role = role == null ? "" : role;
        this.detail = detail == null ? "" : detail;
        this.ip = ip == null ? "" : ip;
        this.userAgent = userAgent == null ? "" : userAgent;
        this.at = at == null ? "" : at;
    }

    public String getEvent() {
        return event;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getDetail() {
        return detail;
    }

    public String getIp() {
        return ip;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getAt() {
        return at;
    }
}
```

---

## 2. `src/main/java/com/skillbridge/auth/AuditLog.java`

```java
package com.skillbridge.auth;

import java.util.List;

/**
 * Append-only trail of who registered, signed in, failed to sign in and signed
 * out. Stored in MongoDB collection <code>skillbridge.authlog</code> when the
 * database is available, otherwise in <code>data/auth.log</code>.
 */
public interface AuditLog {

    String REGISTER = "REGISTER";
    String REGISTER_FAILED = "REGISTER_FAILED";
    String LOGIN_OK = "LOGIN_OK";
    String LOGIN_FAILED = "LOGIN_FAILED";
    String LOGOUT = "LOGOUT";

    void record(String event, String email, String role, String detail, String ip, String userAgent);

    /** Newest first. */
    List<AuditEntry> recent(int limit);

    String describe();
}
```

---

## 3. `src/main/java/com/skillbridge/auth/AuditLogs.java`

```java
package com.skillbridge.auth;

import java.nio.file.Path;

/**
 * Picks the audit trail: MongoDB when reachable, otherwise data/auth.log.
 * Accepts no configuration beyond the usual connection variables, and never
 * throws - auditing is best effort.
 */
public final class AuditLogs {

    private AuditLogs() {
    }

    public static AuditLog create(Path dataDir) {
        String mode = System.getenv("SKILLBRIDGE_AUDIT_STORE");
        if (mode == null || mode.trim().isEmpty()) {
            mode = System.getenv("SKILLBRIDGE_USER_STORE");
        }
        if (mode == null || mode.trim().isEmpty()) {
            mode = "auto";
        }
        mode = mode.trim().toLowerCase();
        if (!"file".equals(mode)) {
            try {
                return MongoAuditLog.connect(UserStoreFactory.mongoUri());
            } catch (Throwable problem) {
                // fall through to the file log; the user-store banner already says Mongo is down
            }
        }
        return new FileAuditLog(dataDir);
    }
}
```

---

## 4. `src/main/java/com/skillbridge/auth/AuthService.java`

```java
package com.skillbridge.auth;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Registration, login and bearer-token sessions.
 *
 * <p>Business rule (as requested): the password is the user's roll number / staff
 * ID, but it is never stored in plain text - only a PBKDF2 hash with a per-user
 * salt. Tokens are random 192-bit strings kept in memory with a 12-hour TTL, so
 * restarting the API invalidates old sessions (a safe default for a demo).</p>
 */
public class AuthService {

    /** Strict-ish RFC 5322 subset: no leading/trailing/double dots, real TLD. */
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9]([A-Za-z0-9._%+-]*[A-Za-z0-9])?@([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$");
    private static final Pattern ROLL = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]{2,23}$");
    private static final long TTL_MILLIS = 12L * 60 * 60 * 1000;

    /**
     * Personal inboxes are rejected for student and placement-cell accounts:
     * those identities must belong to an institution. Recruiters are allowed to
     * use one, since small companies often register with their owner's mailbox.
     * Turn the rule off with SKILLBRIDGE_BLOCK_FREE_EMAIL=false.
     */
    private static final java.util.Set<String> FREE_MAIL = new java.util.HashSet<>(java.util.Arrays.asList(
            "gmail.com", "googlemail.com", "yahoo.com", "yahoo.in", "yahoo.co.in", "ymail.com",
            "outlook.com", "outlook.in", "hotmail.com", "hotmail.co.uk", "live.com", "msn.com",
            "rediffmail.com", "rediff.com", "icloud.com", "me.com", "aol.com", "protonmail.com",
            "proton.me", "gmx.com", "mail.com", "mail.ru", "yandex.com"));
    private static final SecureRandom RANDOM = new SecureRandom();

    /** A logged-in user. Immutable apart from expiry. */
    public static class Session {
        private final String token;
        private final String email;
        private final String name;
        private final String rollNo;
        private final Role role;
        private final String organization;
        private final long expiresAt;

        Session(String token, UserAccount account) {
            this.token = token;
            this.email = account.getEmail();
            this.name = account.getName();
            this.rollNo = account.getRollNo();
            this.role = account.getRole();
            this.organization = account.getOrganization();
            this.expiresAt = System.currentTimeMillis() + TTL_MILLIS;
        }

        public String getToken() {
            return token;
        }

        public String getEmail() {
            return email;
        }

        public String getName() {
            return name;
        }

        public String getRollNo() {
            return rollNo;
        }

        public Role getRole() {
            return role;
        }

        public String getOrganization() {
            return organization;
        }

        public long getExpiresAt() {
            return expiresAt;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    private final UserStore store;
    private final AuditLog audit;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthService(UserStore store) {
        this(store, null);
    }

    public AuthService(UserStore store, AuditLog audit) {
        this.store = store;
        this.audit = audit;
    }

    public AuditLog auditLog() {
        return audit;
    }

    public String auditDescription() {
        return audit == null ? "disabled" : audit.describe();
    }

    public String storeDescription() {
        return store.describe();
    }

    public List<UserAccount> accounts() {
        return store.all();
    }

    // ------------------------------------------------------------------
    // Registration & login
    // ------------------------------------------------------------------

    public Session register(String name, String email, String rollNo, Role role, String organization) {
        return register(name, email, rollNo, role, organization, "-", "-");
    }

    public Session register(String name, String email, String rollNo, Role role, String organization,
                            String ip, String userAgent) {
        try {
            return registerChecked(name, email, rollNo, role, organization, ip, userAgent);
        } catch (IllegalArgumentException rejected) {
            log(AuditLog.REGISTER_FAILED, email, role == null ? "" : role.name(),
                    rejected.getMessage(), ip, userAgent);
            throw rejected;
        }
    }

    private Session registerChecked(String name, String email, String rollNo, Role role,
                                    String organization, String ip, String userAgent) {
        String cleanName = require(name, "Full name");
        String cleanEmail = require(email, "Email").toLowerCase();
        String cleanRoll = require(rollNo, "Roll number / staff ID").toUpperCase();
        if (cleanName.length() < 2 || !cleanName.matches(".*[A-Za-z].*")) {
            throw new IllegalArgumentException("Full name must contain at least two letters.");
        }
        if (!EMAIL.matcher(cleanEmail).matches()) {
            throw new IllegalArgumentException(
                    "'" + cleanEmail + "' is not a valid email address. Use the form name@college.edu.");
        }
        checkEmailPolicy(cleanEmail, role);
        if (!ROLL.matcher(cleanRoll).matches()) {
            throw new IllegalArgumentException(
                    "Roll number must be 3-24 characters (letters, digits, dot, dash, underscore).");
        }
        if (role == null) {
            throw new IllegalArgumentException("Pick a role: student, recruiter or officer.");
        }
        if (store.exists(cleanEmail)) {
            throw new IllegalArgumentException("An account with this email already exists - sign in instead.");
        }
        if (role == Role.RECRUITER && (organization == null || organization.trim().isEmpty())) {
            throw new IllegalArgumentException("Recruiters must register with their company name.");
        }
        for (UserAccount existing : store.all()) {
            if (existing.getRole() == role && existing.getRollNo().equalsIgnoreCase(cleanRoll)) {
                throw new IllegalArgumentException(
                        "This " + (role == Role.STUDENT ? "roll number" : "staff ID")
                                + " is already registered for a " + role.label().toLowerCase() + " account.");
            }
        }

        String salt = PasswordHasher.newSalt();
        UserAccount account = new UserAccount(cleanEmail, cleanName, cleanRoll, role,
                role == Role.RECRUITER ? organization.trim() : null,
                PasswordHasher.hash(cleanRoll, salt, PasswordHasher.ITERATIONS), salt,
                PasswordHasher.ITERATIONS, Instant.now());
        account.setLastLoginAt(Instant.now());
        store.insert(account);
        Session session = newSession(account);
        log(AuditLog.REGISTER, cleanEmail, role.name(),
                "account created (" + role.label() + ")", ip, userAgent);
        return session;
    }

    /**
     * Domain policy for self-registration.
     *
     * <ul>
     *   <li>SKILLBRIDGE_EMAIL_DOMAINS=jnec.ac.in,iitkgp.ac.in - when set, the
     *       address must end with one of these (or ".edu", ".ac.in", ".edu.in").</li>
     *   <li>Otherwise personal inboxes are refused for students and officers.</li>
     * </ul>
     */
    private void checkEmailPolicy(String email, Role role) {
        String domain = email.substring(email.indexOf('@') + 1);
        String allowed = System.getenv("SKILLBRIDGE_EMAIL_DOMAINS");
        if (allowed != null && !allowed.trim().isEmpty()) {
            for (String candidate : allowed.split(",")) {
                String tail = candidate.trim().toLowerCase();
                if (tail.isEmpty()) {
                    continue;
                }
                if (domain.equals(tail) || domain.endsWith(tail.startsWith(".") ? tail : "." + tail)) {
                    return;
                }
            }
            throw new IllegalArgumentException("@" + domain
                    + " is not an approved domain. Allowed: " + allowed.trim()
                    + " (see SKILLBRIDGE_EMAIL_DOMAINS).");
        }
        boolean blocked = !"false".equalsIgnoreCase(envOr("SKILLBRIDGE_BLOCK_FREE_EMAIL", "true"));
        if (blocked && role != Role.RECRUITER && FREE_MAIL.contains(domain)) {
            throw new IllegalArgumentException("@" + domain + " is a personal inbox. "
                    + (role == Role.STUDENT
                        ? "Register with your college email (e.g. you@student.skillbridge.edu)."
                        : "Register with your institutional email.")
                    + " A recruiter account may use a company domain.");
        }
    }

    private void log(String event, String email, String role, String detail, String ip, String userAgent) {
        if (audit != null) {
            audit.record(event, email, role == null ? "" : role, detail, ip, userAgent);
        }
    }

    private static String envOr(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    public Session login(String email, String password) {
        return login(email, password, "-", "-");
    }

    public Session login(String email, String password, String ip, String userAgent) {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        if (cleanEmail.isEmpty() || password == null || password.trim().isEmpty()) {
            log(AuditLog.LOGIN_FAILED, cleanEmail, "", "email or password missing", ip, userAgent);
            throw new IllegalArgumentException("Enter both your email and your roll number.");
        }
        UserAccount account = store.findByEmail(cleanEmail);
        if (account == null) {
            log(AuditLog.LOGIN_FAILED, cleanEmail, "", "no such account", ip, userAgent);
            throw new IllegalArgumentException(
                    "No account is registered for " + cleanEmail + ". Use Register first.");
        }
        if (!PasswordHasher.matches(password.trim(), account.getSalt(), account.getIterations(),
                account.getPasswordHash())) {
            log(AuditLog.LOGIN_FAILED, cleanEmail, account.getRole().name(), "wrong password",
                    ip, userAgent);
            throw new IllegalArgumentException("Incorrect password for " + cleanEmail
                    + ". Your password is your " + passwordHint(account.getRole()) + ".");
        }
        account.setLastLoginAt(Instant.now());
        store.updateLastLogin(cleanEmail, account.getLastLoginAt());
        log(AuditLog.LOGIN_OK, cleanEmail, account.getRole().name(), "signed in", ip, userAgent);
        return newSession(account);
    }

    public Session resolve(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        Session session = sessions.get(token);
        if (session == null) {
            return null;
        }
        if (session.isExpired()) {
            sessions.remove(token);
            return null;
        }
        return session;
    }

    public void logout(String token) {
        logout(token, "-", "-");
    }

    public void logout(String token, String ip, String userAgent) {
        if (token == null) {
            return;
        }
        Session session = sessions.remove(token);
        if (session != null) {
            log(AuditLog.LOGOUT, session.getEmail(), session.getRole().name(), "signed out",
                    ip, userAgent);
        }
    }

    private Session newSession(UserAccount account) {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        StringBuilder token = new StringBuilder("sb_");
        for (byte value : bytes) {
            token.append(String.format("%02x", value));
        }
        Session session = new Session(token.toString(), account);
        sessions.put(session.getToken(), session);
        return session;
    }

    private String passwordHint(Role role) {
        return role == Role.STUDENT ? "roll number" : "staff ID";
    }

    private String require(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    // ------------------------------------------------------------------
    // Demo accounts (only when the store is empty)
    // ------------------------------------------------------------------

    /** @return the demo credentials, or an empty list if accounts already existed. */
    public List<String> seedDemoAccounts() {
        List<String> demo = new ArrayList<>();
        if (!store.all().isEmpty()) {
            return demo;
        }
        demo.add(create("Aarav Mehta", "aarav.mehta@student.skillbridge.edu", "21CSE001", Role.STUDENT, null));
        demo.add(create("Diya Sharma", "diya.sharma@student.skillbridge.edu", "21CSE002", Role.STUDENT, null));
        demo.add(create("HR - AyurTech AI Labs", "hr@ayurtech.example", "AYUR-301", Role.RECRUITER,
                "AyurTech AI Labs"));
        demo.add(create("Placement Cell", "tpo@skillbridge.edu", "TPO-9001", Role.OFFICER, null));
        return demo;
    }

    private String create(String name, String email, String rollNo, Role role, String organization) {
        String salt = PasswordHasher.newSalt();
        store.insert(new UserAccount(email, name, rollNo, role, organization,
                PasswordHasher.hash(rollNo, salt, PasswordHasher.ITERATIONS), salt,
                PasswordHasher.ITERATIONS, Instant.now()));
        return email + "  /  " + rollNo + "   (" + role.label() + ")";
    }
}
```

---

## 5. `src/main/java/com/skillbridge/auth/FileAuditLog.java`

```java
package com.skillbridge.auth;

import com.skillbridge.repository.Csv;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Fallback audit trail: one pipe-delimited line per event in data/auth.log. */
public class FileAuditLog implements AuditLog {

    private final Path file;

    public FileAuditLog(Path dataDir) {
        this.file = dataDir.resolve("auth.log");
    }

    @Override
    public synchronized void record(String event, String email, String role, String detail,
                                    String ip, String userAgent) {
        try {
            Files.createDirectories(file.getParent());
            String line = Csv.join(java.util.Arrays.asList(Instant.now().toString(), event,
                    email, role, ip, detail, userAgent));
            Files.write(file, Collections.singletonList(line), StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // an audit trail must never break a sign-in
        }
    }

    @Override
    public synchronized List<AuditEntry> recent(int limit) {
        List<AuditEntry> entries = new ArrayList<>();
        try {
            if (!Files.exists(file)) {
                return entries;
            }
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = lines.size() - 1; i >= 0 && entries.size() < limit; i--) {
                String[] f = Csv.split(lines.get(i));
                if (f.length < 7) {
                    continue;
                }
                entries.add(new AuditEntry(f[1], f[2], f[3], f[5], f[4], f[6], f[0]));
            }
        } catch (IOException ignored) {
            return entries;
        }
        return entries;
    }

    @Override
    public String describe() {
        return "file log (" + file + ")";
    }
}
```

---

## 6. `src/main/java/com/skillbridge/auth/FileUserStore.java`

```java
package com.skillbridge.auth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Flat-file fallback for logins, used when MongoDB is not reachable (or when
 * SKILLBRIDGE_USER_STORE=file). Same pipe-delimited style as the rest of the
 * project, so a demo laptop with no database still has real authentication.
 */
public class FileUserStore implements UserStore {

    private final Path file;
    private final Map<String, UserAccount> byEmail = new LinkedHashMap<>();

    public FileUserStore(Path file) {
        this.file = file;
        load();
    }

    private synchronized void load() {
        byEmail.clear();
        if (!Files.exists(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.trim().isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\\|", -1);
                if (f.length < 9) {
                    continue;
                }
                UserAccount account = new UserAccount(f[0], f[1], f[2], Role.valueOf(f[3]),
                        f[4], f[5], f[6], Integer.parseInt(f[7]), Instant.parse(f[8]));
                if (f.length > 9 && !f[9].isEmpty()) {
                    account.setLastLoginAt(Instant.parse(f[9]));
                }
                byEmail.put(account.getEmail(), account);
            }
        } catch (IOException exception) {
            System.out.println("(could not read " + file + ": " + exception.getMessage() + ")");
        }
    }

    private synchronized void save() {
        List<String> lines = new ArrayList<>();
        lines.add("# email | name | rollNo | role | organization | passwordHash | salt | iterations | createdAt | lastLoginAt");
        for (UserAccount account : byEmail.values()) {
            lines.add(String.join("|", account.getEmail(), account.getName(), account.getRollNo(),
                    account.getRole().name(), account.getOrganization() == null ? "" : account.getOrganization(),
                    account.getPasswordHash(), account.getSalt(),
                    String.valueOf(account.getIterations()), account.getCreatedAt().toString(),
                    account.getLastLoginAt() == null ? "" : account.getLastLoginAt().toString()));
        }
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.out.println("(could not write " + file + ": " + exception.getMessage() + ")");
        }
    }

    @Override
    public synchronized UserAccount findByEmail(String email) {
        return email == null ? null : byEmail.get(email.toLowerCase());
    }

    @Override
    public synchronized boolean exists(String email) {
        return email != null && byEmail.containsKey(email.toLowerCase());
    }

    @Override
    public synchronized void insert(UserAccount account) {
        byEmail.put(account.getEmail().toLowerCase(), account);
        save();
    }

    @Override
    public synchronized void updateLastLogin(String email, Instant when) {
        UserAccount account = byEmail.get(email.toLowerCase());
        if (account != null) {
            account.setLastLoginAt(when);
            save();
        }
    }

    @Override
    public synchronized List<UserAccount> all() {
        return new ArrayList<>(byEmail.values());
    }

    @Override
    public String describe() {
        return "file store (" + file + ")";
    }
}
```

---

## 7. `src/main/java/com/skillbridge/auth/MongoAuditLog.java`

```java
package com.skillbridge.auth;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Sorts;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Audit trail in MongoDB: <code>skillbridge.authlog</code>, one document per
 * event with event / email / role / detail / ip / userAgent / at.
 */
public class MongoAuditLog implements AuditLog {

    public static final String COLLECTION = "authlog";

    private final MongoClient client;
    private final MongoCollection<Document> collection;

    private MongoAuditLog(MongoClient client, MongoCollection<Document> collection) {
        this.client = client;
        this.collection = collection;
    }

    static MongoAuditLog connect(String uri) {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(2500, TimeUnit.MILLISECONDS))
                .build();
        MongoClient client = MongoClients.create(settings);
        MongoDatabase database = client.getDatabase("skillbridge");
        database.runCommand(new Document("ping", 1));
        return new MongoAuditLog(client, database.getCollection(COLLECTION));
    }

    @Override
    public void record(String event, String email, String role, String detail, String ip,
                       String userAgent) {
        try {
            collection.insertOne(new Document("event", event)
                    .append("email", email == null ? "" : email)
                    .append("role", role == null ? "" : role)
                    .append("detail", detail == null ? "" : detail)
                    .append("ip", ip == null ? "" : ip)
                    .append("userAgent", userAgent == null ? "" : userAgent)
                    .append("at", Instant.now().toString()));
        } catch (RuntimeException ignored) {
            // never let logging break a sign-in
        }
    }

    @Override
    public List<AuditEntry> recent(int limit) {
        List<AuditEntry> entries = new ArrayList<>();
        try {
            for (Document doc : collection.find().sort(Sorts.descending("_id")).limit(limit)) {
                entries.add(new AuditEntry(doc.getString("event"), doc.getString("email"),
                        doc.getString("role"), doc.getString("detail"), doc.getString("ip"),
                        doc.getString("userAgent"), doc.getString("at")));
            }
        } catch (RuntimeException ignored) {
            return entries;
        }
        return entries;
    }

    @Override
    public String describe() {
        return "MongoDB skillbridge." + COLLECTION;
    }
}
```

---

## 8. `src/main/java/com/skillbridge/auth/MongoUserStore.java`

```java
package com.skillbridge.auth;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * MongoDB-backed login store using the official sync driver.
 *
 * <p>Database {@code skillbridge}, collection {@code users}, with a unique index
 * on {@code email}. A short server-selection timeout makes startup fail fast so
 * {@link UserStoreFactory} can fall back to the file store instead of hanging.</p>
 *
 * <p>Inspect the data with: {@code mongosh skillbridge --eval "db.users.find().pretty()"}</p>
 */
public class MongoUserStore implements UserStore {

    public static final String DEFAULT_URI = "mongodb://localhost:27017";
    public static final String DB_NAME = "skillbridge";
    public static final String COLLECTION = "users";

    private final MongoClient client;
    private final MongoCollection<Document> collection;

    public MongoUserStore(String uri) {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(2500, TimeUnit.MILLISECONDS))
                .build();
        this.client = MongoClients.create(settings);
        MongoDatabase database = client.getDatabase(DB_NAME);
        database.runCommand(new Document("ping", 1));         // fails fast if unreachable
        this.collection = database.getCollection(COLLECTION);
        collection.createIndex(Indexes.ascending("email"), new IndexOptions().unique(true));
    }

    @Override
    public UserAccount findByEmail(String email) {
        if (email == null) {
            return null;
        }
        Document document = collection.find(new Document("email", email.toLowerCase())).first();
        return document == null ? null : toAccount(document);
    }

    @Override
    public boolean exists(String email) {
        return email != null && collection.countDocuments(new Document("email", email.toLowerCase())) > 0;
    }

    @Override
    public void insert(UserAccount account) {
        collection.insertOne(toDocument(account));
    }

    @Override
    public void updateLastLogin(String email, Instant when) {
        collection.updateOne(new Document("email", email.toLowerCase()),
                Updates.set("lastLoginAt", Date.from(when)));
    }

    @Override
    public List<UserAccount> all() {
        List<UserAccount> accounts = new ArrayList<>();
        for (Document document : collection.find()) {
            accounts.add(toAccount(document));
        }
        return accounts;
    }

    @Override
    public String describe() {
        return "MongoDB (" + DB_NAME + "." + COLLECTION + ")";
    }

    /** Closes the driver's connection pool - called on shutdown. */
    public void close() {
        client.close();
    }

    private Document toDocument(UserAccount account) {
        return new Document("email", account.getEmail())
                .append("name", account.getName())
                .append("rollNo", account.getRollNo())
                .append("role", account.getRole().name())
                .append("organization", account.getOrganization())
                .append("passwordHash", account.getPasswordHash())
                .append("salt", account.getSalt())
                .append("iterations", account.getIterations())
                .append("algorithm", "PBKDF2WithHmacSHA256")
                .append("createdAt", Date.from(account.getCreatedAt()))
                .append("lastLoginAt", account.getLastLoginAt() == null ? null : Date.from(account.getLastLoginAt()));
    }

    private UserAccount toAccount(Document document) {
        UserAccount account = new UserAccount(
                document.getString("email"),
                document.getString("name"),
                document.getString("rollNo"),
                Role.valueOf(document.getString("role")),
                document.getString("organization"),
                document.getString("passwordHash"),
                document.getString("salt"),
                document.getInteger("iterations", PasswordHasher.ITERATIONS),
                document.getDate("createdAt") == null ? Instant.now() : document.getDate("createdAt").toInstant());
        Date lastLogin = document.getDate("lastLoginAt");
        if (lastLogin != null) {
            account.setLastLoginAt(lastLogin.toInstant());
        }
        return account;
    }
}
```

---

## 9. `src/main/java/com/skillbridge/auth/PasswordHasher.java`

```java
package com.skillbridge.auth;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * PBKDF2-With-HMAC-SHA256 password hashing using only the JDK.
 * 120 000 iterations + a 16-byte random salt per user, so two users with the
 * same password (common here, since passwords are roll numbers) never share a hash.
 */
public final class PasswordHasher {
    public static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static String newSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                    Base64.getDecoder().decode(salt), iterations, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException exception) {
            throw new IllegalStateException("PBKDF2 unavailable in this JVM", exception);
        }
    }

    /** Constant-time-ish comparison to avoid leaking match length by timing. */
    public static boolean matches(String password, String salt, int iterations, String expectedHash) {
        String actual = hash(password, salt, iterations);
        if (actual.length() != expectedHash.length()) {
            return false;
        }
        int difference = 0;
        for (int i = 0; i < actual.length(); i++) {
            difference |= actual.charAt(i) ^ expectedHash.charAt(i);
        }
        return difference == 0;
    }
}
```

---

## 10. `src/main/java/com/skillbridge/auth/Role.java`

```java
package com.skillbridge.auth;

/** The three actors of the SIH26044 statement, now enforced by the API. */
public enum Role {
    STUDENT("Student"),
    RECRUITER("Recruiter"),
    OFFICER("Placement Officer");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Role fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Role is required");
        }
        String key = raw.trim().toUpperCase().replace(' ', '_');
        for (Role role : values()) {
            if (role.name().equals(key) || role.label().toUpperCase().equals(key)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + raw);
    }
}
```

---

## 11. `src/main/java/com/skillbridge/auth/UserAccount.java`

```java
package com.skillbridge.auth;

import java.time.Instant;

/**
 * One login record. The password is never stored - only a PBKDF2 hash and its
 * salt - even though the password itself is the user's roll number.
 */
public class UserAccount {
    private final String email;
    private final String name;
    private final String rollNo;
    private final Role role;
    private final String organization;
    private final String passwordHash;
    private final String salt;
    private final int iterations;
    private final Instant createdAt;
    private Instant lastLoginAt;

    public UserAccount(String email, String name, String rollNo, Role role, String organization,
                       String passwordHash, String salt, int iterations, Instant createdAt) {
        this.email = email;
        this.name = name;
        this.rollNo = rollNo;
        this.role = role;
        this.organization = organization;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.iterations = iterations;
        this.createdAt = createdAt;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getRollNo() {
        return rollNo;
    }

    public Role getRole() {
        return role;
    }

    public String getOrganization() {
        return organization;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public int getIterations() {
        return iterations;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(Instant lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    @Override
    public String toString() {
        return email + " (" + role.label() + ")";
    }
}
```

---

## 12. `src/main/java/com/skillbridge/auth/UserStore.java`

```java
package com.skillbridge.auth;

import java.time.Instant;
import java.util.List;

/**
 * Storage contract for login records. Two implementations exist so the demo never
 * dies: MongoDB (used when a server is reachable) and a flat-file store (fallback).
 * Everything above this interface - AuthService, ApiServer, the React app - is
 * identical either way.
 */
public interface UserStore {

    UserAccount findByEmail(String email);

    boolean exists(String email);

    void insert(UserAccount account);

    void updateLastLogin(String email, Instant when);

    List<UserAccount> all();

    /** Human-readable description shown in the startup banner. */
    String describe();
}
```

---

## 13. `src/main/java/com/skillbridge/auth/UserStoreFactory.java`

```java
package com.skillbridge.auth;

import java.nio.file.Path;

/**
 * Chooses the login store: MongoDB when reachable, otherwise the flat-file
 * fallback. Override with the environment variables
 * {@code SKILLBRIDGE_USER_STORE=file|mongo} and {@code MONGODB_URI}.
 */
public final class UserStoreFactory {

    private UserStoreFactory() {
    }

    /** Connection string used by every Mongo-backed component. */
    public static String mongoUri() {
        String uri = System.getenv("MONGODB_URI");
        return uri == null || uri.trim().isEmpty() ? MongoUserStore.DEFAULT_URI : uri.trim();
    }

    public static UserStore create(Path dataDir) {
        String preference = System.getenv().getOrDefault("SKILLBRIDGE_USER_STORE", "auto");
        String uri = mongoUri();
        if ("file".equalsIgnoreCase(preference)) {
            return new FileUserStore(dataDir.resolve("users.txt"));
        }
        try {
            MongoUserStore store = new MongoUserStore(uri);
            System.out.println("  user store      : MongoDB at " + uri);
            return store;
        } catch (RuntimeException exception) {
            String reason = exception.getClass().getSimpleName();
            System.out.println("  user store      : MongoDB unavailable (" + reason + " at " + uri + ")");
            System.out.println("                    falling back to data/users.txt");
            if ("mongo".equalsIgnoreCase(preference)) {
                throw new IllegalStateException("MongoDB required but unreachable: " + uri, exception);
            }
            return new FileUserStore(dataDir.resolve("users.txt"));
        }
    }
}
```

---

## 14. `src/main/java/com/skillbridge/repository/Csv.java`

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

## 15. `src/main/java/com/skillbridge/repository/DataStore.java`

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

## 16. `src/main/java/com/skillbridge/repository/DataSync.java`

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

## 17. `src/main/java/com/skillbridge/repository/DataSyncs.java`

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

## 18. `src/main/java/com/skillbridge/repository/MongoDataSync.java`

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

## 19. `src/main/java/com/skillbridge/repository/SkillCatalog.java`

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

## 20. `src/main/java/com/skillbridge/web/ApiServer.java`

```java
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
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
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
```

---

## 21. `src/main/java/com/skillbridge/web/AssessmentBank.java`

```java
package com.skillbridge.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Question sets for the browser assessment wizard.
 *
 * <p>Each set targets a different industry lane, and every question is tagged with
 * a skill from the catalog so a finished quiz writes straight into the student's
 * 0-100 skill profile. Answers are self-reported bands (0-4) that map to
 * 0/25/50/75/100, the same scale the console quiz uses - one scoring model,
 * two front-ends.</p>
 */
public class AssessmentBank {

    public static class Question {
        private final String id;
        private final String skill;
        private final String prompt;

        Question(String id, String skill, String prompt) {
            this.id = id;
            this.skill = skill;
            this.prompt = prompt;
        }

        public String getId() {
            return id;
        }

        public String getSkill() {
            return skill;
        }

        public String getPrompt() {
            return prompt;
        }
    }

    public static class QuestionSet {
        private final String id;
        private final String title;
        private final String blurb;
        private final String icon;
        private final List<Question> questions = new ArrayList<>();

        QuestionSet(String id, String title, String blurb, String icon) {
            this.id = id;
            this.title = title;
            this.blurb = blurb;
            this.icon = icon;
        }

        QuestionSet add(String skill, String prompt) {
            questions.add(new Question(id + "-" + (questions.size() + 1), skill, prompt));
            return this;
        }

        public String getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public String getBlurb() {
            return blurb;
        }

        public String getIcon() {
            return icon;
        }

        public List<Question> getQuestions() {
            return questions;
        }
    }

    private final List<QuestionSet> sets = new ArrayList<>();

    public AssessmentBank() {
        sets.add(new QuestionSet("backend", "Backend Engineering", "Java, design, databases and delivery - the lane most service companies hire for.", "server")
                .add("Java", "How comfortable are you with core Java: collections, generics, exceptions and streams?")
                .add("OOP Design", "Can you explain and apply SOLID principles or a design pattern such as Strategy or Repository?")
                .add("SQL", "Can you write joins, group-by and sub-queries without help?")
                .add("Spring Boot", "Have you built and run a REST service with Spring Boot or another framework?")
                .add("Unit Testing", "Have you written unit tests (JUnit or similar) and read a coverage report?")
                .add("Git", "Do you use branches, pull requests and resolve merge conflicts regularly?"));

        sets.add(new QuestionSet("data", "Data & AI", "Analytics and ML roles: Python, SQL, cleaning and model evaluation.", "chart")
                .add("Python", "Can you write Python scripts (pandas/numpy) beyond classroom exercises?")
                .add("SQL", "How well do you handle window functions and query tuning?")
                .add("Data Cleaning", "Have you cleaned a real, messy dataset end to end?")
                .add("Machine Learning", "Have you trained, evaluated and explained a model on real data?")
                .add("Machine Learning", "Can you reason about overfitting, leakage and the right evaluation metric?")
                .add("Documentation", "Do you document notebooks and decisions so someone else can rerun them?"));

        sets.add(new QuestionSet("workplace", "Workplace & Communication", "The soft-skill half of every interview scorecard.", "users")
                .add("Communication", "Can you explain a technical decision clearly to a non-technical panel?")
                .add("Teamwork", "Have you shipped something in a team with real code review and deadlines?")
                .add("Problem Solving", "Do you break an unfamiliar problem into testable steps before coding?")
                .add("Documentation", "Do you write READMEs, ADRs or API docs for your own projects?")
                .add("Communication", "Are you comfortable presenting a 5-minute demo and taking questions?"));
    }

    public List<QuestionSet> getSets() {
        return sets;
    }

    public QuestionSet byId(String id) {
        for (QuestionSet set : sets) {
            if (set.getId().equalsIgnoreCase(id)) {
                return set;
            }
        }
        return null;
    }

    /** questionId -> band (0-4) becomes skill -> 0-100, averaged when a skill repeats. */
    public Map<String, Integer> score(QuestionSet set, Map<String, Integer> answers) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Question question : set.getQuestions()) {
            Integer band = answers.get(question.getId());
            if (band == null) {
                continue;
            }
            int safe = Math.max(0, Math.min(4, band)) * 25;
            totals.merge(question.getSkill(), safe, Integer::sum);
            counts.merge(question.getSkill(), 1, Integer::sum);
        }
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : totals.entrySet()) {
            int count = counts.getOrDefault(entry.getKey(), 1);
            scores.put(entry.getKey(), Math.round(entry.getValue() / (float) count));
        }
        return scores;
    }
}
```

---

## 22. `src/main/java/com/skillbridge/web/Json.java`

```java
package com.skillbridge.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-rolled JSON writer + minimal parser.
 *
 * <p>The whole point of this project is that it runs on a college lab PC with no
 * internet, so instead of pulling Jackson/Gson we ship the 200 lines we actually
 * need: a string escaper, a builder that emits valid JSON, and a recursive
 * descent parser good enough for the flat request bodies this API accepts.</p>
 */
public final class Json {

    private Json() {
    }

    // ------------------------------------------------------------------
    // Writing
    // ------------------------------------------------------------------

    public static String escape(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"':
                    builder.append("\\\"");
                    break;
                case '\\':
                    builder.append("\\\\");
                    break;
                case '\n':
                    builder.append("\\n");
                    break;
                case '\r':
                    builder.append("\\r");
                    break;
                case '\t':
                    builder.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        builder.append(String.format("\\u%04x", (int) c));
                    } else {
                        builder.append(c);
                    }
            }
        }
        return builder.toString();
    }

    public static String quote(String raw) {
        return "\"" + escape(raw) + "\"";
    }

    /** Emits 87.5 for 87.5 and 12 for 12.0, so the UI never shows 12.0 pointers. */
    public static String number(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1e9) {
            return String.valueOf((long) value);
        }
        return String.valueOf(Math.round(value * 10.0) / 10.0);
    }

    /** Small fluent object builder. */
    public static final class Obj {
        private final StringBuilder sb = new StringBuilder("{");
        private boolean first = true;

        private Obj key(String name) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append(quote(name)).append(':');
            return this;
        }

        public Obj put(String name, String value) {
            return putRaw(name, value == null ? "null" : quote(value));
        }

        public Obj put(String name, double value) {
            return putRaw(name, number(value));
        }

        public Obj put(String name, int value) {
            return putRaw(name, String.valueOf(value));
        }

        public Obj put(String name, boolean value) {
            return putRaw(name, String.valueOf(value));
        }

        public Obj put(String name, Obj value) {
            return putRaw(name, value.done());
        }

        public Obj put(String name, Arr value) {
            return putRaw(name, value.done());
        }

        public Obj putRaw(String name, String rawJson) {
            key(name).sb.append(rawJson);
            return this;
        }

        public String done() {
            return sb.append('}').toString();
        }
    }

    /** Small fluent array builder. */
    public static final class Arr {
        private final StringBuilder sb = new StringBuilder("[");
        private boolean first = true;

        public Arr add(String rawJson) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append(rawJson);
            return this;
        }

        public Arr add(Obj obj) {
            return add(obj.done());
        }

        public Arr addStrings(List<String> values) {
            for (String value : values) {
                add(quote(value));
            }
            return this;
        }

        public String done() {
            return sb.append(']').toString();
        }
    }

    public static Obj obj() {
        return new Obj();
    }

    public static Arr arr() {
        return new Arr();
    }

    // ------------------------------------------------------------------
    // Parsing
    // ------------------------------------------------------------------

    /** Parses one JSON value into Map / List / String / Double / Boolean / null. */
    public static Object parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        Cursor cursor = new Cursor(text);
        Object value = readValue(cursor);
        cursor.skipWhitespace();
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) {
        Object value = parse(text);
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return new LinkedHashMap<>();
    }

    public static String string(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    public static double number(Map<String, Object> map, String key, double fallback) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return value == null ? fallback : Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Object> list(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof List ? (List<Object>) value : new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> child(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof Map ? (Map<String, Object>) value : new LinkedHashMap<>();
    }

    private static final class Cursor {
        private final String text;
        private int index;

        Cursor(String text) {
            this.text = text;
        }

        void skipWhitespace() {
            while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
                index++;
            }
        }

        char peek() {
            return index < text.length() ? text.charAt(index) : '\0';
        }

        char next() {
            return text.charAt(index++);
        }
    }

    private static Object readValue(Cursor cursor) {
        cursor.skipWhitespace();
        char c = cursor.peek();
        switch (c) {
            case '{':
                return readObject(cursor);
            case '[':
                return readArray(cursor);
            case '"':
                return readString(cursor);
            case 't':
                cursor.index += 4;
                return Boolean.TRUE;
            case 'f':
                cursor.index += 5;
                return Boolean.FALSE;
            case 'n':
                cursor.index += 4;
                return null;
            default:
                return readNumber(cursor);
        }
    }

    private static Map<String, Object> readObject(Cursor cursor) {
        Map<String, Object> map = new LinkedHashMap<>();
        cursor.next();
        cursor.skipWhitespace();
        if (cursor.peek() == '}') {
            cursor.next();
            return map;
        }
        while (true) {
            cursor.skipWhitespace();
            String key = readString(cursor);
            cursor.skipWhitespace();
            if (cursor.peek() == ':') {
                cursor.next();
            }
            map.put(key, readValue(cursor));
            cursor.skipWhitespace();
            char c = cursor.next();
            if (c == '}') {
                break;
            }
            if (c == '\0') {
                break;
            }
        }
        return map;
    }

    private static List<Object> readArray(Cursor cursor) {
        List<Object> list = new ArrayList<>();
        cursor.next();
        cursor.skipWhitespace();
        if (cursor.peek() == ']') {
            cursor.next();
            return list;
        }
        while (true) {
            list.add(readValue(cursor));
            cursor.skipWhitespace();
            char c = cursor.next();
            if (c == ']' || c == '\0') {
                break;
            }
        }
        return list;
    }

    private static String readString(Cursor cursor) {
        StringBuilder builder = new StringBuilder();
        char open = cursor.next();
        if (open != '"') {
            // tolerant: an unquoted token, read until a structural character
            cursor.index--;
            while (cursor.index < cursorText(cursor).length()) {
                char c = cursor.peek();
                if (c == ',' || c == '}' || c == ']' || c == ':' || Character.isWhitespace(c)) {
                    break;
                }
                builder.append(cursor.next());
            }
            return builder.toString();
        }
        while (cursor.index < cursorText(cursor).length()) {
            char c = cursor.next();
            if (c == '"') {
                break;
            }
            if (c == '\\') {
                char esc = cursor.next();
                switch (esc) {
                    case 'n':
                        builder.append('\n');
                        break;
                    case 't':
                        builder.append('\t');
                        break;
                    case 'r':
                        builder.append('\r');
                        break;
                    case 'u':
                        String hex = cursorText(cursor).substring(cursor.index, cursor.index + 4);
                        builder.append((char) Integer.parseInt(hex, 16));
                        cursor.index += 4;
                        break;
                    default:
                        builder.append(esc);
                }
            } else {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    private static String cursorText(Cursor cursor) {
        return cursor.text;
    }

    private static Double readNumber(Cursor cursor) {
        int start = cursor.index;
        while (cursor.index < cursorText(cursor).length()) {
            char c = cursor.peek();
            if (Character.isDigit(c) || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                cursor.index++;
            } else {
                break;
            }
        }
        String raw = cursorText(cursor).substring(start, cursor.index);
        try {
            return Double.valueOf(raw);
        } catch (NumberFormatException exception) {
            return 0.0;
        }
    }
}
```

---

## 23. `web/package.json`

```json
{
  "name": "skillbridge-web",
  "private": true,
  "version": "1.0.0",
  "type": "module",
  "description": "React front-end for the SkillBridge placement portal (SIH26044)",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "react": "^18.3.1",
    "react-dom": "^18.3.1"
  },
  "devDependencies": {
    "@vitejs/plugin-react": "^4.3.4",
    "vite": "^5.4.11"
  }
}
```

---

## 24. `web/vite.config.js`

```javascript
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// In dev, Vite serves the UI on 5173 and proxies the Java API on 8080.
// In production, `npm run build` writes web/dist and the Java server serves it
// from http://localhost:8080 itself, so no proxy is involved.
export default defineConfig({
  plugins: [react()],
  server: {
    host: true,
    port: 5173,
    strictPort: true,
    allowedHosts: true,
    proxy: {
      '/api': 'http://localhost:8080',
      '/reports': 'http://localhost:8080'
    }
  },
  build: {
    outDir: 'dist',
    emptyOutDir: true,
    sourcemap: false
  }
})
```

---

## 25. `web/index.html`

```html
<!DOCTYPE html>
<html lang="en">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="description" content="SkillBridge - academia-industry skill mapping, internship and placement portal (SIH26044)" />
    <title>SkillBridge · Placement Portal</title>
  </head>
  <body>
    <div id="root"></div>
    <script type="module" src="/src/main.jsx"></script>
  </body>
</html>
```

---

## 26. `web/src/main.jsx`

```javascript
import React from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.jsx'
import './styles.css'

createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
)
```

---

## 27. `web/src/api.js`

```javascript
// Fetch wrapper with bearer-token auth.
// The token lives in localStorage when the browser allows it (the sandboxed
// preview iframe does not), and always in memory as a fallback.
const TOKEN_KEY = 'skillbridge.token'
let token = ''
let memoryOnly = false

function readStored() {
  try {
    return window.localStorage.getItem(TOKEN_KEY) || ''
  } catch (error) {
    memoryOnly = true
    return ''
  }
}

export function loadToken() {
  token = readStored()
  return token
}

export function getToken() {
  return token
}

export function setToken(value) {
  token = value || ''
  if (memoryOnly) return
  try {
    if (token) window.localStorage.setItem(TOKEN_KEY, token)
    else window.localStorage.removeItem(TOKEN_KEY)
  } catch (error) {
    memoryOnly = true
  }
}

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

async function handle(response) {
  const text = await response.text()
  let data = {}
  try {
    data = text ? JSON.parse(text) : {}
  } catch (error) {
    data = {}
  }
  if (!response.ok) {
    throw new ApiError(data.error || `Request failed (${response.status})`, response.status)
  }
  return data
}

function headers(extra = {}) {
  const base = { Accept: 'application/json', ...extra }
  if (token) base.Authorization = `Bearer ${token}`
  return base
}

export function apiGet(path) {
  return fetch(path, { headers: headers() }).then(handle)
}

export function apiPost(path, body) {
  return fetch(path, {
    method: 'POST',
    headers: headers({ 'Content-Type': 'application/json' }),
    body: JSON.stringify(body ?? {})
  }).then(handle)
}

export const money = (value) =>
  value > 0 ? `Rs ${value.toLocaleString('en-IN')}/mo` : 'Unpaid / academic'

export const scoreTone = (score) => (score >= 80 ? 'good' : score >= 60 ? 'warn' : 'bad')

export const tierClass = (tier) =>
  tier === 'Ready' ? 'good' : tier === 'Almost Ready' ? 'warn' : 'bad'

export const initials = (name = '') =>
  name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase() || 'SB'

export const statusTone = (code) =>
  code === 'SELECTED'
    ? 'good'
    : code === 'REJECTED'
      ? 'bad'
      : code === 'INTERVIEW' || code === 'SHORTLISTED'
        ? 'accent'
        : 'warn'
```

---

## 28. `web/src/styles.css`

```css
/* ============================================================
   SkillBridge design system
   Dark, glassy, data-dense. No external fonts, images or CDNs -
   everything here is CSS gradients + inline SVG so the app runs
   offline on a college lab machine.
   ============================================================ */

:root {
  --bg: #070b18;
  --bg-2: #0b1020;
  --panel: rgba(23, 32, 54, 0.72);
  --panel-solid: #141c31;
  --line: rgba(148, 163, 184, 0.16);
  --line-strong: rgba(148, 163, 184, 0.32);
  --text: #e8eefb;
  --muted: #93a1bd;
  --faint: #64748b;
  --accent: #4f8cff;
  --accent-2: #22d3ee;
  --accent-3: #a78bfa;
  --good: #34d399;
  --warn: #fbbf24;
  --bad: #fb7185;
  --radius: 16px;
  --radius-sm: 10px;
  --shadow: 0 18px 40px -24px rgba(2, 6, 23, 0.9);
  --sans: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, system-ui, sans-serif;
}

* { box-sizing: border-box; }

html { background: #070b18; min-height: 100%; }
body, #root { min-height: 100vh; }

body {
  margin: 0;
  font-family: var(--sans);
  color: var(--text);
  background:
    radial-gradient(1100px 620px at 8% -12%, rgba(79, 140, 255, 0.22), transparent 60%),
    radial-gradient(900px 520px at 96% 4%, rgba(167, 139, 250, 0.18), transparent 55%),
    radial-gradient(800px 600px at 60% 110%, rgba(34, 211, 238, 0.12), transparent 60%),
    linear-gradient(180deg, var(--bg) 0%, var(--bg-2) 100%);
  background-repeat: no-repeat;
  background-size: 100% 100%;
  -webkit-font-smoothing: antialiased;
  font-size: 14px;
  line-height: 1.5;
}

::-webkit-scrollbar { width: 10px; height: 10px; }
::-webkit-scrollbar-thumb { background: rgba(148, 163, 184, 0.22); border-radius: 999px; }
::-webkit-scrollbar-thumb:hover { background: rgba(148, 163, 184, 0.35); }
::-webkit-scrollbar-track { background: transparent; }

h1, h2, h3, h4 { margin: 0; font-weight: 650; letter-spacing: -0.01em; }
p { margin: 0; }
a { color: var(--accent-2); text-decoration: none; }
a:hover { text-decoration: underline; }
code {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  background: rgba(79, 140, 255, 0.12);
  border: 1px solid rgba(79, 140, 255, 0.22);
  border-radius: 6px;
  padding: 1px 6px;
}

/* ---------------- shell ---------------- */

.shell { display: flex; min-height: 100vh; }

.sidebar {
  width: 246px;
  flex: 0 0 246px;
  padding: 22px 16px;
  border-right: 1px solid var(--line);
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.86), rgba(9, 14, 28, 0.6));
  backdrop-filter: blur(14px);
  position: sticky;
  top: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.brand { display: flex; align-items: center; gap: 11px; padding: 4px 6px 0; }
.brand-mark {
  width: 38px; height: 38px; border-radius: 12px; flex: 0 0 38px;
  background: linear-gradient(135deg, var(--accent), var(--accent-3) 55%, var(--accent-2));
  display: grid; place-items: center;
  box-shadow: 0 10px 24px -12px rgba(79, 140, 255, 0.9);
  color: #06101f;
}
.brand-name { font-weight: 700; font-size: 16px; letter-spacing: -0.02em; }
.brand-sub { font-size: 10.5px; color: var(--faint); text-transform: uppercase; letter-spacing: 0.14em; }

.nav { display: flex; flex-direction: column; gap: 4px; }
.nav-label {
  font-size: 10px; text-transform: uppercase; letter-spacing: 0.16em;
  color: var(--faint); padding: 8px 10px 4px;
}
.nav-item {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px; border-radius: 11px;
  border: 1px solid transparent; background: transparent;
  color: var(--muted); font: inherit; font-weight: 550; font-size: 13.5px;
  cursor: pointer; width: 100%; text-align: left;
  transition: background 0.16s, color 0.16s, border-color 0.16s, transform 0.16s;
}
.nav-item:hover { background: rgba(148, 163, 184, 0.09); color: var(--text); }
.nav-item.active {
  background: linear-gradient(90deg, rgba(79, 140, 255, 0.22), rgba(167, 139, 250, 0.12));
  border-color: rgba(79, 140, 255, 0.38);
  color: #ffffff;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.03);
}
.nav-item svg { flex: 0 0 18px; }
.nav-spacer { flex: 1; }
.nav-foot {
  border-top: 1px solid var(--line); padding-top: 12px;
  font-size: 11.5px; color: var(--faint); line-height: 1.6;
}

.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }

.topbar {
  position: sticky; top: 0; z-index: 20;
  display: flex; align-items: center; gap: 16px;
  padding: 14px 26px;
  border-bottom: 1px solid var(--line);
  background: rgba(7, 11, 24, 0.72);
  backdrop-filter: blur(14px);
}
.topbar h1 { font-size: 17px; }
.topbar .sub { font-size: 12px; color: var(--muted); }
.topbar-right { margin-left: auto; display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }

.content { padding: 24px 26px 60px; display: flex; flex-direction: column; gap: 18px; max-width: 1500px; }

/* ---------------- cards ---------------- */

.card {
  background: var(--panel);
  border: 1px solid var(--line);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  backdrop-filter: blur(10px);
  padding: 18px;
  animation: rise 0.4s ease both;
}
.card.tight { padding: 14px; }
.card.flush { padding: 0; overflow: hidden; }
.card-head {
  display: flex; align-items: center; gap: 12px;
  margin-bottom: 14px; flex-wrap: wrap;
}
.card-title { font-size: 14px; font-weight: 650; }
.card-sub { font-size: 12px; color: var(--muted); }
.card-head .spacer { flex: 1; }
.section-title {
  font-size: 11px; text-transform: uppercase; letter-spacing: 0.16em;
  color: var(--faint); margin-bottom: 2px;
}

.hero {
  position: relative; overflow: hidden;
  border-radius: 20px; padding: 24px 26px;
  border: 1px solid rgba(79, 140, 255, 0.28);
  background:
    radial-gradient(600px 240px at 12% 0%, rgba(79, 140, 255, 0.34), transparent 70%),
    radial-gradient(500px 240px at 90% 120%, rgba(34, 211, 238, 0.26), transparent 70%),
    linear-gradient(135deg, rgba(23, 32, 54, 0.92), rgba(12, 18, 34, 0.92));
  box-shadow: var(--shadow);
  animation: rise 0.5s ease both;
}
.hero h2 { font-size: 23px; margin-bottom: 6px; letter-spacing: -0.02em; }
.hero p { color: #c3cfe6; max-width: 720px; font-size: 13.5px; }
.hero-row { display: flex; gap: 22px; align-items: center; flex-wrap: wrap; }
.hero .hero-actions { display: flex; gap: 10px; margin-top: 16px; flex-wrap: wrap; }

.grid { display: grid; gap: 16px; }
.g-2 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.g-3 { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.g-4 { grid-template-columns: repeat(4, minmax(0, 1fr)); }
.g-auto { grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); }
.span-2 { grid-column: span 2; }

.row { display: flex; align-items: center; gap: 10px; }
.row.wrap { flex-wrap: wrap; }
.between { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.col { display: flex; flex-direction: column; gap: 10px; }
.gap-sm { gap: 6px; }
.gap-lg { gap: 18px; }
.grow { flex: 1; min-width: 0; }
.center { display: grid; place-items: center; }
.right { margin-left: auto; }

/* ---------------- KPI ---------------- */

.kpi { display: flex; flex-direction: column; gap: 6px; position: relative; overflow: hidden; }
.kpi-label { font-size: 11px; text-transform: uppercase; letter-spacing: 0.14em; color: var(--faint); }
.kpi-value { font-size: 27px; font-weight: 700; letter-spacing: -0.03em; }
.kpi-value small { font-size: 14px; color: var(--muted); font-weight: 500; }
.kpi-hint { font-size: 11.5px; color: var(--muted); }
.kpi-ico {
  position: absolute; right: 14px; top: 14px;
  width: 34px; height: 34px; border-radius: 10px; display: grid; place-items: center;
  background: rgba(79, 140, 255, 0.14); border: 1px solid rgba(79, 140, 255, 0.24); color: var(--accent-2);
}

/* ---------------- buttons, chips, pills ---------------- */

.btn {
  display: inline-flex; align-items: center; justify-content: center; gap: 8px;
  padding: 9px 15px; border-radius: 11px; font: inherit; font-weight: 600; font-size: 13px;
  border: 1px solid var(--line-strong); background: rgba(148, 163, 184, 0.1);
  color: var(--text); cursor: pointer;
  transition: transform 0.14s, background 0.16s, border-color 0.16s, box-shadow 0.16s;
}
.btn:hover:not(:disabled) { background: rgba(148, 163, 184, 0.18); transform: translateY(-1px); }
.btn:active:not(:disabled) { transform: translateY(0); }
.btn:disabled { opacity: 0.45; cursor: not-allowed; }
.btn-primary {
  background: linear-gradient(135deg, var(--accent), #3b6fe0);
  border-color: rgba(79, 140, 255, 0.6);
  box-shadow: 0 12px 26px -14px rgba(79, 140, 255, 0.95);
  color: #fff;
}
.btn-primary:hover:not(:disabled) { background: linear-gradient(135deg, #6ba0ff, #4a7ceb); }
.btn-ghost { background: transparent; }
.btn-sm { padding: 6px 11px; font-size: 12px; border-radius: 9px; }
.btn-danger { border-color: rgba(251, 113, 133, 0.5); color: #fecdd3; background: rgba(251, 113, 133, 0.12); }
.btn-good { border-color: rgba(52, 211, 153, 0.45); color: #bbf7d0; background: rgba(52, 211, 153, 0.12); }

.chip {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 3px 9px; border-radius: 999px; font-size: 11.5px; font-weight: 600;
  border: 1px solid var(--line-strong); color: var(--muted); background: rgba(148, 163, 184, 0.08);
  white-space: nowrap;
}
.chip.good { color: #a7f3d0; border-color: rgba(52, 211, 153, 0.4); background: rgba(52, 211, 153, 0.12); }
.chip.warn { color: #fde68a; border-color: rgba(251, 191, 36, 0.4); background: rgba(251, 191, 36, 0.12); }
.chip.bad { color: #fecdd3; border-color: rgba(251, 113, 133, 0.42); background: rgba(251, 113, 133, 0.13); }
.chip.accent { color: #bae6fd; border-color: rgba(34, 211, 238, 0.4); background: rgba(34, 211, 238, 0.12); }
.chip.plain { color: var(--faint); }
.dot { width: 6px; height: 6px; border-radius: 999px; background: currentColor; }

.pill-live {
  display: inline-flex; align-items: center; gap: 7px;
  padding: 5px 11px; border-radius: 999px; font-size: 11.5px; font-weight: 600;
  border: 1px solid rgba(52, 211, 153, 0.4); background: rgba(52, 211, 153, 0.1); color: #a7f3d0;
}
.pill-live .dot { animation: pulse 1.8s infinite; }

/* ---------------- bars, meters ---------------- */

.bar { display: flex; flex-direction: column; gap: 6px; }
.bar-top { display: flex; align-items: baseline; justify-content: space-between; gap: 10px; font-size: 12.5px; }
.bar-track { height: 9px; border-radius: 999px; background: rgba(148, 163, 184, 0.14); overflow: hidden; }
.bar-fill {
  height: 100%; border-radius: 999px;
  background: linear-gradient(90deg, var(--accent), var(--accent-2));
  animation: grow 0.7s cubic-bezier(0.22, 1, 0.36, 1) both;
  transform-origin: left center;
}
.bar-fill.good { background: linear-gradient(90deg, #10b981, #34d399); }
.bar-fill.warn { background: linear-gradient(90deg, #f59e0b, #fbbf24); }
.bar-fill.bad { background: linear-gradient(90deg, #f43f5e, #fb7185); }
.bar-fill.violet { background: linear-gradient(90deg, #7c3aed, #a78bfa); }
.bar-fill.thin { height: 5px; }

.skill-row { display: grid; grid-template-columns: 132px 1fr 54px; gap: 12px; align-items: center; padding: 7px 0; }
.skill-row .name { font-size: 12.5px; color: #d6e0f2; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.skill-row .val { text-align: right; font-size: 12px; color: var(--muted); font-variant-numeric: tabular-nums; }

/* ---------------- tables ---------------- */

.table { width: 100%; border-collapse: collapse; font-size: 12.8px; }
.table th {
  text-align: left; font-size: 10.5px; text-transform: uppercase; letter-spacing: 0.12em;
  color: var(--faint); font-weight: 600; padding: 9px 12px; border-bottom: 1px solid var(--line);
  white-space: nowrap; background: rgba(9, 14, 28, 0.5); position: sticky; top: 0;
}
.table td { padding: 10px 12px; border-bottom: 1px solid rgba(148, 163, 184, 0.08); vertical-align: middle; }
.table tbody tr { transition: background 0.14s; }
.table tbody tr:hover { background: rgba(79, 140, 255, 0.07); }
.table .num { font-variant-numeric: tabular-nums; }
.table .who { white-space: nowrap; }
.table-wrap { overflow: auto; max-height: 460px; border-radius: 12px; }
.mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px; color: #cbd5e1; }

/* ---------------- inputs ---------------- */

.input, .select, .textarea {
  width: 100%; padding: 9px 12px; border-radius: 10px; font: inherit; font-size: 13px;
  background: rgba(9, 14, 28, 0.72); border: 1px solid var(--line-strong); color: var(--text);
  transition: border-color 0.16s, box-shadow 0.16s;
}
.input:focus, .select:focus, .textarea:focus {
  outline: none; border-color: rgba(79, 140, 255, 0.7);
  box-shadow: 0 0 0 3px rgba(79, 140, 255, 0.16);
}
.field { display: flex; flex-direction: column; gap: 6px; }
.field label { font-size: 11px; text-transform: uppercase; letter-spacing: 0.12em; color: var(--faint); }
.search-wrap { position: relative; }
.search-wrap svg { position: absolute; left: 11px; top: 50%; transform: translateY(-50%); color: var(--faint); }
.search-wrap .input { padding-left: 34px; }

.seg { display: inline-flex; padding: 3px; gap: 3px; border-radius: 11px; background: rgba(9, 14, 28, 0.7); border: 1px solid var(--line); }
.seg button {
  border: 0; background: transparent; color: var(--muted); font: inherit; font-size: 12.5px; font-weight: 600;
  padding: 7px 13px; border-radius: 8px; cursor: pointer; transition: background 0.15s, color 0.15s;
}
.seg button.active { background: rgba(79, 140, 255, 0.24); color: #fff; box-shadow: inset 0 0 0 1px rgba(79, 140, 255, 0.4); }

input[type="range"] {
  -webkit-appearance: none; appearance: none; width: 100%; height: 22px; background: transparent; cursor: pointer;
}
input[type="range"]::-webkit-slider-runnable-track {
  height: 6px; border-radius: 999px; background: linear-gradient(90deg, rgba(79, 140, 255, 0.85), rgba(34, 211, 238, 0.85));
}
input[type="range"]::-webkit-slider-thumb {
  -webkit-appearance: none; width: 18px; height: 18px; margin-top: -6px; border-radius: 50%;
  background: #fff; border: 3px solid var(--accent); box-shadow: 0 2px 8px rgba(2, 6, 23, 0.6);
}
input[type="range"]::-moz-range-track { height: 6px; border-radius: 999px; background: rgba(79, 140, 255, 0.8); }
input[type="range"]::-moz-range-thumb { width: 16px; height: 16px; border-radius: 50%; background: #fff; border: 3px solid var(--accent); }

/* ---------------- avatar ---------------- */

.avatar {
  width: 40px; height: 40px; border-radius: 12px; flex: 0 0 40px;
  display: grid; place-items: center; font-weight: 700; font-size: 14px; color: #06101f;
  background: linear-gradient(135deg, var(--accent-2), var(--accent));
}
.avatar.lg { width: 56px; height: 56px; border-radius: 16px; font-size: 19px; flex: 0 0 56px; }

/* ---------------- modal ---------------- */

.modal-backdrop {
  position: fixed; inset: 0; z-index: 60;
  background: rgba(3, 7, 18, 0.72); backdrop-filter: blur(6px);
  display: grid; place-items: center; padding: 22px;
  animation: fade 0.18s ease both;
}
.modal {
  width: min(880px, 100%); max-height: 88vh; overflow: auto;
  background: linear-gradient(180deg, #16203a, #0e1526);
  border: 1px solid var(--line-strong); border-radius: 18px;
  box-shadow: 0 40px 90px -40px #000; padding: 22px;
  animation: pop 0.22s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.modal-head { display: flex; align-items: flex-start; gap: 14px; margin-bottom: 16px; }
.modal-head h3 { font-size: 17px; }
.modal-close {
  margin-left: auto; background: rgba(148, 163, 184, 0.12); border: 1px solid var(--line);
  color: var(--muted); width: 32px; height: 32px; border-radius: 9px; cursor: pointer; display: grid; place-items: center;
}
.modal-close:hover { color: #fff; background: rgba(148, 163, 184, 0.22); }

/* ---------------- toasts ---------------- */

.toast-wrap { position: fixed; right: 20px; bottom: 20px; z-index: 90; display: flex; flex-direction: column; gap: 10px; width: min(360px, 90vw); }
.toast {
  display: flex; gap: 10px; align-items: flex-start;
  padding: 12px 14px; border-radius: 12px; font-size: 13px;
  background: linear-gradient(180deg, #1a2743, #131c30);
  border: 1px solid var(--line-strong); box-shadow: var(--shadow);
  animation: slideIn 0.24s ease both;
}
.toast.ok { border-color: rgba(52, 211, 153, 0.5); }
.toast.err { border-color: rgba(251, 113, 133, 0.5); }
.toast .ico { flex: 0 0 18px; margin-top: 1px; }
.toast.ok .ico { color: var(--good); }
.toast.err .ico { color: var(--bad); }
.toast.info .ico { color: var(--accent-2); }

/* ---------------- kanban (recruiter pipeline) ---------------- */

.kanban { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; }
.kanban-col { background: rgba(9, 14, 28, 0.6); border: 1px solid var(--line); border-radius: 13px; padding: 11px; min-height: 120px; }
.kanban-col h4 { font-size: 11px; text-transform: uppercase; letter-spacing: 0.12em; color: var(--faint); margin-bottom: 9px; display: flex; justify-content: space-between; }
.kanban-card {
  background: rgba(23, 32, 54, 0.9); border: 1px solid var(--line); border-radius: 10px;
  padding: 9px 10px; margin-bottom: 8px; font-size: 12.5px; transition: border-color 0.15s, transform 0.15s;
}
.kanban-card:hover { border-color: rgba(79, 140, 255, 0.45); transform: translateY(-1px); }
.kanban-card .meta { color: var(--faint); font-size: 11px; margin-top: 3px; }
.kanban-actions { display: flex; gap: 6px; margin-top: 7px; }

/* ---------------- quiz ---------------- */

.quiz-shell { max-width: 780px; margin: 0 auto; }
.quiz-progress { display: flex; gap: 5px; margin-bottom: 18px; }
.quiz-progress .seg-pip { height: 5px; flex: 1; border-radius: 999px; background: rgba(148, 163, 184, 0.18); }
.quiz-progress .seg-pip.done { background: linear-gradient(90deg, var(--accent), var(--accent-2)); }
.quiz-q { font-size: 19px; line-height: 1.45; letter-spacing: -0.01em; margin: 6px 0 4px; }
.band-list { display: flex; flex-direction: column; gap: 9px; margin-top: 18px; }
.band-btn {
  display: flex; align-items: center; gap: 12px; width: 100%; text-align: left;
  padding: 13px 15px; border-radius: 12px; cursor: pointer; font: inherit; font-size: 13.5px;
  background: rgba(9, 14, 28, 0.66); border: 1px solid var(--line-strong); color: var(--text);
  transition: border-color 0.15s, background 0.15s, transform 0.14s;
}
.band-btn:hover { border-color: rgba(79, 140, 255, 0.55); background: rgba(79, 140, 255, 0.1); transform: translateX(2px); }
.band-btn.sel {
  border-color: rgba(34, 211, 238, 0.7);
  background: linear-gradient(90deg, rgba(79, 140, 255, 0.24), rgba(34, 211, 238, 0.12));
  box-shadow: 0 0 0 3px rgba(79, 140, 255, 0.14);
}
.band-key {
  width: 26px; height: 26px; flex: 0 0 26px; border-radius: 8px; display: grid; place-items: center;
  font-size: 12px; font-weight: 700; background: rgba(148, 163, 184, 0.16); color: var(--muted);
}
.band-btn.sel .band-key { background: var(--accent-2); color: #06101f; }

/* ---------------- misc ---------------- */

.empty { text-align: center; padding: 34px 18px; color: var(--muted); }
.empty h4 { font-size: 14px; color: var(--text); margin-bottom: 6px; }

.skeleton {
  border-radius: 10px; height: 14px;
  background: linear-gradient(90deg, rgba(148, 163, 184, 0.1) 25%, rgba(148, 163, 184, 0.2) 37%, rgba(148, 163, 184, 0.1) 50%);
  background-size: 400% 100%; animation: shimmer 1.4s infinite;
}

.divider { height: 1px; background: var(--line); margin: 4px 0; }
.subtle { color: var(--muted); font-size: 12.5px; }
.faint { color: var(--faint); }
.num-lg { font-size: 22px; font-weight: 700; letter-spacing: -0.02em; font-variant-numeric: tabular-nums; }
.stack-8 { display: flex; flex-direction: column; gap: 8px; }
.stack-14 { display: flex; flex-direction: column; gap: 14px; }
.nowrap { white-space: nowrap; }
.truncate { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.link-btn { background: none; border: 0; color: var(--accent-2); font: inherit; cursor: pointer; padding: 0; }
.link-btn:hover { text-decoration: underline; }

@keyframes rise { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
@keyframes pop { from { opacity: 0; transform: scale(0.97) translateY(6px); } to { opacity: 1; transform: none; } }
@keyframes fade { from { opacity: 0; } to { opacity: 1; } }
@keyframes grow { from { transform: scaleX(0); } to { transform: scaleX(1); } }
@keyframes slideIn { from { opacity: 0; transform: translateX(20px); } to { opacity: 1; transform: none; } }
@keyframes shimmer { from { background-position: 100% 0; } to { background-position: 0 0; } }
@keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.35; } }
@keyframes spin { to { transform: rotate(360deg); } }
.spin { animation: spin 0.9s linear infinite; }

@media (max-width: 1080px) {
  .g-4 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .g-3 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 900px) {
  .shell { flex-direction: column; }
  .sidebar { width: 100%; flex: none; height: auto; position: static; border-right: 0; border-bottom: 1px solid var(--line); }
  .nav { flex-direction: row; flex-wrap: wrap; }
  .nav-label, .nav-foot { display: none; }
  .content { padding: 18px 16px 60px; }
  .g-2, .g-3, .g-4 { grid-template-columns: 1fr; }
  .span-2 { grid-column: span 1; }
  .topbar { padding: 12px 16px; }
}

/* ---------------- auth screen ---------------- */

.auth-shell { display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr); min-height: 100vh; }

.auth-aside {
  padding: 38px 40px;
  display: flex; flex-direction: column; gap: 26px;
  border-right: 1px solid var(--line);
  background:
    radial-gradient(700px 380px at 10% 0%, rgba(79, 140, 255, 0.22), transparent 65%),
    radial-gradient(600px 340px at 90% 100%, rgba(167, 139, 250, 0.18), transparent 65%);
}
.auth-title { font-size: 27px; line-height: 1.26; letter-spacing: -0.03em; max-width: 520px; }
.auth-list { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 11px; color: var(--muted); font-size: 13px; max-width: 480px; }
.auth-list li { display: flex; gap: 9px; align-items: flex-start; }
.auth-list svg { color: var(--good); margin-top: 2px; flex: 0 0 15px; }
.auth-demo { margin-top: auto; border-top: 1px solid var(--line); padding-top: 18px; max-width: 520px; }
.auth-demo-row {
  display: flex; align-items: center; gap: 10px; width: 100%;
  padding: 9px 11px; border-radius: 10px; font: inherit; font-size: 12px; color: var(--text);
  background: rgba(9, 14, 28, 0.6); border: 1px solid var(--line); cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}
.auth-demo-row:hover { border-color: rgba(79, 140, 255, 0.5); background: rgba(79, 140, 255, 0.1); }

.auth-main { display: grid; place-items: center; padding: 32px 28px; }
.auth-card { width: min(460px, 100%); padding: 26px; }
.auth-alert { display: flex; gap: 9px; align-items: flex-start; padding: 10px 12px; border-radius: 10px; font-size: 12.5px; margin-bottom: 14px; line-height: 1.5; }
.auth-alert.err { background: rgba(251, 113, 133, 0.12); border: 1px solid rgba(251, 113, 133, 0.45); color: #fecdd3; }
.auth-alert.info { background: rgba(34, 211, 238, 0.1); border: 1px solid rgba(34, 211, 238, 0.35); color: #bae6fd; }
.auth-alert svg { flex: 0 0 15px; margin-top: 1px; }

.boot { display: grid; place-items: center; min-height: 100vh; color: var(--muted); font-size: 13px; }

@media (max-width: 980px) {
  .auth-shell { grid-template-columns: 1fr; }
  .auth-aside { border-right: 0; border-bottom: 1px solid var(--line); padding: 26px; }
  .auth-title { font-size: 22px; }
}
```

---

## 29. `web/src/components/Icons.jsx`

```javascript
// One inline icon set, stroke-based, 1.7px - no icon font, no CDN.
const PATHS = {
  dashboard: 'M4 13h6V4H4v9Zm10 7h6v-9h-6v9ZM4 20h6v-4H4v4Zm10-11h6V4h-6v5Z',
  user: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm-8 8a8 8 0 0 1 16 0',
  quiz: 'M9 9a3 3 0 1 1 4.6 2.5c-.9.6-1.6 1.2-1.6 2.5M12 18h.01M4 4h16v16H4z',
  briefcase: 'M4 8h16v11H4zM9 8V6a3 3 0 0 1 6 0v2M4 13h16',
  chart: 'M4 20V10M10 20V4M16 20v-7M22 20H2',
  plus: 'M12 5v14M5 12h14',
  check: 'M20 6 9 17l-5-5',
  x: 'M18 6 6 18M6 6l12 12',
  download: 'M12 3v12m0 0 4-4m-4 4-4-4M4 21h16',
  search: 'M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16Zm10 2-4.3-4.3',
  arrowRight: 'M5 12h14m0 0-6-6m6 6-6 6',
  chevronLeft: 'M15 6l-6 6 6 6',
  chevronRight: 'M9 6l6 6-6 6',
  target: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Zm0-4a5 5 0 1 0 0-10 5 5 0 0 0 0 10Zm0-4a1 1 0 1 0 0-2 1 1 0 0 0 0 2Z',
  spark: 'M12 3v4m0 10v4M3 12h4m10 0h4M6 6l2.5 2.5M15.5 15.5 18 18M18 6l-2.5 2.5M8.5 15.5 6 18',
  clock: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Zm0-13v5l3.5 2',
  lock: 'M7 11h10a1 1 0 0 1 1 1v7a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1v-7a1 1 0 0 1 1-1Zm2 0V8a3 3 0 0 1 6 0v3',
  building: 'M4 21V6l7-3 7 3v15M9 21v-5h4v5M8 9h1m4 0h1M8 12h1m4 0h1',
  info: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Zm0-13h.01M11 12h1v5h1',
  alert: 'M12 9v4m0 4h.01M10.3 4.3 2.7 17a1.6 1.6 0 0 0 1.4 2.4h15.8a1.6 1.6 0 0 0 1.4-2.4L13.7 4.3a2 2 0 0 0-3.4 0Z',
  refresh: 'M3 12a9 9 0 0 1 15.5-6.2M21 12a9 9 0 0 1-15.5 6.2M18 3v4h-4M6 21v-4h4',
  trophy: 'M8 4h8v5a4 4 0 0 1-8 0V4Zm-3 2h3v2a3 3 0 0 1-3-3 3 3 0 0 1 0 0Zm14 0h-3v2a3 3 0 0 0 3-3ZM12 13v4m-3 3h6',
  file: 'M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8l-5-5Zm0 0v5h5',
  users: 'M16 20v-2a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v2M9.5 10a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7Zm11 10v-2a4 4 0 0 0-3-3.8M16.5 3.3a3.5 3.5 0 0 1 0 6.4',
  server: 'M4 5h16v5H4zM4 14h16v5H4zM7.5 7.5h.01M7.5 16.5h.01',
  bolt: 'M13 3 5 14h6l-1 7 8-11h-6l1-7Z',
  eye: 'M2 12s3.6-6 10-6 10 6 10 6-3.6 6-10 6-10-6-10-6Zm10 3a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z',
  logout: 'M15 21H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h9M16 17l5-5-5-5M21 12H9'
}

export default function Icon({ name, size = 18, className = '' }) {
  const path = PATHS[name] || PATHS.info
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      className={className}
      aria-hidden="true"
    >
      <path d={path} />
    </svg>
  )
}
```

---

## 30. `web/src/components/Charts.jsx`

```javascript
import { useEffect, useState } from 'react'

/* All charts are hand-rolled SVG so the app has zero chart dependencies and
   renders identically offline. Numbers animate in on mount. */

const TONE = {
  good: ['#10b981', '#34d399'],
  warn: ['#f59e0b', '#fbbf24'],
  bad: ['#f43f5e', '#fb7185'],
  violet: ['#7c3aed', '#a78bfa'],
  accent: ['#4f8cff', '#22d3ee']
}

export function Ring({ value = 0, size = 96, thickness = 9, tone = 'accent', label, caption }) {
  const [shown, setShown] = useState(0)
  useEffect(() => {
    const id = requestAnimationFrame(() => setShown(value))
    return () => cancelAnimationFrame(id)
  }, [value])
  const radius = (size - thickness) / 2
  const circumference = 2 * Math.PI * radius
  const [from, to] = TONE[tone] || TONE.accent
  const gradientId = `ring-${tone}-${size}`
  return (
    <div className="center" style={{ position: 'relative', width: size, height: size }}>
      <svg width={size} height={size} style={{ transform: 'rotate(-90deg)' }}>
        <defs>
          <linearGradient id={gradientId} x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor={from} />
            <stop offset="100%" stopColor={to} />
          </linearGradient>
        </defs>
        <circle cx={size / 2} cy={size / 2} r={radius} stroke="rgba(148,163,184,0.16)" strokeWidth={thickness} fill="none" />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          stroke={`url(#${gradientId})`}
          strokeWidth={thickness}
          strokeLinecap="round"
          fill="none"
          strokeDasharray={circumference}
          strokeDashoffset={circumference - (Math.min(100, shown) / 100) * circumference}
          style={{ transition: 'stroke-dashoffset 900ms cubic-bezier(0.22,1,0.36,1)' }}
        />
      </svg>
      <div style={{ position: 'absolute', textAlign: 'center' }}>
        <div style={{ fontSize: size * 0.26, fontWeight: 700, letterSpacing: '-0.03em' }}>
          {label ?? `${Math.round(value)}%`}
        </div>
        {caption ? <div style={{ fontSize: 10.5, color: 'var(--faint)' }}>{caption}</div> : null}
      </div>
    </div>
  )
}

export function Donut({ data = [], size = 132, thickness = 16 }) {
  const total = data.reduce((sum, item) => sum + item.value, 0) || 1
  const radius = (size - thickness) / 2
  const circumference = 2 * Math.PI * radius
  let offset = 0
  return (
    <div className="row" style={{ gap: 18 }}>
      <svg width={size} height={size} style={{ transform: 'rotate(-90deg)', flex: '0 0 auto' }}>
        {data.map((item) => {
          const length = (item.value / total) * circumference
          const circle = (
            <circle
              key={item.label}
              cx={size / 2}
              cy={size / 2}
              r={radius}
              fill="none"
              stroke={item.color}
              strokeWidth={thickness}
              strokeDasharray={`${length} ${circumference - length}`}
              strokeDashoffset={-offset}
              strokeLinecap="butt"
              style={{ transition: 'stroke-dasharray 800ms ease' }}
            />
          )
          offset += length
          return circle
        })}
        <circle cx={size / 2} cy={size / 2} r={radius - thickness} fill="rgba(9,14,28,0.72)" />
      </svg>
      <div className="stack-8 grow">
        {data.map((item) => (
          <div key={item.label} className="between" style={{ fontSize: 12.5 }}>
            <span className="row gap-sm">
              <span style={{ width: 9, height: 9, borderRadius: 3, background: item.color, display: 'inline-block' }} />
              <span className="subtle">{item.label}</span>
            </span>
            <strong>{item.value}</strong>
          </div>
        ))}
      </div>
    </div>
  )
}

export function Funnel({ items = [] }) {
  const max = Math.max(1, ...items.map((item) => item.count))
  return (
    <div className="stack-8">
      {items.map((item) => (
        <div key={item.stage} className="row" style={{ gap: 10 }}>
          <span className="subtle" style={{ width: 108, flex: '0 0 108px' }}>{item.stage}</span>
          <div className="bar-track" style={{ flex: 1, height: 22, borderRadius: 7, position: 'relative' }}>
            <div
              className="bar-fill"
              style={{
                width: `${Math.max(2, (item.count / max) * 100)}%`,
                height: '100%',
                borderRadius: 7,
                background: 'linear-gradient(90deg, rgba(79,140,255,.9), rgba(34,211,238,.85))'
              }}
            />
          </div>
          <strong className="num" style={{ width: 26, textAlign: 'right', flex: '0 0 26px' }}>{item.count}</strong>
        </div>
      ))}
    </div>
  )
}

export function HBars({ items = [], max, tone = 'accent', suffix = '' }) {
  const peak = max ?? Math.max(1, ...items.map((item) => item.value))
  return (
    <div className="stack-8">
      {items.map((item) => (
        <div key={item.label} className="row" style={{ gap: 10 }}>
          <span className="subtle truncate" style={{ width: 120, flex: '0 0 120px' }} title={item.label}>
            {item.label}
          </span>
          <div className="bar-track" style={{ flex: 1, height: 8 }}>
            <div
              className={`bar-fill ${item.tone || tone}`}
              style={{ width: `${Math.max(2, (item.value / peak) * 100)}%` }}
            />
          </div>
          <span className="num" style={{ width: 56, textAlign: 'right', flex: '0 0 56px', color: 'var(--muted)' }}>
            {item.display ?? `${item.value}${suffix}`}
          </span>
        </div>
      ))}
    </div>
  )
}

/** Column chart used for branch comparison. */
export function Columns({ items = [], height = 132, suffix = '' }) {
  const peak = Math.max(1, ...items.map((item) => item.value))
  return (
    <div style={{ display: 'flex', alignItems: 'flex-end', gap: 14, height, padding: '6px 2px 0' }}>
      {items.map((item) => (
        <div key={item.label} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 7 }}>
          <div style={{ fontSize: 11.5, color: 'var(--muted)' }}>{item.value}{suffix}</div>
          <div
            style={{
              width: '100%',
              maxWidth: 54,
              height: `${Math.max(6, (item.value / peak) * (height - 46))}px`,
              borderRadius: '8px 8px 4px 4px',
              background: `linear-gradient(180deg, ${TONE[item.tone || 'accent'][1]}, ${TONE[item.tone || 'accent'][0]})`,
              animation: 'grow 0.7s ease both',
              transformOrigin: 'bottom',
              transition: 'height 600ms cubic-bezier(0.22,1,0.36,1)'
            }}
          />
          <div style={{ fontSize: 11.5, color: 'var(--faint)' }}>{item.label}</div>
        </div>
      ))}
    </div>
  )
}
```

---

## 31. `web/src/components/Ui.jsx`

```javascript
import Icon from './Icons.jsx'
import { statusTone, tierClass } from '../api'

export function Card({ title, sub, right, children, className = '', flush = false, style }) {
  return (
    <section className={`card ${flush ? 'flush' : ''} ${className}`} style={style}>
      {(title || right) && (
        <div className="card-head" style={flush ? { padding: '16px 18px 0' } : undefined}>
          <div>
            {title ? <h3 className="card-title">{title}</h3> : null}
            {sub ? <div className="card-sub">{sub}</div> : null}
          </div>
          <span className="spacer" />
          {right}
        </div>
      )}
      {children}
    </section>
  )
}

export function Stat({ label, value, hint, icon, tone = 'accent' }) {
  return (
    <div className="card kpi">
      <span className="kpi-ico" style={{ color: `var(--${tone === 'accent' ? 'accent-2' : tone})` }}>
        <Icon name={icon} size={17} />
      </span>
      <span className="kpi-label">{label}</span>
      <span className="kpi-value">{value}</span>
      {hint ? <span className="kpi-hint">{hint}</span> : null}
    </div>
  )
}

export function TierChip({ tier }) {
  return <span className={`chip ${tierClass(tier)}`}>{tier}</span>
}

export function StatusChip({ code, label }) {
  return <span className={`chip ${statusTone(code)}`}>{label}</span>
}

export function SkillBar({ name, level, tone, right }) {
  const computed = tone || (level >= 75 ? 'good' : level >= 50 ? 'warn' : 'bad')
  return (
    <div className="skill-row">
      <span className="name" title={name}>{name}</span>
      <span className="bar-track">
        <span className={`bar-fill ${computed}`} style={{ display: 'block', width: `${Math.max(2, level)}%` }} />
      </span>
      <span className="val">{right ?? level}</span>
    </div>
  )
}

export function Modal({ title, sub, onClose, children, footer, width }) {
  return (
    <div className="modal-backdrop" onClick={onClose} role="dialog" aria-modal="true">
      <div className="modal" style={width ? { width } : undefined} onClick={(event) => event.stopPropagation()}>
        <div className="modal-head">
          <div>
            <h3>{title}</h3>
            {sub ? <div className="card-sub">{sub}</div> : null}
          </div>
          <button className="modal-close" onClick={onClose} aria-label="Close">
            <Icon name="x" size={16} />
          </button>
        </div>
        {children}
        {footer ? <div className="row" style={{ marginTop: 18, justifyContent: 'flex-end' }}>{footer}</div> : null}
      </div>
    </div>
  )
}

export function Toasts({ items, onDismiss }) {
  return (
    <div className="toast-wrap">
      {items.map((item) => (
        <div key={item.id} className={`toast ${item.type}`} onClick={() => onDismiss(item.id)} role="status">
          <span className="ico">
            <Icon name={item.type === 'ok' ? 'check' : item.type === 'err' ? 'alert' : 'info'} size={17} />
          </span>
          <span>{item.message}</span>
        </div>
      ))}
    </div>
  )
}

export function Spinner({ label = 'Loading…' }) {
  return (
    <div className="row" style={{ gap: 10, color: 'var(--muted)', fontSize: 13 }}>
      <span className="spin" style={{ display: 'inline-flex' }}>
        <Icon name="refresh" size={16} />
      </span>
      {label}
    </div>
  )
}

export function Empty({ icon = 'info', title, text, action }) {
  return (
    <div className="empty">
      <div className="center" style={{ marginBottom: 10, color: 'var(--faint)' }}>
        <Icon name={icon} size={26} />
      </div>
      <h4>{title}</h4>
      {text ? <p className="subtle">{text}</p> : null}
      {action ? <div style={{ marginTop: 14 }}>{action}</div> : null}
    </div>
  )
}

export function LoadingCard({ lines = 4 }) {
  return (
    <div className="card stack-14">
      <div className="skeleton" style={{ width: '35%', height: 16 }} />
      {Array.from({ length: lines }).map((_, index) => (
        <div key={index} className="skeleton" style={{ width: `${90 - index * 9}%` }} />
      ))}
    </div>
  )
}
```

---

## 32. `web/src/App.jsx`

```javascript
import { useCallback, useEffect, useMemo, useState } from 'react'
import Icon from './components/Icons.jsx'
import { Toasts } from './components/Ui.jsx'
import { apiGet, apiPost, initials, loadToken, setToken } from './api'
import Auth from './pages/Auth.jsx'
import Dashboard from './pages/Dashboard.jsx'
import Student from './pages/Student.jsx'
import Assessment from './pages/Assessment.jsx'
import Recruiter from './pages/Recruiter.jsx'
import Officer from './pages/Officer.jsx'

const ROUTES = {
  dashboard: {
    label: 'Overview',
    icon: 'dashboard',
    title: 'Placement command centre',
    sub: 'Cohort readiness, skill demand and the hiring funnel in one view'
  },
  student: {
    label: 'Student portal',
    icon: 'user',
    title: 'Student portal',
    sub: 'Skill profile, ranked matches, explainable gap analysis and applications'
  },
  assessment: {
    label: 'Skill assessment',
    icon: 'quiz',
    title: 'Skill assessment',
    sub: 'Three role-aligned question sets that write straight into the skill profile'
  },
  recruiter: {
    label: 'Industry',
    icon: 'briefcase',
    title: 'Industry portal',
    sub: 'Post openings, see explainable shortlists and run the hiring pipeline'
  },
  officer: {
    label: 'Institution',
    icon: 'chart',
    title: 'Placement officer dashboard',
    sub: 'Branch readiness, skill-shortage heatmap, funnel and exportable reports'
  }
}

const NAV_BY_ROLE = {
  STUDENT: ['student', 'assessment'],
  RECRUITER: ['recruiter'],
  OFFICER: ['dashboard', 'officer', 'student']
}

export default function App() {
  const [session, setSession] = useState(null)
  const [booting, setBooting] = useState(true)
  const [notice, setNotice] = useState('')
  const [route, setRoute] = useState('student')
  const [students, setStudents] = useState([])
  const [opportunities, setOpportunities] = useState([])
  const [pickRoll, setPickRoll] = useState('')
  const [toasts, setToasts] = useState([])

  const toast = useCallback((message, type = 'info') => {
    const id = Date.now() + Math.random()
    setToasts((current) => [...current, { id, message, type }])
    setTimeout(() => setToasts((current) => current.filter((item) => item.id !== id)), 4200)
  }, [])

  const dismiss = useCallback((id) => {
    setToasts((current) => current.filter((item) => item.id !== id))
  }, [])

  const signOut = useCallback(async (message = '') => {
    try {
      await apiPost('/api/auth/logout', {})
    } catch (error) {
      /* token may already be gone - nothing to do */
    }
    setToken('')
    setSession(null)
    setStudents([])
    setOpportunities([])
    setPickRoll('')
    setNotice(message)
  }, [])

  const onAuthed = useCallback((data, registered = false) => {
    setToken(data.token)
    setSession(data)
    setNotice('')
    setRoute(NAV_BY_ROLE[data.roleCode]?.[0] || 'student')
    if (registered) {
      toast(
        data.createdStudentProfile
          ? `Account created. A student profile for ${data.rollNo} is ready — take the assessment to calibrate it.`
          : `Welcome, ${data.name}!`,
        'ok'
      )
    }
  }, [toast])

  /* restore a previous session on reload */
  useEffect(() => {
    const existing = loadToken()
    if (!existing) {
      setBooting(false)
      return
    }
    apiGet('/api/auth/me')
      .then((me) => {
        setSession(me)
        setRoute(NAV_BY_ROLE[me.roleCode]?.[0] || 'student')
      })
      .catch(() => setToken(''))
      .finally(() => setBooting(false))
  }, [])

  /* role-scoped context: officer sees the cohort, a student sees only themselves */
  const loadContext = useCallback(async () => {
    if (!session) return
    try {
      if (session.roleCode === 'OFFICER') {
        const data = await apiGet('/api/students')
        setStudents(data.students || [])
        setOpportunities(data.opportunities || [])
        setPickRoll((current) => current || data.students?.[0]?.roll || '')
      } else if (session.roleCode === 'STUDENT') {
        const [profile, postings] = await Promise.all([
          apiGet(`/api/students/${session.rollNo}`),
          apiGet('/api/opportunities')
        ])
        setStudents([profile])
        setOpportunities(postings.opportunities || [])
        setPickRoll(session.rollNo)
      } else {
        const postings = await apiGet('/api/opportunities')
        setOpportunities(postings.opportunities || [])
        setStudents([])
      }
    } catch (error) {
      if (error.status === 401) {
        signOut('Your session expired. Please sign in again.')
      } else {
        toast(error.message, 'err')
      }
    }
  }, [session, signOut, toast])

  useEffect(() => {
    loadContext()
  }, [loadContext])

  const nav = useMemo(
    () => (session ? (NAV_BY_ROLE[session.roleCode] || []).map((id) => ({ id, ...ROUTES[id] })) : []),
    [session]
  )

  const active = ROUTES[route] || ROUTES.student
  const activeRoll = session?.roleCode === 'STUDENT' ? session.rollNo : pickRoll

  const applicationCount =
    session?.roleCode === 'STUDENT'
      ? students[0]?.applicationCount || 0
      : session?.roleCode === 'RECRUITER'
        ? opportunities.reduce((sum, item) => sum + (item.applications || 0), 0)
        : students.reduce((sum, item) => sum + (item.applicationCount || 0), 0)

  if (booting) {
    return (
      <div className="boot">
        <div className="row gap-sm">
          <span className="spin" style={{ display: 'inline-flex' }}>
            <Icon name="refresh" size={16} />
          </span>
          Starting SkillBridge…
        </div>
      </div>
    )
  }

  if (!session) {
    return (
      <>
        <Auth onAuthed={onAuthed} notice={notice} />
        <Toasts items={toasts} onDismiss={dismiss} />
      </>
    )
  }

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark">
            <Icon name="bolt" size={20} />
          </span>
          <div>
            <div className="brand-name">SkillBridge</div>
            <div className="brand-sub">SIH26044 · Portal</div>
          </div>
        </div>

        <div className="card tight" style={{ background: 'rgba(79,140,255,0.08)', borderColor: 'rgba(79,140,255,0.24)' }}>
          <div className="row gap-sm">
            <span className="avatar" style={{ width: 34, height: 34, flex: '0 0 34px', borderRadius: 10, fontSize: 12 }}>
              {initials(session.name)}
            </span>
            <div className="grow" style={{ minWidth: 0 }}>
              <div className="truncate" style={{ fontSize: 12.5, fontWeight: 650 }}>{session.name}</div>
              <div className="faint truncate" style={{ fontSize: 10.5 }}>{session.email}</div>
            </div>
          </div>
          <div className="row gap-sm" style={{ marginTop: 9 }}>
            <span className="chip accent">{session.role}</span>
            {session.organization ? <span className="chip plain truncate">{session.organization}</span> : null}
          </div>
        </div>

        <nav className="nav">
          <div className="nav-label">Your workspace</div>
          {nav.map((item) => (
            <button
              key={item.id}
              className={`nav-item ${route === item.id ? 'active' : ''}`}
              onClick={() => setRoute(item.id)}
            >
              <Icon name={item.icon} size={18} />
              {item.label}
            </button>
          ))}
        </nav>

        <div className="nav-spacer" />

        <div className="card tight">
          <div className="row gap-sm" style={{ marginBottom: 6 }}>
            <Icon name="users" size={15} />
            <strong style={{ fontSize: 12.5 }}>
              {session.roleCode === 'STUDENT'
                ? 'Your profile'
                : session.roleCode === 'RECRUITER'
                  ? `${new Set(opportunities.map((item) => item.id)).size} postings`
                  : `${students.length} students`}
            </strong>
          </div>
          <div className="subtle" style={{ fontSize: 11.5 }}>
            {session.roleCode === 'STUDENT'
              ? `${Math.round(students[0]?.avgSkill || 0)}/100 average skill · ${applicationCount} applications`
              : session.roleCode === 'RECRUITER'
                ? `${applicationCount} applications received`
                : `${opportunities.length} postings · ${applicationCount} applications`}
          </div>
        </div>

        <button className="btn btn-sm btn-ghost" style={{ width: '100%' }} onClick={() => signOut('')}>
          <Icon name="logout" size={15} /> Sign out
        </button>

        <div className="nav-foot">
          Java 21 REST API + React 18<br />
          Bearer tokens · PBKDF2 hashes<br />
          Smart India Hackathon 2026
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div>
            <h1>{active.title}</h1>
            <div className="sub">{active.sub}</div>
          </div>

          <div className="topbar-right">
            <span className="pill-live">
              <span className="dot" /> {session.role} session
            </span>

            {session.roleCode === 'OFFICER' && route === 'student' && students.length > 0 && (
              <label className="row" style={{ gap: 8 }}>
                <span className="subtle" style={{ fontSize: 11.5 }}>Viewing</span>
                <select className="select" style={{ width: 250 }} value={pickRoll} onChange={(event) => setPickRoll(event.target.value)}>
                  {students.map((student) => (
                    <option key={student.roll} value={student.roll}>
                      {student.name} · {student.roll} · {student.branch}
                    </option>
                  ))}
                </select>
              </label>
            )}

            <button className="btn btn-ghost btn-sm" onClick={loadContext} title="Reload from the Java API">
              <Icon name="refresh" size={15} /> Refresh
            </button>
          </div>
        </header>

        <div className="content">
          {route === 'dashboard' ? (
            <Dashboard students={students} opportunities={opportunities} toast={toast} go={setRoute} />
          ) : route === 'student' ? (
            <Student
              roll={activeRoll}
              students={students}
              toast={toast}
              go={setRoute}
              refreshStudents={loadContext}
            />
          ) : route === 'assessment' ? (
            <Assessment
              roll={activeRoll}
              students={students}
              toast={toast}
              go={setRoute}
              refreshStudents={loadContext}
            />
          ) : route === 'recruiter' ? (
            <Recruiter
              opportunities={opportunities}
              toast={toast}
              refreshStudents={loadContext}
              lockedOrg={session.roleCode === 'RECRUITER' ? session.organization : ''}
            />
          ) : (
            <Officer toast={toast} go={setRoute} refreshStudents={loadContext} />
          )}
        </div>
      </main>

      <Toasts items={toasts} onDismiss={dismiss} />
    </div>
  )
}
```

---

## 33. `web/src/pages/Auth.jsx`

```javascript
import { useState } from 'react'
import Icon from '../components/Icons.jsx'
import { apiPost } from '../api'

const ROLE_TABS = [
  { code: 'STUDENT', label: 'Student', hint: 'Roll number is your password' },
  { code: 'RECRUITER', label: 'Recruiter', hint: 'Staff ID is your password' },
  { code: 'OFFICER', label: 'Placement cell', hint: 'Staff ID is your password' }
]

const DEMO = [
  { role: 'Student', email: 'aarav.mehta@student.skillbridge.edu', password: '21CSE001' },
  { role: 'Recruiter', email: 'hr@ayurtech.example', password: 'AYUR-301' },
  { role: 'Placement Officer', email: 'tpo@skillbridge.edu', password: 'TPO-9001' }
]

const BRANCHES = ['CSE', 'IT', 'AIML', 'ECE', 'MECH', 'CIVIL']

export default function Auth({ onAuthed, notice }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({
    email: '',
    password: '',
    name: '',
    rollNo: '',
    role: 'STUDENT',
    organization: '',
    branch: 'CSE',
    cgpa: 7.5
  })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const set = (patch) => setForm((current) => ({ ...current, ...patch }))

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const payload =
        mode === 'login'
          ? { email: form.email, password: form.password }
          : {
              name: form.name,
              email: form.email,
              rollNo: form.rollNo,
              role: form.role,
              organization: form.organization,
              branch: form.branch,
              cgpa: Number(form.cgpa)
            }
      const session = await apiPost(`/api/auth/${mode}`, payload)
      onAuthed(session)
    } catch (apiError) {
      setError(apiError.message)
    } finally {
      setBusy(false)
    }
  }

  const fill = (demo) => {
    setMode('login')
    setError('')
    set({ email: demo.email, password: demo.password })
  }

  return (
    <div className="auth-shell">
      <aside className="auth-aside">
        <div className="brand">
          <span className="brand-mark">
            <Icon name="bolt" size={20} />
          </span>
          <div>
            <div className="brand-name">SkillBridge</div>
            <div className="brand-sub">SIH26044 · Portal</div>
          </div>
        </div>

        <div>
          <h1 className="auth-title">One skill-exchange layer for students, industry and the institution.</h1>
          <p className="subtle" style={{ marginTop: 10, maxWidth: 460 }}>
            Sign in to see your explainable match score, take a skill assessment, publish an opening, or read the
            placement cell's readiness analytics — each role sees only what it should.
          </p>
        </div>

        <ul className="auth-list">
          <li><Icon name="check" size={15} /> Weighted, explainable skill matching</li>
          <li><Icon name="check" size={15} /> Roll number as password — hashed with PBKDF2, never stored in plain text</li>
          <li><Icon name="check" size={15} /> Bearer-token sessions, 12-hour expiry</li>
          <li><Icon name="check" size={15} /> MongoDB user store with an automatic file fallback</li>
        </ul>

        <div className="auth-demo">
          <div className="section-title" style={{ marginBottom: 8 }}>Demo accounts — click to fill</div>
          <div className="stack-8">
            {DEMO.map((demo) => (
              <button key={demo.email} className="auth-demo-row" onClick={() => fill(demo)} type="button">
                <span className="chip accent">{demo.role}</span>
                <span className="grow truncate" style={{ textAlign: 'left' }}>
                  {demo.email}
                  <span className="faint"> / {demo.password}</span>
                </span>
                <Icon name="arrowRight" size={14} />
              </button>
            ))}
          </div>
        </div>
      </aside>

      <main className="auth-main">
        <form className="card auth-card" onSubmit={submit}>
          <div className="seg" style={{ width: '100%', marginBottom: 18 }}>
            <button
              type="button"
              className={mode === 'login' ? 'active' : ''}
              style={{ flex: 1 }}
              onClick={() => {
                setMode('login')
                setError('')
              }}
            >
              Sign in
            </button>
            <button
              type="button"
              className={mode === 'register' ? 'active' : ''}
              style={{ flex: 1 }}
              onClick={() => {
                setMode('register')
                setError('')
              }}
            >
              Register
            </button>
          </div>

          <h2 style={{ fontSize: 19, marginBottom: 4 }}>
            {mode === 'login' ? 'Welcome back' : 'Create your account'}
          </h2>
          <p className="subtle" style={{ fontSize: 12.5, marginBottom: 18 }}>
            {mode === 'login'
              ? 'Use your registered email and your roll number / staff ID as the password.'
              : 'Your password is your roll number (students) or staff ID (recruiters & placement cell).'}
          </p>

          {notice ? (
            <div className="auth-alert info">
              <Icon name="info" size={15} /> {notice}
            </div>
          ) : null}
          {error ? (
            <div className="auth-alert err">
              <Icon name="alert" size={15} /> {error}
            </div>
          ) : null}

          {mode === 'register' && (
            <>
              <div className="field" style={{ marginBottom: 12 }}>
                <label>Full name</label>
                <input
                  className="input"
                  value={form.name}
                  onChange={(event) => set({ name: event.target.value })}
                  placeholder="Rahul Verma"
                  required
                />
              </div>

              <div className="field" style={{ marginBottom: 12 }}>
                <label>I am a…</label>
                <div className="row wrap gap-sm">
                  {ROLE_TABS.map((tab) => (
                    <button
                      key={tab.code}
                      type="button"
                      className={`btn btn-sm ${form.role === tab.code ? 'btn-primary' : ''}`}
                      onClick={() => set({ role: tab.code })}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
                <span className="faint" style={{ fontSize: 11 }}>
                  {ROLE_TABS.find((tab) => tab.code === form.role)?.hint}
                </span>
              </div>

              {form.role === 'RECRUITER' && (
                <div className="field" style={{ marginBottom: 12 }}>
                  <label>Company name</label>
                  <input
                    className="input"
                    value={form.organization}
                    onChange={(event) => set({ organization: event.target.value })}
                    placeholder="AyurTech AI Labs"
                    required
                  />
                </div>
              )}

              {form.role === 'STUDENT' && (
                <div className="grid g-2" style={{ marginBottom: 12 }}>
                  <div className="field">
                    <label>Branch</label>
                    <select className="select" value={form.branch} onChange={(event) => set({ branch: event.target.value })}>
                      {BRANCHES.map((branch) => (
                        <option key={branch} value={branch}>{branch}</option>
                      ))}
                    </select>
                  </div>
                  <div className="field">
                    <label>CGPA</label>
                    <input
                      className="input"
                      type="number"
                      step="0.1"
                      min="0"
                      max="10"
                      value={form.cgpa}
                      onChange={(event) => set({ cgpa: event.target.value })}
                    />
                  </div>
                </div>
              )}
            </>
          )}

          <div className="field" style={{ marginBottom: 12 }}>
            <label>Email</label>
            <input
              className="input"
              type="email"
              value={form.email}
              onChange={(event) => set({ email: event.target.value })}
              placeholder="you@college.edu"
              autoComplete="username"
              required
            />
          </div>

          {mode === 'login' ? (
            <div className="field" style={{ marginBottom: 18 }}>
              <label>Password (your roll number / staff ID)</label>
              <input
                className="input"
                type="password"
                value={form.password}
                onChange={(event) => set({ password: event.target.value })}
                placeholder="21CSE001"
                autoComplete="current-password"
                required
              />
            </div>
          ) : (
            <div className="field" style={{ marginBottom: 18 }}>
              <label>Roll number / staff ID (this becomes your password)</label>
              <input
                className="input"
                value={form.rollNo}
                onChange={(event) => set({ rollNo: event.target.value })}
                placeholder="21CSE099"
                required
              />
              {form.role === 'STUDENT' && (
                <span className="faint" style={{ fontSize: 11 }}>
                  New roll numbers get a fresh student profile that you can calibrate with the assessment.
                </span>
              )}
            </div>
          )}

          <button className="btn btn-primary" style={{ width: '100%' }} disabled={busy} type="submit">
            {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
            <Icon name="arrowRight" size={16} />
          </button>

          <p className="faint" style={{ fontSize: 11, marginTop: 14, lineHeight: 1.6 }}>
            Passwords are stored as PBKDF2-HMAC-SHA256 hashes (120 000 iterations, per-user salt). This is a
            hackathon prototype — for production you would add email verification and a real password policy.
          </p>
        </form>
      </main>
    </div>
  )
}
```

---

## 34. `web/src/pages/Dashboard.jsx`

```javascript
import { useEffect, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, Stat, TierChip } from '../components/Ui.jsx'
import { Columns, Donut, Funnel, HBars, Ring } from '../components/Charts.jsx'
import { apiGet, money, scoreTone } from '../api'

export default function Dashboard({ students, opportunities, toast, go }) {
  const [overview, setOverview] = useState(null)
  const [drive, setDrive] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let alive = true
    setLoading(true)
    apiGet(`/api/analytics/overview${drive ? `?drive=${drive}` : ''}`)
      .then((data) => {
        if (!alive) return
        setOverview(data)
        if (!drive && data.drive?.id) setDrive(data.drive.id)
      })
      .catch((error) => toast(error.message, 'err'))
      .finally(() => alive && setLoading(false))
    return () => {
      alive = false
    }
  }, [drive, toast])

  if (loading && !overview) {
    return (
      <div className="grid g-2">
        <LoadingCard lines={5} />
        <LoadingCard lines={5} />
      </div>
    )
  }
  if (!overview) return <Empty title="No data yet" text="Seed the demo dataset or post an opportunity first." />

  const tiers = overview.tiers || {}
  const tierData = [
    { label: 'Ready', value: tiers['Ready'] || 0, color: '#34d399' },
    { label: 'Almost Ready', value: tiers['Almost Ready'] || 0, color: '#fbbf24' },
    { label: 'Needs Work', value: tiers['Needs Work'] || 0, color: '#fb7185' }
  ]
  const cohortTone = scoreTone(overview.cohortAverage)

  return (
    <>
      <section className="hero">
        <div className="hero-row">
          <div className="grow">
            <div className="row gap-sm" style={{ marginBottom: 10 }}>
              <span className="chip accent">
                <Icon name="target" size={13} /> SIH26044 · Ministry of Ayush
              </span>
              <span className="chip plain">Smart Automation</span>
            </div>
            <h2>Skills mapped. Gaps quantified. Offers explained.</h2>
            <p>
              Every score you see is a weighted comparison of a student's assessed skills against the industry
              benchmark of a live posting. No black box: each match ships with the per-skill evidence behind it.
            </p>
            <div className="hero-actions">
              <button className="btn btn-primary" onClick={() => go('student')}>
                <Icon name="user" size={16} /> Open student portal
              </button>
              <button className="btn" onClick={() => go('assessment')}>
                <Icon name="quiz" size={16} /> Take the assessment
              </button>
              <button className="btn btn-ghost" onClick={() => go('officer')}>
                <Icon name="chart" size={16} /> Institution dashboard
              </button>
            </div>
          </div>
          <div className="center" style={{ gap: 8 }}>
            <Ring value={overview.cohortAverage} size={126} thickness={11} tone={cohortTone} />
            <span className="subtle" style={{ fontSize: 11.5 }}>Cohort readiness · {overview.drive?.id}</span>
          </div>
        </div>
      </section>

      <div className="grid g-4">
        <Stat label="Students tracked" value={students.length} hint="across 4 branches" icon="users" />
        <Stat label="Open postings" value={overview.totals?.openPostings ?? 0} hint={`${overview.totals?.postings ?? 0} total`} icon="briefcase" />
        <Stat label="Applications" value={overview.totals?.applications ?? 0} hint={`${overview.conversion}% reaching interview+`} icon="file" />
        <Stat
          label="Cohort readiness"
          value={`${overview.cohortAverage}%`}
          hint={`vs ${overview.drive?.title ?? 'focus drive'}`}
          icon="target"
          tone={cohortTone === 'good' ? 'good' : cohortTone === 'warn' ? 'warn' : 'bad'}
        />
      </div>

      <div className="grid g-3">
        <Card title="Readiness tiers" sub="Who can be interviewed today">
          <Donut data={tierData} />
          <div className="divider" style={{ margin: '14px 0' }} />
          <div className="subtle" style={{ fontSize: 12 }}>
            Ready ≥ 80% · Almost Ready ≥ 60% · below that needs intervention before the drive.
          </div>
        </Card>

        <Card
          title="Branch comparison"
          sub="Average readiness against the focus drive"
          right={
            <select className="select" style={{ width: 190 }} value={drive} onChange={(event) => setDrive(event.target.value)}>
              {(overview.drives || []).map((item) => (
                <option key={item.id} value={item.id}>
                  {item.id} · {item.title.slice(0, 24)}
                </option>
              ))}
            </select>
          }
        >
          <Columns
            items={(overview.branches || []).map((branch) => ({
              label: branch.branch,
              value: branch.avgReadiness,
              tone: scoreTone(branch.avgReadiness)
            }))}
            suffix="%"
          />
        </Card>

        <Card title="Skill shortage heatmap" sub="Average points short of the benchmark">
          <HBars
            items={(overview.shortages || []).map((shortage) => ({
              label: shortage.skill,
              value: shortage.avgDeficit,
              tone: shortage.avgDeficit > 15 ? 'bad' : shortage.avgDeficit > 7 ? 'warn' : 'good',
              display: `+${shortage.avgDeficit}`
            }))}
          />
          <div className="divider" style={{ margin: '14px 0' }} />
          <div className="subtle" style={{ fontSize: 12 }}>
            High deficit + many students short = the next workshop the placement cell should fund.
          </div>
        </Card>
      </div>

      <div className="grid g-2">
        <Card title={`Top candidates for ${overview.drive?.id ?? ''}`} sub="Ranked by weighted skill match">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Student</th>
                  <th>Branch</th>
                  <th>Match</th>
                  <th>Why</th>
                </tr>
              </thead>
              <tbody>
                {(overview.topStudents || []).map((student, index) => (
                  <tr key={student.roll}>
                    <td className="faint">{index + 1}</td>
                    <td>
                      <div className="who" style={{ fontWeight: 600 }}>{student.name}</div>
                      <div className="faint mono">{student.roll}</div>
                    </td>
                    <td>{student.branch}</td>
                    <td>
                      <div className="row gap-sm nowrap">
                        <strong className="num">{student.score}%</strong>
                        <TierChip tier={student.tier} />
                      </div>
                      <span className="bar-track" style={{ display: 'block', marginTop: 5, height: 5 }}>
                        <span
                          className={`bar-fill ${scoreTone(student.score)}`}
                          style={{ display: 'block', width: `${student.score}%` }}
                        />
                      </span>
                    </td>
                    <td className="subtle">{student.reason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>

        <div className="stack-14">
          <Card title="Hiring funnel" sub={`${overview.conversion}% of applications reach interview or better`}>
            <Funnel items={overview.funnel || []} />
          </Card>

          <Card
            title="Live postings"
            sub={`${opportunities.length} shared by industry`}
            right={
              <button className="btn btn-sm btn-ghost" onClick={() => go('recruiter')}>
                Open industry portal <Icon name="arrowRight" size={14} />
              </button>
            }
          >
            <div className="stack-8">
              {opportunities.slice(0, 4).map((opportunity) => (
                <div key={opportunity.id} className="between" style={{ gap: 12 }}>
                  <div className="grow" style={{ minWidth: 0 }}>
                    <div style={{ fontSize: 13, fontWeight: 600 }} className="truncate">
                      {opportunity.title}
                    </div>
                    <div className="faint" style={{ fontSize: 11.5 }}>
                      {opportunity.organization} · {opportunity.location} · {money(opportunity.stipend)}
                    </div>
                  </div>
                  <span className="chip plain">{opportunity.requirements.length} skills</span>
                  <span className={`chip ${opportunity.open ? 'good' : 'bad'}`}>{opportunity.open ? 'Open' : 'Closed'}</span>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>
    </>
  )
}
```

---

## 35. `web/src/pages/Student.jsx`

```javascript
import { useCallback, useEffect, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, Modal, SkillBar, StatusChip, TierChip } from '../components/Ui.jsx'
import { Ring } from '../components/Charts.jsx'
import { apiGet, apiPost, initials, money, scoreTone } from '../api'

export default function Student({ roll, students, toast, go, refreshStudents }) {
  const [profile, setProfile] = useState(null)
  const [matches, setMatches] = useState([])
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [detail, setDetail] = useState(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [simSkill, setSimSkill] = useState('')
  const [simLevel, setSimLevel] = useState(80)
  const [simResult, setSimResult] = useState(null)
  const [busy, setBusy] = useState('')

  const load = useCallback(async () => {
    if (!roll) return
    setLoading(true)
    try {
      const [student, matchData, applicationData] = await Promise.all([
        apiGet(`/api/students/${roll}`),
        apiGet(`/api/students/${roll}/matches`),
        apiGet(`/api/students/${roll}/applications`)
      ])
      setProfile(student)
      setMatches((matchData.matches || []).slice().sort((a, b) => b.score - a.score))
      setApplications(applicationData.applications || [])
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setLoading(false)
    }
  }, [roll, toast])

  useEffect(() => {
    load()
  }, [load])

  const openDetail = async (opportunityId) => {
    setDetailLoading(true)
    setSimResult(null)
    try {
      const data = await apiGet(`/api/students/${roll}/match/${opportunityId}`)
      setDetail(data)
      setSimSkill(data.gaps?.[0]?.skill || '')
      setSimLevel(Math.max(50, data.gaps?.[0]?.required || 70))
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setDetailLoading(false)
    }
  }

  const apply = async (opportunityId) => {
    setBusy(opportunityId)
    try {
      const data = await apiPost(`/api/students/${roll}/apply`, { opportunityId })
      toast(`Application #${data.application.id} submitted to ${opportunityId}`, 'ok')
      await load()
      refreshStudents?.()
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setBusy('')
    }
  }

  const simulate = async () => {
    if (!detail || !simSkill) return
    try {
      const data = await apiPost(`/api/students/${roll}/whatif`, {
        opportunityId: detail.opportunityId,
        skill: simSkill,
        level: Number(simLevel)
      })
      setSimResult(data)
    } catch (error) {
      toast(error.message, 'err')
    }
  }

  if (loading && !profile) {
    return (
      <div className="grid g-2">
        <LoadingCard lines={6} />
        <LoadingCard lines={6} />
      </div>
    )
  }
  if (!profile) return <Empty title="Pick a student" text="No student selected in the top bar." />

  const employabilityTone = scoreTone(profile.employability)
  const appliedCount = applications.length

  return (
    <>
      <div className="grid g-3" style={{ alignItems: 'start' }}>
        <Card className="span-2">
          <div className="row gap-lg wrap">
            <span className="avatar lg">{initials(profile.name)}</span>
            <div className="grow">
              <h2 style={{ fontSize: 20 }}>{profile.name}</h2>
              <div className="subtle">
                {profile.roll} · {profile.branch} · CGPA {profile.cgpa} · graduating {profile.year}
              </div>
              <div className="row wrap gap-sm" style={{ marginTop: 10 }}>
                {(profile.certifications || []).map((certification) => (
                  <span key={certification} className="chip good">
                    <Icon name="check" size={12} /> {certification}
                  </span>
                ))}
                {(profile.certifications || []).length === 0 && <span className="chip plain">no verified certifications yet</span>}
              </div>
            </div>
            <div className="center" style={{ gap: 6 }}>
              <Ring value={profile.employability} size={104} thickness={10} tone={employabilityTone} />
              <span className="subtle" style={{ fontSize: 11 }}>employability index</span>
            </div>
          </div>

          <div className="row wrap gap-sm" style={{ marginTop: 16 }}>
            <button className="btn btn-primary btn-sm" onClick={() => go('assessment')}>
              <Icon name="quiz" size={15} /> Retake skill assessment
            </button>
            <button className="btn btn-sm" onClick={load}>
              <Icon name="refresh" size={15} /> Refresh matches
            </button>
            <span className="chip plain">
              {appliedCount} {appliedCount === 1 ? 'application' : 'applications'}
            </span>
            <span className="chip plain">
              {matches.length} {matches.length === 1 ? 'posting' : 'postings'} matched
            </span>
          </div>
        </Card>

        <Card title="Skill profile" sub="Assessed 0–100, industry scale">
          <div style={{ marginTop: 4 }}>
            {(profile.skills || []).map((skill) => (
              <SkillBar key={skill.name} name={skill.name} level={skill.level} />
            ))}
          </div>
          <div className="divider" style={{ margin: '12px 0' }} />
          <div className="between">
            <span className="subtle">Average skill level</span>
            <strong className="num">{Math.round(profile.avgSkill)} / 100</strong>
          </div>
        </Card>
      </div>

      <Card
        title="Matched opportunities"
        sub="Sorted by weighted skill match · click Analyze for the evidence"
      >
        <div className="grid g-auto">
          {matches.map((match) => (
            <div key={match.opportunityId} className="card tight" style={{ background: 'rgba(9,14,28,0.55)' }}>
              <div className="row gap-lg" style={{ alignItems: 'flex-start' }}>
                <Ring value={match.score} size={74} thickness={8} tone={scoreTone(match.score)} />
                <div className="grow" style={{ minWidth: 0 }}>
                  <div className="row gap-sm" style={{ marginBottom: 4 }}>
                    <span className="chip accent">{match.type}</span>
                    <span className="chip plain">{match.opportunityId}</span>
                  </div>
                  <div style={{ fontWeight: 650, fontSize: 13.5 }} className="truncate">
                    {match.title}
                  </div>
                  <div className="faint" style={{ fontSize: 11.5 }}>
                    {match.organization} · {match.location} · {money(match.stipend)}
                  </div>
                </div>
              </div>

              <div className="row gap-sm wrap" style={{ marginTop: 12 }}>
                <TierChip tier={match.tier} />
                {match.fullyQualified && <span className="chip good">meets every benchmark</span>}
                {match.applied && <span className="chip warn">already applied</span>}
              </div>

              <div className="subtle" style={{ fontSize: 11.8, marginTop: 10, minHeight: 32 }}>{match.reason}</div>

              <div className="row gap-sm" style={{ marginTop: 12 }}>
                <button className="btn btn-sm" onClick={() => openDetail(match.opportunityId)} disabled={detailLoading}>
                  <Icon name="eye" size={14} /> Analyze
                </button>
                <button
                  className="btn btn-sm btn-primary"
                  disabled={!match.open || match.applied || busy === match.opportunityId}
                  onClick={() => apply(match.opportunityId)}
                >
                  {match.applied ? 'Applied' : busy === match.opportunityId ? 'Sending…' : 'Apply'}
                </button>
              </div>
            </div>
          ))}
          {matches.length === 0 && <Empty title="No postings yet" text="Industry has not published anything yet." />}
        </div>
      </Card>

      <Card title="My applications" sub="Match score is frozen at the moment you applied">
        {applications.length === 0 ? (
          <Empty icon="file" title="Nothing applied yet" text="Analyze a posting, then hit Apply — one click." />
        ) : (
          <div className="table-wrap" style={{ maxHeight: 320 }}>
            <table className="table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Role</th>
                  <th>Organization</th>
                  <th>Match at apply</th>
                  <th>Status</th>
                  <th>Applied on</th>
                </tr>
              </thead>
              <tbody>
                {applications.map((application) => (
                  <tr key={application.id}>
                    <td className="faint">#{application.id}</td>
                    <td style={{ fontWeight: 600 }}>{application.title}</td>
                    <td className="subtle">{application.organization}</td>
                    <td className="num">{application.score}%</td>
                    <td>
                      <StatusChip code={application.code} label={application.status} />
                    </td>
                    <td className="faint mono">{application.date}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {detail && (
        <Modal
          title={`${detail.title}`}
          sub={`${detail.organization} · ${detail.location} · ${money(detail.stipend)} · match ${detail.score}%`}
          onClose={() => setDetail(null)}
          footer={
            <>
              <button className="btn btn-ghost" onClick={() => setDetail(null)}>Close</button>
              <button
                className="btn btn-primary"
                disabled={!detail.open || detail.applied}
                onClick={() => {
                  apply(detail.opportunityId)
                  setDetail(null)
                }}
              >
                {detail.applied ? 'Already applied' : 'Apply now'}
              </button>
            </>
          }
        >
          <div className="grid g-2" style={{ alignItems: 'start' }}>
            <div>
              <div className="section-title">Per-skill evidence</div>
              <table className="table" style={{ marginTop: 8 }}>
                <thead>
                  <tr>
                    <th>Skill</th>
                    <th>You</th>
                    <th>Needs</th>
                    <th>Wt</th>
                    <th>Verdict</th>
                  </tr>
                </thead>
                <tbody>
                  {(detail.gaps || []).map((gap) => (
                    <tr key={gap.skill}>
                      <td style={{ fontWeight: 600 }}>{gap.skill}</td>
                      <td className="num">{gap.you}</td>
                      <td className="num">{gap.required}</td>
                      <td className="num faint">{gap.weight}</td>
                      <td>
                        <span
                          className={`chip ${
                            gap.status === 'Strong' ? 'good' : gap.status === 'Moderate gap' ? 'warn' : 'bad'
                          }`}
                        >
                          {gap.status === 'Strong' ? `+${gap.surplus}` : `-${gap.deficit}`}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <div className="row gap-sm wrap" style={{ marginTop: 12 }}>
                <span className="chip bad">{detail.priorityCount} priority deficits</span>
                <span className="chip warn">{detail.moderateCount} moderate gaps</span>
              </div>
            </div>

            <div className="stack-14">
              <div className="card tight" style={{ background: 'rgba(79,140,255,0.07)' }}>
                <div className="section-title">What-if simulator</div>
                <p className="subtle" style={{ fontSize: 12, margin: '6px 0 12px' }}>
                  Slide a skill you could realistically improve and see the score move. Nothing is saved until you
                  actually retake the assessment.
                </p>
                <div className="field" style={{ marginBottom: 10 }}>
                  <label>Skill</label>
                  <select className="select" value={simSkill} onChange={(event) => setSimSkill(event.target.value)}>
                    {(detail.gaps || []).map((gap) => (
                      <option key={gap.skill} value={gap.skill}>
                        {gap.skill} (now {gap.you}, needs {gap.required})
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>New level: {simLevel}</label>
                  <input
                    type="range"
                    min="0"
                    max="100"
                    step="5"
                    value={simLevel}
                    onChange={(event) => setSimLevel(event.target.value)}
                  />
                </div>
                <button className="btn btn-primary btn-sm" style={{ marginTop: 12 }} onClick={simulate}>
                  <Icon name="bolt" size={14} /> Simulate
                </button>
                {simResult && (
                  <div style={{ marginTop: 14 }}>
                    <div className="between" style={{ marginBottom: 8 }}>
                      <span className="subtle">Projected match</span>
                      <strong className="num">
                        {simResult.before}% → {simResult.after}%
                        <span className={`chip ${simResult.delta >= 0 ? 'good' : 'bad'}`} style={{ marginLeft: 8 }}>
                          {simResult.delta >= 0 ? '+' : ''}
                          {simResult.delta}
                        </span>
                      </strong>
                    </div>
                    <span className="bar-track" style={{ display: 'block' }}>
                      <span
                        className={`bar-fill ${scoreTone(simResult.after)}`}
                        style={{ display: 'block', width: `${simResult.after}%` }}
                      />
                    </span>
                  </div>
                )}
              </div>

              <div>
                <div className="section-title">Recommended next actions</div>
                <div className="stack-8" style={{ marginTop: 8 }}>
                  {(detail.recommendations || []).map((recommendation, index) => (
                    <div key={index} className="row gap-sm" style={{ alignItems: 'flex-start' }}>
                      <span className="chip accent" style={{ height: 20 }}>{index + 1}</span>
                      <span className="subtle" style={{ fontSize: 12.2 }}>{recommendation}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </Modal>
      )}
    </>
  )
}
```

---

## 36. `web/src/pages/Assessment.jsx`

```javascript
import { useCallback, useEffect, useMemo, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, SkillBar } from '../components/Ui.jsx'
import { Ring } from '../components/Charts.jsx'
import { apiGet, apiPost, scoreTone } from '../api'

export default function Assessment({ roll, students, toast, go, refreshStudents }) {
  const [sets, setSets] = useState([])
  const [bands, setBands] = useState([])
  const [loading, setLoading] = useState(true)
  const [activeSet, setActiveSet] = useState(null)
  const [index, setIndex] = useState(0)
  const [answers, setAnswers] = useState({})
  const [sending, setSending] = useState(false)
  const [result, setResult] = useState(null)

  const student = students.find((item) => item.roll === roll)

  useEffect(() => {
    apiGet('/api/assessments')
      .then((data) => {
        setSets(data.sets || [])
        setBands(data.bands || [])
      })
      .catch((error) => toast(error.message, 'err'))
      .finally(() => setLoading(false))
  }, [toast])

  const question = activeSet?.questions?.[index]
  const answeredCount = useMemo(
    () => (activeSet ? activeSet.questions.filter((item) => answers[item.id] !== undefined).length : 0),
    [activeSet, answers]
  )

  const choose = useCallback(
    (band) => {
      if (!question) return
      setAnswers((current) => ({ ...current, [question.id]: band }))
      setTimeout(() => {
        setIndex((current) => (activeSet && current < activeSet.questions.length - 1 ? current + 1 : current))
      }, 160)
    },
    [question, activeSet]
  )

  useEffect(() => {
    if (!activeSet) return undefined
    const onKey = (event) => {
      const digit = Number(event.key)
      if (digit >= 1 && digit <= bands.length) {
        event.preventDefault()
        choose(digit - 1)
      }
      if (event.key === 'ArrowLeft') setIndex((current) => Math.max(0, current - 1))
      if (event.key === 'ArrowRight' && question && answers[question.id] !== undefined) {
        setIndex((current) => Math.min(activeSet.questions.length - 1, current + 1))
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [activeSet, bands.length, choose, question, answers])

  const start = (set) => {
    setActiveSet(set)
    setIndex(0)
    setAnswers({})
    setResult(null)
  }

  const submit = async () => {
    if (!activeSet) return
    setSending(true)
    try {
      const payload = {
        setId: activeSet.id,
        answers: activeSet.questions.map((item) => ({
          questionId: item.id,
          band: answers[item.id] ?? 0
        }))
      }
      const data = await apiPost(`/api/students/${roll}/assessment`, payload)
      setResult(data)
      toast(`Profile updated from "${activeSet.title}"`, 'ok')
      refreshStudents?.()
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setSending(false)
    }
  }

  if (loading) return <LoadingCard lines={6} />
  if (sets.length === 0) return <Empty title="No question sets" text="The assessment bank failed to load." />

  /* ---------------- result screen ---------------- */
  if (result) {
    return (
      <>
        <section className="hero">
          <div className="hero-row">
            <div className="grow">
              <span className="chip good" style={{ marginBottom: 10 }}>
                <Icon name="check" size={13} /> Assessment saved to your profile
              </span>
              <h2>{result.set.title} · results</h2>
              <p>
                Each answer band maps to 0/25/50/75/100, so the quiz writes a calibrated score straight into the
                same skill profile the matching engine reads.
              </p>
            </div>
            <div className="center" style={{ gap: 6 }}>
              <Ring value={result.employability} size={118} thickness={10} tone={scoreTone(result.employability)} />
              <span className="subtle" style={{ fontSize: 11 }}>new employability index</span>
            </div>
          </div>
        </section>

        <div className="grid g-2">
          <Card title="What changed" sub="Before → after, per skill">
            <div className="stack-8">
              {(result.changes || []).map((change) => {
                const delta = change.after - change.before
                return (
                  <div key={change.name} className="card tight" style={{ background: 'rgba(9,14,28,0.55)' }}>
                    <div className="between" style={{ marginBottom: 6 }}>
                      <strong style={{ fontSize: 13 }}>{change.name}</strong>
                      <span className="row gap-sm">
                        <span className="faint num">{change.before}</span>
                        <Icon name="arrowRight" size={13} />
                        <strong className="num">{change.after}</strong>
                        <span className={`chip ${delta > 0 ? 'good' : delta < 0 ? 'bad' : 'plain'}`}>
                          {delta > 0 ? '+' : ''}
                          {delta}
                        </span>
                      </span>
                    </div>
                    <span className="bar-track" style={{ display: 'block' }}>
                      <span
                        className={`bar-fill ${scoreTone(change.after)}`}
                        style={{ display: 'block', width: `${Math.max(2, change.after)}%` }}
                      />
                    </span>
                    <div className="faint" style={{ fontSize: 11, marginTop: 4 }}>{change.category}</div>
                  </div>
                )
              })}
            </div>
          </Card>

          <div className="stack-14">
            <Card title="Your profile now" sub={`Average skill level ${Math.round(result.avgSkill)}/100`}>
              <SkillBar name="Average skill level" level={Math.round(result.avgSkill)} />
              <SkillBar name="Employability index" level={Math.round(result.employability)} />
              <div className="divider" style={{ margin: '12px 0' }} />
              <div className="stack-8">
                <button className="btn btn-primary" onClick={() => go('student')}>
                  <Icon name="target" size={16} /> See re-ranked matches
                </button>
                <button className="btn" onClick={() => setResult(null)}>
                  <Icon name="refresh" size={16} /> Take another set
                </button>
              </div>
            </Card>
          </div>
        </div>
      </>
    )
  }

  /* ---------------- quiz screen ---------------- */
  if (activeSet && question) {
    const progress = ((index + (answers[question.id] !== undefined ? 1 : 0)) / activeSet.questions.length) * 100
    return (
      <div className="quiz-shell">
        <Card>
          <div className="between" style={{ marginBottom: 12 }}>
            <div>
              <div className="section-title">{activeSet.title}</div>
              <div className="subtle" style={{ fontSize: 12.5 }}>
                {student?.name} · question {index + 1} of {activeSet.questions.length} · {answeredCount} answered
              </div>
            </div>
            <button className="btn btn-sm btn-ghost" onClick={() => setActiveSet(null)}>
              <Icon name="x" size={14} /> Exit
            </button>
          </div>

          <div className="quiz-progress">
            {activeSet.questions.map((item, itemIndex) => (
              <span
                key={item.id}
                className={`seg-pip ${answers[item.id] !== undefined || itemIndex < index ? 'done' : ''}`}
                onClick={() => setIndex(itemIndex)}
                style={{ cursor: 'pointer' }}
              />
            ))}
          </div>

          <span className="chip accent">{question.skill}</span>
          <h3 className="quiz-q">{question.prompt}</h3>
          <p className="subtle" style={{ fontSize: 12 }}>Answer honestly — this is what recruiters will see. Press 1–5 on the keyboard.</p>

          <div className="band-list">
            {bands.map((band, bandIndex) => (
              <button
                key={band}
                className={`band-btn ${answers[question.id] === bandIndex ? 'sel' : ''}`}
                onClick={() => choose(bandIndex)}
              >
                <span className="band-key">{bandIndex + 1}</span>
                <span className="grow">{band}</span>
                <span className="faint num">{bandIndex * 25}</span>
              </button>
            ))}
          </div>

          <div className="row" style={{ marginTop: 18 }}>
            <button className="btn btn-ghost" onClick={() => setIndex((current) => Math.max(0, current - 1))} disabled={index === 0}>
              <Icon name="chevronLeft" size={15} /> Back
            </button>
            <div className="right row gap-sm">
              <button
                className="btn"
                onClick={() => setIndex((current) => Math.min(activeSet.questions.length - 1, current + 1))}
                disabled={index === activeSet.questions.length - 1}
              >
                Next <Icon name="chevronRight" size={15} />
              </button>
              <button className="btn btn-primary" onClick={submit} disabled={sending || answeredCount < activeSet.questions.length}>
                {sending ? 'Saving…' : `Submit (${answeredCount}/${activeSet.questions.length})`}
              </button>
            </div>
          </div>
          <span className="bar-track" style={{ display: 'block', marginTop: 16, height: 5 }}>
            <span className="bar-fill" style={{ display: 'block', width: `${progress}%` }} />
          </span>
        </Card>
      </div>
    )
  }

  /* ---------------- set picker ---------------- */
  return (
    <>
      <section className="hero">
        <h2>Pick a question set</h2>
        <p>
          Three role-aligned banks. Six questions each, 90 seconds. Finishing a set recalibrates your skill profile
          and immediately re-ranks every live posting against you.
        </p>
      </section>

      <div className="grid g-3">
        {sets.map((set) => (
          <Card key={set.id} className="stack-14">
            <div className="row gap-sm">
              <span className="badge" style={{ width: 36, height: 36, borderRadius: 11, background: 'rgba(79,140,255,.16)', display: 'grid', placeItems: 'center', border: '1px solid rgba(79,140,255,.3)' }}>
                <Icon name={set.icon === 'chart' ? 'chart' : set.icon === 'users' ? 'users' : 'server'} size={18} />
              </span>
              <div>
                <h3 className="card-title">{set.title}</h3>
                <div className="faint" style={{ fontSize: 11.5 }}>{set.questions.length} questions</div>
              </div>
            </div>
            <p className="subtle" style={{ fontSize: 12.5, minHeight: 56 }}>{set.blurb}</p>
            <div className="row wrap gap-sm">
              {[...new Set(set.questions.map((item) => item.skill))].slice(0, 6).map((skill) => (
                <span key={skill} className="chip plain">{skill}</span>
              ))}
            </div>
            <button className="btn btn-primary" onClick={() => start(set)}>
              <Icon name="quiz" size={16} /> Start set
            </button>
          </Card>
        ))}
      </div>
    </>
  )
}
```

---

## 37. `web/src/pages/Recruiter.jsx`

```javascript
import { useCallback, useEffect, useMemo, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, Modal, StatusChip, TierChip } from '../components/Ui.jsx'
import { apiGet, apiPost, money, scoreTone } from '../api'

const STAGES = ['APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'INTERVIEW', 'SELECTED', 'REJECTED']
const STAGE_LABEL = {
  APPLIED: 'Applied',
  UNDER_REVIEW: 'Under review',
  SHORTLISTED: 'Shortlisted',
  INTERVIEW: 'Interview',
  SELECTED: 'Selected',
  REJECTED: 'Rejected'
}

export default function Recruiter({ opportunities, toast, refreshStudents, lockedOrg = '' }) {
  const [postings, setPostings] = useState(opportunities || [])
  const [org, setOrg] = useState(lockedOrg)
  const [shortlist, setShortlist] = useState(null)
  const [pipeline, setPipeline] = useState(null)
  const [loading, setLoading] = useState(false)
  const [composer, setComposer] = useState(false)
  const [form, setForm] = useState({
    organization: '',
    title: '',
    type: 'INTERNSHIP',
    location: 'Remote',
    stipend: 20000,
    requirements: [{ skill: 'Java', level: 70, weight: 1.2 }]
  })
  const [saving, setSaving] = useState(false)

  const reload = useCallback(async () => {
    try {
      const data = await apiGet('/api/opportunities')
      setPostings(data.opportunities || [])
    } catch (error) {
      toast(error.message, 'err')
    }
  }, [toast])

  useEffect(() => {
    setPostings(opportunities || [])
  }, [opportunities])

  const orgs = useMemo(() => [...new Set(postings.map((item) => item.organization))], [postings])
  const effectiveOrg = lockedOrg || org
  useEffect(() => {
    if (lockedOrg) {
      setOrg(lockedOrg)
      return
    }
    if (!org && orgs.length) setOrg(orgs[0])
  }, [org, orgs, lockedOrg])

  const visible = postings.filter((item) => !effectiveOrg || item.organization === effectiveOrg)
  const skillPool = useMemo(
    () => [...new Set(postings.flatMap((item) => item.requirements.map((requirement) => requirement.skill)))].sort(),
    [postings]
  )

  const openShortlist = async (opportunityId) => {
    setLoading(true)
    try {
      const data = await apiGet(`/api/opportunities/${opportunityId}/shortlist`)
      setShortlist(data)
      setPipeline(null)
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setLoading(false)
    }
  }

  const openPipeline = async (opportunity) => {
    setLoading(true)
    try {
      const data = await apiGet(`/api/opportunities/${opportunity.id}/applications`)
      setPipeline({ opportunity, applications: data.applications || [] })
      setShortlist(null)
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setLoading(false)
    }
  }

  const moveStage = async (application, status) => {
    try {
      const data = await apiPost(`/api/applications/${application.id}/stage`, { status })
      toast(`#${application.id} ${application.name} → ${data.application.status}`, 'ok')
      await openPipeline(pipeline.opportunity)
      reload()
    } catch (error) {
      toast(error.message, 'err')
    }
  }

  const updateRequirement = (index, patch) => {
    setForm((current) => ({
      ...current,
      requirements: current.requirements.map((requirement, itemIndex) =>
        itemIndex === index ? { ...requirement, ...patch } : requirement
      )
    }))
  }

  const submitPosting = async () => {
    if (!(lockedOrg || form.organization.trim()) || !form.title.trim()) {
      toast('Company and role title are required', 'err')
      return
    }
    setSaving(true)
    try {
      const data = await apiPost('/api/opportunities', {
        organization: (lockedOrg || form.organization).trim(),
        title: form.title.trim(),
        type: form.type,
        location: form.location,
        stipend: Number(form.stipend) || 0,
        requirements: form.requirements
          .filter((requirement) => requirement.skill.trim())
          .map((requirement) => ({
            skill: requirement.skill.trim(),
            level: Number(requirement.level) || 60,
            weight: Number(requirement.weight) || 1
          }))
      })
      toast(`${data.opportunity.id} published · ${data.topMatches.length} instant matches`, 'ok')
      setComposer(false)
      setForm((current) => ({ ...current, title: '' }))
      await reload()
      refreshStudents?.()
      openShortlist(data.opportunity.id)
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <Card
        right={
          <div className="row gap-sm">
            {lockedOrg ? (
              <span className="chip accent">
                <Icon name="building" size={13} /> {lockedOrg}
              </span>
            ) : (
              <select className="select" style={{ width: 210 }} value={org} onChange={(event) => setOrg(event.target.value)}>
                <option value="">All companies</option>
                {orgs.map((item) => (
                  <option key={item} value={item}>{item}</option>
                ))}
              </select>
            )}
            <button className="btn btn-primary btn-sm" onClick={() => setComposer(true)}>
              <Icon name="plus" size={15} /> Post opportunity
            </button>
          </div>
        }
        title="Live postings"
        sub="Each posting carries industry benchmarks with importance weights"
      >
        <div className="grid g-auto">
          {visible.map((opportunity) => (
            <div key={opportunity.id} className="card tight" style={{ background: 'rgba(9,14,28,0.55)' }}>
              <div className="between" style={{ alignItems: 'flex-start' }}>
                <div className="grow" style={{ minWidth: 0 }}>
                  <div className="row gap-sm" style={{ marginBottom: 5 }}>
                    <span className="chip accent">{opportunity.type}</span>
                    <span className="chip plain">{opportunity.id}</span>
                  </div>
                  <div style={{ fontWeight: 650, fontSize: 13.5 }} className="truncate">{opportunity.title}</div>
                  <div className="faint" style={{ fontSize: 11.5 }}>
                    {opportunity.organization} · {opportunity.location} · {money(opportunity.stipend)}
                  </div>
                </div>
                <span className={`chip ${opportunity.open ? 'good' : 'bad'}`}>{opportunity.open ? 'Open' : 'Closed'}</span>
              </div>

              <div className="row wrap gap-sm" style={{ margin: '10px 0' }}>
                {opportunity.requirements.map((requirement) => (
                  <span key={requirement.skill} className="chip plain" title={`weight ${requirement.weight}`}>
                    {requirement.skill} ≥ {requirement.level}
                  </span>
                ))}
              </div>

              <div className="row gap-sm">
                <button className="btn btn-sm btn-primary" onClick={() => openShortlist(opportunity.id)}>
                  <Icon name="target" size={14} /> Shortlist
                </button>
                <button className="btn btn-sm" onClick={() => openPipeline(opportunity)}>
                  <Icon name="file" size={14} /> Pipeline ({opportunity.applications})
                </button>
              </div>
            </div>
          ))}
          {visible.length === 0 && <Empty title="No postings for this company" text="Post one to start matching." />}
        </div>
      </Card>

      {loading && <Card><LoadingCard lines={4} /></Card>}

      {shortlist && (
        <Card
          title={`Ranked shortlist · ${shortlist.opportunity.id}`}
          sub={`${shortlist.opportunity.title} · ${shortlist.total} candidates ranked, ${shortlist.qualified} fully qualified`}
          right={
            <button className="btn btn-sm btn-ghost" onClick={() => setShortlist(null)}>
              <Icon name="x" size={14} /> Close
            </button>
          }
          flush
        >
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Candidate</th>
                  <th>Branch</th>
                  <th>CGPA</th>
                  <th>Match</th>
                  <th>Verdict</th>
                  <th>Explainable reason</th>
                </tr>
              </thead>
              <tbody>
                {shortlist.candidates.map((candidate, index) => (
                  <tr key={candidate.roll}>
                    <td className="faint">{index + 1}</td>
                    <td>
                      <div className="who" style={{ fontWeight: 600 }}>{candidate.name}</div>
                      <div className="faint mono">{candidate.roll}</div>
                    </td>
                    <td>{candidate.branch}</td>
                    <td className="num">{candidate.cgpa}</td>
                    <td style={{ minWidth: 116 }}>
                      <strong className="num">{candidate.score}%</strong>
                      <span className="bar-track" style={{ display: 'block', marginTop: 5, height: 5 }}>
                        <span
                          className={`bar-fill ${scoreTone(candidate.score)}`}
                          style={{ display: 'block', width: `${Math.max(2, candidate.score)}%` }}
                        />
                      </span>
                    </td>
                    <td><TierChip tier={candidate.tier} /></td>
                    <td className="subtle">{candidate.reason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      {pipeline && (
        <Card
          title={`Hiring pipeline · ${pipeline.opportunity.id}`}
          sub={`${pipeline.opportunity.title} · ${pipeline.applications.length} applications`}
          right={
            <button className="btn btn-sm btn-ghost" onClick={() => setPipeline(null)}>
              <Icon name="x" size={14} /> Close
            </button>
          }
        >
          {pipeline.applications.length === 0 ? (
            <Empty icon="file" title="No applications yet" text="Students apply from their portal; they appear here instantly." />
          ) : (
            <div className="kanban">
              {STAGES.map((stage) => {
                const items = pipeline.applications.filter((application) => application.code === stage)
                return (
                  <div key={stage} className="kanban-col">
                    <h4>
                      {STAGE_LABEL[stage]} <span>{items.length}</span>
                    </h4>
                    {items.map((application) => (
                      <div key={application.id} className="kanban-card">
                        <div className="who" style={{ fontWeight: 600 }}>{application.name}</div>
                        <div className="meta">
                          {application.roll} · {application.score}% · {application.date}
                        </div>
                        <div className="kanban-actions">
                          {stage !== 'SELECTED' && stage !== 'REJECTED' && (
                            <button className="btn btn-sm btn-good" onClick={() => moveStage(application, 'NEXT')}>
                              Advance
                            </button>
                          )}
                          {stage !== 'REJECTED' && (
                            <button className="btn btn-sm btn-danger" onClick={() => moveStage(application, 'REJECTED')}>
                              Reject
                            </button>
                          )}
                          {stage === 'REJECTED' && (
                            <button className="btn btn-sm btn-ghost" onClick={() => moveStage(application, 'UNDER_REVIEW')}>
                              Reopen
                            </button>
                          )}
                        </div>
                      </div>
                    ))}
                    {items.length === 0 && <div className="faint" style={{ fontSize: 11.5 }}>empty</div>}
                  </div>
                )
              })}
            </div>
          )}
        </Card>
      )}

      {composer && (
        <Modal
          title="Post a new opportunity"
          sub="Benchmarks and weights decide how candidates are ranked"
          onClose={() => setComposer(false)}
          footer={
            <>
              <button className="btn btn-ghost" onClick={() => setComposer(false)}>Cancel</button>
              <button className="btn btn-primary" onClick={submitPosting} disabled={saving}>
                {saving ? 'Publishing…' : 'Publish & match'}
              </button>
            </>
          }
        >
          <div className="grid g-2">
            <div className="field">
              <label>Company</label>
              {lockedOrg ? (
                <div className="input" style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--muted)' }}>
                  <Icon name="building" size={14} /> {lockedOrg} (your account)
                </div>
              ) : (
                <>
                  <input
                    className="input"
                    list="org-list"
                    value={form.organization}
                    onChange={(event) => setForm({ ...form, organization: event.target.value })}
                    placeholder="AyurTech AI Labs"
                  />
                  <datalist id="org-list">
                    {orgs.map((item) => <option key={item} value={item} />)}
                  </datalist>
                </>
              )}
            </div>
            <div className="field">
              <label>Role title</label>
              <input
                className="input"
                value={form.title}
                onChange={(event) => setForm({ ...form, title: event.target.value })}
                placeholder="Backend Developer Intern"
              />
            </div>
            <div className="field">
              <label>Type</label>
              <select className="select" value={form.type} onChange={(event) => setForm({ ...form, type: event.target.value })}>
                <option value="INTERNSHIP">Internship</option>
                <option value="PLACEMENT">Placement / job</option>
                <option value="FACULTY_FDP">Faculty / FDP</option>
              </select>
            </div>
            <div className="field">
              <label>Location</label>
              <input
                className="input"
                value={form.location}
                onChange={(event) => setForm({ ...form, location: event.target.value })}
              />
            </div>
            <div className="field">
              <label>Stipend / month (Rs)</label>
              <input
                className="input"
                type="number"
                value={form.stipend}
                onChange={(event) => setForm({ ...form, stipend: event.target.value })}
              />
            </div>
          </div>

          <div className="divider" style={{ margin: '16px 0' }} />
          <div className="between" style={{ marginBottom: 8 }}>
            <div className="section-title">Skill requirements</div>
            <button
              className="btn btn-sm"
              onClick={() =>
                setForm((current) => ({
                  ...current,
                  requirements: [...current.requirements, { skill: skillPool[0] || 'Java', level: 60, weight: 1 }]
                }))
              }
            >
              <Icon name="plus" size={14} /> Add skill
            </button>
          </div>

          <div className="stack-8">
            {form.requirements.map((requirement, index) => (
              <div key={index} className="row gap-sm">
                <input
                  className="input"
                  style={{ flex: 2 }}
                  value={requirement.skill}
                  list="skill-list"
                  onChange={(event) => updateRequirement(index, { skill: event.target.value })}
                  placeholder="Java"
                />
                <input
                  className="input"
                  style={{ flex: 1 }}
                  type="number"
                  min="0"
                  max="100"
                  value={requirement.level}
                  onChange={(event) => updateRequirement(index, { level: event.target.value })}
                  title="Industry benchmark 0-100"
                />
                <input
                  className="input"
                  style={{ flex: 1 }}
                  type="number"
                  step="0.1"
                  min="0.1"
                  max="5"
                  value={requirement.weight}
                  onChange={(event) => updateRequirement(index, { weight: event.target.value })}
                  title="Importance weight"
                />
                <button
                  className="btn btn-sm btn-danger"
                  onClick={() =>
                    setForm((current) => ({
                      ...current,
                      requirements: current.requirements.filter((_, itemIndex) => itemIndex !== index)
                    }))
                  }
                >
                  <Icon name="x" size={14} />
                </button>
              </div>
            ))}
            <datalist id="skill-list">
              {skillPool.map((skill) => <option key={skill} value={skill} />)}
            </datalist>
          </div>
          <p className="faint" style={{ fontSize: 11.5, marginTop: 10 }}>
            Benchmark = minimum acceptable level (0–100). Weight = relative importance in the match formula.
          </p>
        </Modal>
      )}
    </>
  )
}
```

---

## 38. `web/src/pages/Officer.jsx`

```javascript
import { useEffect, useMemo, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, TierChip } from '../components/Ui.jsx'
import { Columns, Donut, Funnel, HBars, Ring } from '../components/Charts.jsx'
import { apiGet, scoreTone } from '../api'

export default function Officer({ toast, go }) {
  const [overview, setOverview] = useState(null)
  const [drive, setDrive] = useState('')
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [exported, setExported] = useState(null)
  const [accounts, setAccounts] = useState(null)
  const [activity, setActivity] = useState(null)

  useEffect(() => {
    let alive = true
    Promise.all([apiGet('/api/auth/users'), apiGet('/api/auth/activity?limit=25')])
      .then(([userData, logData]) => {
        if (!alive) return
        setAccounts(userData)
        setActivity(logData)
      })
      .catch(() => {
        /* officer-only endpoints; ignore silently if the session has no rights */
      })
    return () => {
      alive = false
    }
  }, [])

  useEffect(() => {
    let alive = true
    setLoading(true)
    apiGet(`/api/analytics/overview${drive ? `?drive=${drive}` : ''}`)
      .then((data) => {
        if (!alive) return
        setOverview(data)
        if (!drive && data.drive?.id) setDrive(data.drive.id)
      })
      .catch((error) => toast(error.message, 'err'))
      .finally(() => alive && setLoading(false))
    return () => {
      alive = false
    }
  }, [drive, toast])

  const roster = useMemo(() => {
    const rows = overview?.roster || []
    const term = search.trim().toLowerCase()
    if (!term) return rows
    return rows.filter(
      (row) =>
        row.name.toLowerCase().includes(term) ||
        row.roll.toLowerCase().includes(term) ||
        row.branch.toLowerCase().includes(term)
    )
  }, [overview, search])

  const exportReport = async (type) => {
    try {
      const data = await apiGet(`/api/reports/export?type=${type}&drive=${drive}`)
      setExported({ ...data, type })
      toast(`${data.file} generated`, 'ok')
    } catch (error) {
      toast(error.message, 'err')
    }
  }

  if (loading && !overview) {
    return (
      <div className="grid g-2">
        <LoadingCard lines={6} />
        <LoadingCard lines={6} />
      </div>
    )
  }
  if (!overview) return <Empty title="Nothing to analyse" text="Seed the demo data or publish a posting first." />

  const tiers = overview.tiers || {}
  const tierData = [
    { label: 'Ready', value: tiers['Ready'] || 0, color: '#34d399' },
    { label: 'Almost Ready', value: tiers['Almost Ready'] || 0, color: '#fbbf24' },
    { label: 'Needs Work', value: tiers['Needs Work'] || 0, color: '#fb7185' }
  ]

  return (
    <>
      <div className="grid g-3">
        <Card className="span-2">
          <div className="row gap-lg wrap">
            <Ring value={overview.cohortAverage} size={116} thickness={10} tone={scoreTone(overview.cohortAverage)} />
            <div className="grow" style={{ minWidth: 220 }}>
              <div className="section-title">Focus drive</div>
              <select className="select" value={drive} onChange={(event) => setDrive(event.target.value)} style={{ maxWidth: 420 }}>
                {(overview.drives || []).map((item) => (
                  <option key={item.id} value={item.id}>
                    {item.id} · {item.organization} · {item.title}
                  </option>
                ))}
              </select>
              <div className="row wrap gap-sm" style={{ marginTop: 12 }}>
                <span className="chip accent">{overview.totals?.students} students</span>
                <span className="chip plain">{overview.totals?.openPostings} open postings</span>
                <span className="chip plain">{overview.totals?.applications} applications</span>
                <span className="chip warn">{overview.conversion}% interview+</span>
              </div>
              <p className="subtle" style={{ marginTop: 12, fontSize: 12.5 }}>
                Readiness is the weighted coverage of this drive's benchmarks across the whole cohort — the number to
                quote in a NAAC/NIRF review, not a vanity metric.
              </p>
            </div>
          </div>
        </Card>

        <Card title="Export reports" sub="Generated by the Java ReportService">
          <div className="stack-8">
            <button className="btn" onClick={() => exportReport('csv')}>
              <Icon name="download" size={15} /> Readiness CSV
            </button>
            <button className="btn" onClick={() => exportReport('html')}>
              <Icon name="file" size={15} /> HTML dashboard
            </button>
            {exported && (
              <div className="card tight" style={{ background: 'rgba(9,14,28,0.6)' }}>
                <div className="row gap-sm" style={{ marginBottom: 4 }}>
                  <Icon name="check" size={14} />
                  <strong style={{ fontSize: 12.5 }}>{exported.file}</strong>
                </div>
                <a href={exported.url} target="_blank" rel="noreferrer" style={{ fontSize: 12 }}>
                  Open {exported.url}
                </a>
              </div>
            )}
            <div className="faint" style={{ fontSize: 11.5 }}>
              Files land in <code>reports/</code>. The HTML dashboard is standalone — open it anywhere, no server.
            </div>
          </div>
        </Card>
      </div>

      <div className="grid g-3">
        <Card title="Branch readiness" sub="Average match against the focus drive">
          <Columns
            items={(overview.branches || []).map((branch) => ({
              label: branch.branch,
              value: branch.avgReadiness,
              tone: scoreTone(branch.avgReadiness)
            }))}
            suffix="%"
          />
        </Card>

        <Card title="Readiness tiers" sub="Distribution across the cohort">
          <Donut data={tierData} />
        </Card>

        <Card title="Skill shortage" sub="Average points below benchmark">
          <HBars
            items={(overview.shortages || []).map((shortage) => ({
              label: shortage.skill,
              value: shortage.avgDeficit,
              tone: shortage.avgDeficit > 15 ? 'bad' : shortage.avgDeficit > 7 ? 'warn' : 'good',
              display: `+${shortage.avgDeficit}`
            }))}
          />
        </Card>
      </div>

      <div className="grid g-2">
        <Card title="Branch table" sub="Ready counts use the 80% threshold">
          <div className="table-wrap" style={{ maxHeight: 300 }}>
            <table className="table">
              <thead>
                <tr>
                  <th>Branch</th>
                  <th>Students</th>
                  <th>Avg CGPA</th>
                  <th>Avg readiness</th>
                  <th>Ready</th>
                </tr>
              </thead>
              <tbody>
                {(overview.branches || []).map((branch) => (
                  <tr key={branch.branch}>
                    <td style={{ fontWeight: 600 }}>{branch.branch}</td>
                    <td className="num">{branch.students}</td>
                    <td className="num">{branch.avgCgpa}</td>
                    <td className="num">{branch.avgReadiness}%</td>
                    <td className="num">{branch.ready}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>

        <Card title="Recruitment funnel" sub={`${overview.conversion}% conversion to interview or better`}>
          <Funnel items={overview.funnel || []} />
          <div className="divider" style={{ margin: '14px 0' }} />
          <div className="row wrap gap-sm">
            <button className="btn btn-sm" onClick={() => go('recruiter')}>
              <Icon name="briefcase" size={14} /> Manage pipeline
            </button>
            <button className="btn btn-sm btn-ghost" onClick={() => go('dashboard')}>
              <Icon name="dashboard" size={14} /> Overview
            </button>
          </div>
        </Card>
      </div>

      <Card
        title="Full cohort readiness"
        sub={`${roster.length} of ${overview.roster?.length ?? 0} students`}
        right={
          <div className="search-wrap" style={{ width: 260 }}>
            <Icon name="search" size={15} />
            <input
              className="input"
              placeholder="Search name, roll or branch…"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
          </div>
        }
        flush
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Student</th>
                <th>Branch</th>
                <th>CGPA</th>
                <th>Readiness</th>
                <th>Tier</th>
              </tr>
            </thead>
            <tbody>
              {roster.map((student) => (
                <tr key={student.roll}>
                  <td>
                    <div className="who" style={{ fontWeight: 600 }}>{student.name}</div>
                    <div className="faint mono">{student.roll}</div>
                  </td>
                  <td>{student.branch}</td>
                  <td className="num">{student.cgpa}</td>
                  <td style={{ minWidth: 140 }}>
                    <div className="row gap-sm nowrap">
                      <strong className="num">{student.score}%</strong>
                      <span className="bar-track grow" style={{ height: 5 }}>
                        <span
                          className={`bar-fill ${scoreTone(student.score)}`}
                          style={{ display: 'block', width: `${Math.max(2, student.score)}%` }}
                        />
                      </span>
                    </div>
                  </td>
                  <td><TierChip tier={student.tier} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      <Card
        title="Accounts & sign-in activity"
        sub={activity?.store ? `Live from ${activity.store}` : 'Who is registered and who signed in'}
        right={<span className="chip accent"><Icon name="lock" size={12} /> officer only</span>}
      >
        <div className="grid g-2" style={{ alignItems: 'start' }}>
          <div className="table-wrap" style={{ maxHeight: 320 }}>
            <table className="table">
              <thead>
                <tr>
                  <th>Account</th>
                  <th>Role</th>
                  <th>Last sign-in</th>
                </tr>
              </thead>
              <tbody>
                {(accounts?.users || []).map((user) => (
                  <tr key={user.email}>
                    <td>
                      <div className="who" style={{ fontWeight: 600 }}>{user.name}</div>
                      <div className="faint mono" style={{ fontSize: 11 }}>{user.email}</div>
                    </td>
                    <td>
                      <span className={`chip ${user.roleCode === 'OFFICER' ? 'accent' : user.roleCode === 'RECRUITER' ? 'warn' : 'plain'}`}>
                        {user.role}
                      </span>
                      <div className="faint mono" style={{ fontSize: 11 }}>{user.rollNo}</div>
                    </td>
                    <td className="faint" style={{ fontSize: 11.5 }}>
                      {user.lastLoginAt ? new Date(user.lastLoginAt).toLocaleString() : 'never'}
                    </td>
                  </tr>
                ))}
                {!accounts && <tr><td colSpan={3} className="faint">Loading accounts…</td></tr>}
              </tbody>
            </table>
          </div>

          <div className="table-wrap" style={{ maxHeight: 320 }}>
            <table className="table">
              <thead>
                <tr>
                  <th>Event</th>
                  <th>Who</th>
                  <th>When</th>
                </tr>
              </thead>
              <tbody>
                {(activity?.entries || []).map((entry, index) => (
                  <tr key={`${entry.at}-${index}`}>
                    <td>
                      <span className={`chip ${entry.event === 'LOGIN_OK' ? 'good' : entry.event === 'LOGOUT' ? 'plain' : entry.event === 'REGISTER' ? 'accent' : 'bad'}`}>
                        {entry.event.replace('_', ' ')}
                      </span>
                      <div className="faint" style={{ fontSize: 11 }}>{entry.detail}</div>
                    </td>
                    <td>
                      <div className="who" style={{ fontSize: 12 }}>{entry.email}</div>
                      <div className="faint mono" style={{ fontSize: 11 }}>{entry.role}</div>
                    </td>
                    <td className="faint" style={{ fontSize: 11.5 }}>
                      {entry.at ? new Date(entry.at).toLocaleTimeString() : ''}
                    </td>
                  </tr>
                ))}
                {!activity && <tr><td colSpan={3} className="faint">Loading activity…</td></tr>}
              </tbody>
            </table>
          </div>
        </div>
        <div className="faint" style={{ fontSize: 11.5, marginTop: 10 }}>
          Stored in <code>skillbridge.authlog</code> (MongoDB) — every register, sign-in, failed attempt and sign-out.
        </div>
      </Card>
    </>
  )
}
```

---

## Build & run (classpath matters — the Mongo driver lives in lib/)

```bash
# macOS / Linux
find src -name "*.java" > sources.txt
javac -cp "lib/*" -d out @sources.txt
cd web && npm install && npm run build && cd ..
java -cp "out:lib/*" com.skillbridge.web.ApiServer 8080
```

```powershell
# Windows PowerShell
Get-ChildItem -Recurse -Filter *.java src | Select-Object -ExpandProperty FullName | Set-Content sources.txt
javac -cp "lib/*" -d out "@sources.txt"
cd web; npm install; npm run build; cd ..
java -cp "out;lib/*" com.skillbridge.web.ApiServer 8080
```

Demo logins: `aarav.mehta@student.skillbridge.edu / 21CSE001`,
`hr@ayurtech.example / AYUR-301`, `tpo@skillbridge.edu / TPO-9001`.
MongoDB collections: `users`, `students`, `opportunities`, `applications`, `authlog` in database `skillbridge`.
Full setup + verification: `docs/auth-guide.md`.
