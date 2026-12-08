package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Interview;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.InterviewRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

// Scheduling and cancelling interview rounds. The student gets an email with a calendar
// invite (.ics) and a bell notification each time.
@Service
public class InterviewService {

    public static final List<Application.Status> ROUNDS = List.of(
            Application.Status.APTITUDE, Application.Status.TECHNICAL, Application.Status.HR);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE dd MMM yyyy, hh:mm a");

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final ZoneId zone;
    private final String host;

    public InterviewService(InterviewRepository interviewRepository, ApplicationRepository applicationRepository,
            NotificationService notificationService, AuditService auditService,
            @Value("${portal.time-zone:}") String timeZone,
            @Value("${portal.base-url:http://localhost:8080}") String baseUrl) {
        this.interviewRepository = interviewRepository;
        this.applicationRepository = applicationRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.zone = timeZone == null || timeZone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(timeZone);
        String h;
        try {
            h = URI.create(baseUrl).getHost();
        } catch (IllegalArgumentException e) {
            h = null;
        }
        this.host = h == null ? "placement-portal" : h;
    }

    // What the schedule form sends
    public record Form(Application.Status round, String startsAt, Integer durationMinutes, Interview.Mode mode,
            String location, String notes) {
    }

    public record Result(String error, Interview interview) {
        public boolean ok() {
            return error == null;
        }

        static Result fail(String error) {
            return new Result(error, null);
        }
    }

    // companyId = the recruiter's company (only its applications may be scheduled); null for the admin
    @Transactional
    public Result schedule(Long applicationId, Form form, String scheduledBy, Long companyId) {
        Optional<Application> appOpt = applicationRepository.findById(applicationId)
                .filter(a -> companyId == null || a.getJob().getCompany().getId().equals(companyId));
        if (appOpt.isEmpty()) {
            return Result.fail("Application not found");
        }
        Application application = appOpt.get();
        if (application.getStatus().isFinal()) {
            return Result.fail("This application is already " + application.getStatus().getLabel()
                    + ", so no interview can be scheduled");
        }
        if (form.round() == null || !ROUNDS.contains(form.round())) {
            return Result.fail("Choose the interview round");
        }
        LocalDateTime start;
        try {
            start = LocalDateTime.parse(form.startsAt() == null ? "" : form.startsAt().trim());
        } catch (DateTimeParseException e) {
            return Result.fail("Enter the interview date and time");
        }
        if (!start.isAfter(LocalDateTime.now())) {
            return Result.fail("The interview must be in the future");
        }
        if (start.isAfter(LocalDateTime.now().plusYears(1))) {
            return Result.fail("The interview must be within the next year");
        }
        int duration = form.durationMinutes() == null ? 0 : form.durationMinutes();
        if (duration < 15 || duration > 480) {
            return Result.fail("Duration must be between 15 minutes and 8 hours");
        }
        if (form.mode() == null) {
            return Result.fail("Choose online or in person");
        }
        String location = form.location() == null ? "" : form.location().trim();
        if (location.isEmpty() || location.length() > 300) {
            return Result.fail(form.mode() == Interview.Mode.ONLINE ? "Enter the meeting link"
                    : "Enter the venue (for example: Block A, Room 204)");
        }
        if (form.mode() == Interview.Mode.ONLINE && !location.matches("(?i)https?://\\S+")) {
            return Result.fail("The meeting link must start with http:// or https://");
        }
        String notes = form.notes() == null || form.notes().isBlank() ? null : form.notes().trim();
        if (notes != null && notes.length() > 500) {
            return Result.fail("Notes must be 500 characters or fewer");
        }

        // The student cannot be in two interviews at once
        LocalDateTime end = start.plusMinutes(duration);
        Long studentId = application.getStudent().getId();
        for (Interview other : interviewRepository.findPossiblyOverlapping(studentId, start.minusHours(8), end)) {
            if (other.getEndsAt().isAfter(start)) {
                return Result.fail("The student already has an interview at " + other.getStartsAt().format(WHEN)
                        + " that overlaps this time");
            }
        }

        Interview interview = interviewRepository.save(new Interview(application, form.round(), start, duration,
                form.mode(), location, notes, scheduledBy));
        notificationService.interviewScheduled(interview, IcsCalendar.build(interview, zone, host));
        auditService.record("INTERVIEW_SCHEDULED", form.round().getLabel() + " for " + application.getStudent().getName()
                + " (" + application.getJob().getJobTitle() + ", " + application.getJob().getCompany().getName()
                + ") on " + start.format(WHEN));
        return new Result(null, interview);
    }

    @Transactional
    public Result cancel(Long interviewId, Long companyId) {
        Optional<Interview> opt = interviewRepository.findById(interviewId)
                .filter(i -> companyId == null
                        || i.getApplication().getJob().getCompany().getId().equals(companyId));
        if (opt.isEmpty()) {
            return Result.fail("Interview not found");
        }
        Interview interview = opt.get();
        if (!interview.isUpcoming()) {
            return Result.fail("Only upcoming interviews can be cancelled");
        }
        cancelAndNotify(interview);
        auditService.record("INTERVIEW_CANCELLED", interview.getRound().getLabel() + " for "
                + interview.getApplication().getStudent().getName() + " on " + interview.getStartsAt().format(WHEN));
        return new Result(null, interview);
    }

    // When an application ends (withdrawn), its upcoming interviews are cancelled too
    @Transactional
    public int cancelUpcomingFor(Application application) {
        int count = 0;
        for (Interview interview : interviewRepository.findByApplicationIds(List.of(application.getId()))) {
            if (interview.isUpcoming()) {
                cancelAndNotify(interview);
                count++;
            }
        }
        return count;
    }

    private void cancelAndNotify(Interview interview) {
        interview.cancel();
        interviewRepository.save(interview);
        notificationService.interviewCancelled(interview, IcsCalendar.build(interview, zone, host));
    }

    // All interviews of these applications, grouped by application id (oldest first)
    public Map<Long, List<Interview>> byApplication(Collection<Application> applications) {
        if (applications.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = applications.stream().map(Application::getId).toList();
        return interviewRepository.findByApplicationIds(ids).stream()
                .collect(Collectors.groupingBy(i -> i.getApplication().getId(), LinkedHashMap::new, Collectors.toList()));
    }

    public List<Interview> upcomingForStudent(Long studentId) {
        return interviewRepository.findUpcomingForStudent(studentId, LocalDateTime.now().minusHours(2)).stream()
                .filter(Interview::isUpcoming).toList();
    }

    // Admin list: from a week ago to two months ahead
    public List<Interview> recentAndUpcoming() {
        LocalDateTime now = LocalDateTime.now();
        return interviewRepository.findBetween(now.minusDays(7), now.plusMonths(2));
    }

    public Optional<Interview> findForStudent(Long interviewId, Long studentId) {
        return interviewRepository.findById(interviewId)
                .filter(i -> i.getApplication().getStudent().getId().equals(studentId));
    }

    public byte[] ics(Interview interview) {
        return IcsCalendar.build(interview, zone, host);
    }
}
