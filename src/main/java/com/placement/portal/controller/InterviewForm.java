package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Interview;
import com.placement.portal.service.InterviewService;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

// The fields of the "schedule interview" form (admin and recruiter use the same form)
public class InterviewForm {

    private Application.Status round;
    private String startsAt;
    private Integer durationMinutes = 45;
    private Interview.Mode mode = Interview.Mode.ONLINE;
    private String location;
    private String notes;

    // Sensible starting values: the current round (or the next one), tomorrow at 10 AM
    static InterviewForm defaultsFor(Application app) {
        InterviewForm form = new InterviewForm();
        Application.Status current = app.getStatus();
        form.round = InterviewService.ROUNDS.contains(current) ? current
                : InterviewService.ROUNDS.stream().filter(r -> r.getStep() > current.getStep()).findFirst()
                        .orElse(Application.Status.HR);
        form.startsAt = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.DAYS).withHour(10).toString();
        return form;
    }

    InterviewService.Form toForm() {
        return new InterviewService.Form(round, startsAt, durationMinutes, mode, location, notes);
    }

    public Application.Status getRound() {
        return round;
    }

    public void setRound(Application.Status round) {
        this.round = round;
    }

    public String getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(String startsAt) {
        this.startsAt = startsAt;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Interview.Mode getMode() {
        return mode;
    }

    public void setMode(Interview.Mode mode) {
        this.mode = mode;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
