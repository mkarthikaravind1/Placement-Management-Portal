package com.placement.portal.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "applications")
public class Application {

    public enum Status {
        APPLIED,
        SHORTLISTED,
        REJECTED,
        SELECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "application_date", nullable = false)
    private LocalDate applicationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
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