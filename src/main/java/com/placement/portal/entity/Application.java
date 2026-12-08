package com.placement.portal.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "applications",
        // A student can apply to a given job only once - enforced by the database too,
        // so a double-click on "Apply" cannot create two rows.
        uniqueConstraints = @UniqueConstraint(name = "uk_applications_student_job",
                columnNames = { "student_id", "job_id" }))
public class Application {

    // The hiring pipeline. Active stages are in order; SELECTED, REJECTED and
    // WITHDRAWN are final (an application in a final stage can no longer move).
    public enum Status {
        APPLIED("Applied", "badge-applied", 1),
        SHORTLISTED("Shortlisted", "badge-shortlisted", 2),
        APTITUDE("Aptitude Round", "badge-round", 3),
        TECHNICAL("Technical Round", "badge-round", 4),
        HR("HR Round", "badge-round", 5),
        SELECTED("Selected", "badge-selected", 6),
        REJECTED("Rejected", "badge-rejected", 0),
        WITHDRAWN("Withdrawn", "badge-withdrawn", 0);

        private final String label;
        private final String cssClass;
        private final int step; // position in the pipeline; 0 = not part of the forward flow

        Status(String label, String cssClass, int step) {
            this.label = label;
            this.cssClass = cssClass;
            this.step = step;
        }

        public String getLabel() {
            return label;
        }

        public String getCssClass() {
            return cssClass;
        }

        public int getStep() {
            return step;
        }

        public boolean isFinal() {
            return this == SELECTED || this == REJECTED || this == WITHDRAWN;
        }

        // Forward-only pipeline: an active application can move to any later stage,
        // or be rejected. It can never go backwards or leave a final stage.
        // (WITHDRAWN is set only by the student, never by the admin.)
        public boolean canMoveTo(Status target) {
            if (isFinal() || target == this || target == WITHDRAWN) {
                return false;
            }
            return target == REJECTED || target.step > this.step;
        }

        public List<Status> nextStatuses() {
            return Arrays.stream(values()).filter(this::canMoveTo).toList();
        }

        // Stages shown as Kanban columns / funnel steps, in order
        public static List<Status> pipeline() {
            return List.of(APPLIED, SHORTLISTED, APTITUDE, TECHNICAL, HR, SELECTED, REJECTED);
        }

        // Total number of forward steps (used for the progress bar)
        public static int totalSteps() {
            return SELECTED.step;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "application_date", nullable = false)
    private LocalDate applicationDate;

    // Stored as VARCHAR (not a MySQL ENUM) so new stages can be added without
    // altering the column definition.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private Status status;

    // --- Constructors ---

    public Application() {
    }

    public Application(Student student, Job job, LocalDate applicationDate, Status status) {
        this.student = student;
        this.job = job;
        this.applicationDate = applicationDate;
        this.status = status;
    }

    // --- Getters ---

    public Long getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public Job getJob() {
        return job;
    }

    public LocalDate getApplicationDate() {
        return applicationDate;
    }

    public Status getStatus() {
        return status;
    }

    // --- Setters ---

    public void setId(Long id) {
        this.id = id;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public void setJob(Job job) {
        this.job = job;
    }

    public void setApplicationDate(LocalDate applicationDate) {
        this.applicationDate = applicationDate;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
