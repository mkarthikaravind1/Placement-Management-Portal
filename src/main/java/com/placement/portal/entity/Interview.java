package com.placement.portal.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

// A scheduled interview round for one application. Cancelling keeps the row (with
// cancelled = true) so the calendar update can tell the student's calendar to remove it.
@Entity
@Table(name = "interviews", indexes = @Index(name = "idx_interview_starts", columnList = "starts_at"))
public class Interview {

    public enum Mode {
        ONLINE("Online"), IN_PERSON("In person");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    // Which round this is (Aptitude, Technical or HR)
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private Application.Status round;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Mode mode;

    // Meeting link (online) or venue (in person)
    @Column(nullable = false, length = 300)
    private String location;

    @Column(length = 500)
    private String notes;

    @Column(name = "scheduled_by", nullable = false)
    private String scheduledBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private boolean cancelled;

    // Bumped on every change so calendar apps replace the old copy of the event
    @Column(nullable = false)
    private int sequence;

    public Interview() {
    }

    public Interview(Application application, Application.Status round, LocalDateTime startsAt, int durationMinutes,
            Mode mode, String location, String notes, String scheduledBy) {
        this.application = application;
        this.round = round;
        this.startsAt = startsAt;
        this.durationMinutes = durationMinutes;
        this.mode = mode;
        this.location = location;
        this.notes = notes;
        this.scheduledBy = scheduledBy;
    }

    public LocalDateTime getEndsAt() {
        return startsAt.plusMinutes(durationMinutes);
    }

    public boolean isUpcoming() {
        return !cancelled && getEndsAt().isAfter(LocalDateTime.now());
    }

    public boolean isOnlineLink() {
        return mode == Mode.ONLINE && location != null && location.matches("(?i)https?://\\S+");
    }

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public Application.Status getRound() {
        return round;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public Mode getMode() {
        return mode;
    }

    public String getLocation() {
        return location;
    }

    public String getNotes() {
        return notes;
    }

    public String getScheduledBy() {
        return scheduledBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public int getSequence() {
        return sequence;
    }

    public void cancel() {
        this.cancelled = true;
        this.sequence++;
    }
}
