package com.placement.portal.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "students")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Roll number is required")
    @Column(name = "roll_number", unique = true, nullable = false)
    private String rollNumber;

    @NotBlank(message = "Name is required")
    @Column(nullable = false)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email")
    @Column(unique = true, nullable = false)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    @Column(nullable = false)
    private String password;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "\\d{10}", message = "Phone number must be exactly 10 digits")
    @Column(nullable = false)
    private String phone;

    @NotBlank(message = "Department is required")
    @Column(nullable = false)
    private String department;

    @NotNull(message = "CGPA is required")
    @DecimalMin(value = "0.0", message = "CGPA must be at least 0.0")
    @DecimalMax(value = "10.0", message = "CGPA must be at most 10.0")
    @Column(nullable = false)
    private Double cgpa;

    // Year the student graduates, e.g. 2027 (null for accounts created before this field existed)
    @Min(value = 2000, message = "Enter a valid batch (graduation) year")
    @Max(value = 2100, message = "Enter a valid batch (graduation) year")
    @Column(name = "batch_year")
    private Integer batchYear;

    @NotNull(message = "Active backlogs is required")
    @Min(value = 0, message = "Active backlogs cannot be negative")
    @Max(value = 50, message = "Active backlogs looks too high")
    @Column(name = "active_backlogs", nullable = false)
    private Integer activeBacklogs = 0;

    // Skills, comma separated (filled from the resume, editable by the student)
    @Size(max = 1000, message = "Skills list is too long")
    @Column(length = 1000)
    private String skills;

    // Uploaded resume: stored file name on disk, the name the student uploaded, and when
    @Column(name = "resume_file")
    private String resumeFile;

    @Column(name = "resume_original_name")
    private String resumeOriginalName;

    @Column(name = "resume_uploaded_at")
    private java.time.LocalDateTime resumeUploadedAt;

    // --- Constructors ---

    public Student() {
    }

    public Student(String rollNumber, String name, String email, String password,
            String phone, String department, Double cgpa) {
        this.rollNumber = rollNumber;
        this.name = name;
        this.email = email;
        this.password = password;
        this.phone = phone;
        this.department = department;
        this.cgpa = cgpa;
    }

    // --- Getters ---

    public Long getId() {
        return id;
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getPhone() {
        return phone;
    }

    public String getDepartment() {
        return department;
    }

    public Double getCgpa() {
        return cgpa;
    }

    // --- Setters ---

    public void setId(Long id) {
        this.id = id;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public void setCgpa(Double cgpa) {
        this.cgpa = cgpa;
    }

    public Integer getBatchYear() {
        return batchYear;
    }

    public void setBatchYear(Integer batchYear) {
        this.batchYear = batchYear;
    }

    public Integer getActiveBacklogs() {
        return activeBacklogs;
    }

    public void setActiveBacklogs(Integer activeBacklogs) {
        this.activeBacklogs = activeBacklogs;
    }

    // --- Skills and resume ---

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public java.util.List<String> getSkillList() {
        return SkillCsv.split(skills);
    }

    public String getResumeFile() {
        return resumeFile;
    }

    public void setResumeFile(String resumeFile) {
        this.resumeFile = resumeFile;
    }

    public String getResumeOriginalName() {
        return resumeOriginalName;
    }

    public void setResumeOriginalName(String resumeOriginalName) {
        this.resumeOriginalName = resumeOriginalName;
    }

    public java.time.LocalDateTime getResumeUploadedAt() {
        return resumeUploadedAt;
    }

    public void setResumeUploadedAt(java.time.LocalDateTime resumeUploadedAt) {
        this.resumeUploadedAt = resumeUploadedAt;
    }

    public boolean hasResume() {
        return resumeFile != null;
    }
}
