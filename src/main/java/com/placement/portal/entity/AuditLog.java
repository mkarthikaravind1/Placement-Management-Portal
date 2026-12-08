package com.placement.portal.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// One line of the audit trail: who did what, when, and from where
@Entity
@Table(name = "audit_log", indexes = @Index(name = "idx_audit_at", columnList = "at"))
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime at;

    // ADMIN, RECRUITER, STUDENT, or SYSTEM / ANONYMOUS
    @Column(name = "actor_role", nullable = false, length = 20)
    private String actorRole;

    @Column(name = "actor_email")
    private String actorEmail;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(length = 1000)
    private String details;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    public AuditLog() {
    }

    public AuditLog(String actorRole, String actorEmail, String action, String details, String ipAddress) {
        this.at = LocalDateTime.now();
        this.actorRole = actorRole;
        this.actorEmail = actorEmail;
        this.action = action;
        this.details = details;
        this.ipAddress = ipAddress;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getAt() {
        return at;
    }

    public String getActorRole() {
        return actorRole;
    }

    public String getActorEmail() {
        return actorEmail;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public String getIpAddress() {
        return ipAddress;
    }
}
