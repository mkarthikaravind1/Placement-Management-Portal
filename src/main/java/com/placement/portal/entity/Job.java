package com.placement.portal.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "jobs")
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Job title is required")
    @Column(name = "job_title", nullable = false)
    private String jobTitle;

    @Column(columnDefinition = "TEXT")
    private String description;

    @NotBlank(message = "Location is required")
    @Column(nullable = false)
    private String location;

    // Annual package in LPA (lakhs per annum). Numeric so packages can be compared
    // (dream-company rule) and analysed (highest / median package).
    @NotNull(message = "Package (LPA) is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Package must be greater than 0")
    @DecimalMax(value = "500.0", message = "Package looks too high")
    @Column(name = "package_lpa", nullable = false)
    private Double packageLpa;

    // Display text such as "6.5 LPA" - always derived from packageLpa before saving.
    @Column(nullable = false)
    private String salary;

    @NotNull(message = "Minimum CGPA is required")
    @DecimalMin(value = "0.0", message = "Minimum CGPA must be at least 0.0")
    @DecimalMax(value = "10.0", message = "Minimum CGPA must be at most 10.0")
    @Column(name = "minimum_cgpa", nullable = false)
    private Double minimumCgpa;

    @NotNull(message = "Deadline is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(nullable = false)
    private LocalDate deadline;

    // --- Eligibility criteria (empty / null = no restriction) ---

    // Departments allowed to apply. Empty set = open to all departments.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_departments", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "department", nullable = false)
    private Set<String> eligibleDepartments = new LinkedHashSet<>();

    // Maximum active backlogs allowed. null = no limit.
    @Min(value = 0, message = "Max backlogs cannot be negative")
    @Column(name = "max_backlogs")
    private Integer maxBacklogs;

    // Graduation year this drive is for. null = any batch.
    @Min(value = 2000, message = "Enter a valid batch year")
    @Max(value = 2100, message = "Enter a valid batch year")
    @Column(name = "eligible_batch_year")
    private Integer eligibleBatchYear;

    // Skills the company is looking for, comma separated (used for the resume match score)
    @Size(max = 500, message = "Required skills list is too long")
    @Column(name = "required_skills", length = 500)
    private String requiredSkills;

    // Deadline for which the "closing soon" reminder emails were already sent
    // (if the admin moves the deadline, reminders go out again for the new date)
    @Column(name = "reminder_sent_for")
    private LocalDate reminderSentFor;

    @ManyToOne
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    // --- Constructors ---

    public Job() {
    }

    public Job(String jobTitle, String description, String location, Double packageLpa,
            Double minimumCgpa, LocalDate deadline, Company company) {
        this.jobTitle = jobTitle;
        this.description = description;
        this.location = location;
        this.packageLpa = packageLpa;
        this.minimumCgpa = minimumCgpa;
        this.deadline = deadline;
        this.company = company;
    }

    @PrePersist
    @PreUpdate
    void deriveSalaryText() {
        if (packageLpa != null) {
            this.salary = formatLpa(packageLpa);
        }
    }

    // 6.0 -> "6 LPA", 6.5 -> "6.5 LPA"
    public static String formatLpa(double lpa) {
        String number = (lpa == Math.floor(lpa)) ? String.valueOf((long) lpa)
                : String.valueOf(Math.round(lpa * 100) / 100.0);
        return number + " LPA";
    }

    public boolean isOpen() {
        return deadline != null && !deadline.isBefore(LocalDate.now());
    }

    // --- Getters ---

    public Long getId() {
        return id;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public Double getPackageLpa() {
        return packageLpa;
    }

    public String getSalary() {
        return packageLpa != null ? formatLpa(packageLpa) : salary;
    }

    public Double getMinimumCgpa() {
        return minimumCgpa;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public Set<String> getEligibleDepartments() {
        return eligibleDepartments;
    }

    public Integer getMaxBacklogs() {
        return maxBacklogs;
    }

    public Integer getEligibleBatchYear() {
        return eligibleBatchYear;
    }

    public Company getCompany() {
        return company;
    }

    // --- Setters ---

    public void setId(Long id) {
        this.id = id;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setPackageLpa(Double packageLpa) {
        this.packageLpa = packageLpa;
    }

    public void setMinimumCgpa(Double minimumCgpa) {
        this.minimumCgpa = minimumCgpa;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public void setEligibleDepartments(Set<String> eligibleDepartments) {
        this.eligibleDepartments = eligibleDepartments == null ? new LinkedHashSet<>()
                : new LinkedHashSet<>(eligibleDepartments);
    }

    public void setMaxBacklogs(Integer maxBacklogs) {
        this.maxBacklogs = maxBacklogs;
    }

    public void setEligibleBatchYear(Integer eligibleBatchYear) {
        this.eligibleBatchYear = eligibleBatchYear;
    }

    public void setCompany(Company company) {
        this.company = company;
    }

    // --- Skills and reminders ---

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(String requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public java.util.List<String> getRequiredSkillList() {
        return SkillCsv.split(requiredSkills);
    }

    public LocalDate getReminderSentFor() {
        return reminderSentFor;
    }

    public void setReminderSentFor(LocalDate reminderSentFor) {
        this.reminderSentFor = reminderSentFor;
    }
}
