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
