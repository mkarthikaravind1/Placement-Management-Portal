package com.placement.portal.api.dto;

import com.placement.portal.entity.Student;

import java.util.List;

// A student profile (never includes the password hash or the stored resume file name)
public record StudentDto(
        Long id,
        String rollNumber,
        String name,
        String email,
        String phone,
        String department,
        Double cgpa,
        Integer batchYear,
        Integer activeBacklogs,
        List<String> skills,
        boolean hasResume) {

    public static StudentDto of(Student s) {
        return new StudentDto(s.getId(), s.getRollNumber(), s.getName(), s.getEmail(), s.getPhone(),
                s.getDepartment(), s.getCgpa(), s.getBatchYear(), s.getActiveBacklogs(),
                List.copyOf(s.getSkillList()), s.hasResume());
    }
}
