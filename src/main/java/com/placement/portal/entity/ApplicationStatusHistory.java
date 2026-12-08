package com.placement.portal.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

// One row per status change of an application: who moved it, from where, to where, and when.
// Powers the application timeline the student sees and the admin's audit trail.
@Entity
@Table(name = "application_status_history")
public class ApplicationStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    // null for the first entry (the moment the student applied)
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "from_status", length = 30)
    private Application.Status fromStatus;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "to_status", nullable = false, length = 30)
    private Application.Status toStatus;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    // e.g. "admin@placement.com" or "student"
    @Column(name = "changed_by", nullable = false)
    private String changedBy;

    @Column(length = 500)
    private String note;

    public ApplicationStatusHistory() {
    }

    public ApplicationStatusHistory(Application application, Application.Status fromStatus,
            Application.Status toStatus, String changedBy, String note) {
        this.application = application;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.note = note;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public Application.Status getFromStatus() {
        return fromStatus;
    }

    public Application.Status getToStatus() {
        return toStatus;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public String getNote() {
        return note;
    }
}
