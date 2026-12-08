package com.placement.portal.api.dto;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Interview;

import java.time.LocalDateTime;

// A scheduled interview round
public record InterviewDto(
        Long id,
        Long applicationId,
        Application.Status round,
        String roundLabel,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        int durationMinutes,
        Interview.Mode mode,
        String location,
        boolean cancelled,
        String studentName,
        String jobTitle,
        String companyName) {

    public static InterviewDto of(Interview i) {
        Application a = i.getApplication();
        return new InterviewDto(i.getId(), a.getId(), i.getRound(), i.getRound().getLabel(), i.getStartsAt(),
                i.getEndsAt(), i.getDurationMinutes(), i.getMode(), i.getLocation(), i.isCancelled(),
                a.getStudent().getName(), a.getJob().getJobTitle(), a.getJob().getCompany().getName());
    }
}
