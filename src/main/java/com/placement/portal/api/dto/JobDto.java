package com.placement.portal.api.dto;

import com.placement.portal.entity.Job;

import java.time.LocalDate;
import java.util.List;

// A job posting with its eligibility rules
public record JobDto(
        Long id,
        String title,
        CompanyRef company,
        String location,
        Double packageLpa,
        String salary,
        LocalDate deadline,
        boolean open,
        Double minimumCgpa,
        List<String> eligibleDepartments,
        Integer maxBacklogs,
        Integer eligibleBatchYear,
        List<String> requiredSkills,
        String description) {

    public static JobDto of(Job j) {
        return new JobDto(j.getId(), j.getJobTitle(), CompanyRef.of(j.getCompany()), j.getLocation(),
                j.getPackageLpa(), j.getSalary(), j.getDeadline(), j.isOpen(), j.getMinimumCgpa(),
                List.copyOf(j.getEligibleDepartments()), j.getMaxBacklogs(), j.getEligibleBatchYear(),
                List.copyOf(j.getRequiredSkillList()), j.getDescription());
    }
}
