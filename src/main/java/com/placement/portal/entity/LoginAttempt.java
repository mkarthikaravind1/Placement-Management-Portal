package com.placement.portal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

// Recent failed logins of one email in one login area (STUDENT, ADMIN or RECRUITER)
@Entity
@Table(name = "login_attempts",
        uniqueConstraints = @UniqueConstraint(name = "uk_login_attempts_account", columnNames = { "account_type", "email" }))
public class LoginAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_type", nullable = false, length = 20)
    private String accountType;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private int failures;

    // When the current counting window started
    @Column(name = "window_start", nullable = false)
    private LocalDateTime windowStart;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    public LoginAttempt() {
    }

    public LoginAttempt(String accountType, String email, LocalDateTime windowStart) {
        this.accountType = accountType;
        this.email = email;
        this.windowStart = windowStart;
    }

    public Long getId() {
        return id;
    }

    public String getAccountType() {
        return accountType;
    }

    public String getEmail() {
        return email;
    }

    public int getFailures() {
        return failures;
    }

    public void setFailures(int failures) {
        this.failures = failures;
    }

    public LocalDateTime getWindowStart() {
        return windowStart;
    }

    public void setWindowStart(LocalDateTime windowStart) {
        this.windowStart = windowStart;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(LocalDateTime lockedUntil) {
        this.lockedUntil = lockedUntil;
    }
}
