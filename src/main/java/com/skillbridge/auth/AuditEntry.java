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
