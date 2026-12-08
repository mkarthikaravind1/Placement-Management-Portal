package com.placement.portal.api.dto;

import com.placement.portal.entity.Application;

import java.time.LocalDate;

// One application of a student to a job, with its current pipeline stage
public record ApplicationDto(
        Long id,
        LocalDate applicationDate,
        Application.Status status,
        String statusLabel,
        boolean finalStatus,
        StudentRef student,
        JobRef job) {

    public record StudentRef(Long id, String rollNumber, String name, String email, String department, Double cgpa) {
    }

    public record JobRef(Long id, String title, CompanyRef company) {
    }

    public static ApplicationDto of(Application a) {
        var s = a.getStudent();
        var j = a.getJob();
        return new ApplicationDto(a.getId(), a.getApplicationDate(), a.getStatus(), a.getStatus().getLabel(),
                a.getStatus().isFinal(),
                new StudentRef(s.getId(), s.getRollNumber(), s.getName(), s.getEmail(), s.getDepartment(), s.getCgpa()),
                new JobRef(j.getId(), j.getJobTitle(), CompanyRef.of(j.getCompany())));
    }
}
