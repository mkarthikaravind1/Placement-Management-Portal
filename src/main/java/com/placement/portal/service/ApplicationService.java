package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.ApplicationStatusHistory;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.ApplicationStatusHistoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final EligibilityService eligibilityService;
    private final NotificationService notificationService;
    private final InterviewService interviewService;
    private final AuditService auditService;

    public ApplicationService(ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            EligibilityService eligibilityService,
            NotificationService notificationService,
            InterviewService interviewService,
            AuditService auditService) {
        this.interviewService = interviewService;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.eligibilityService = eligibilityService;
    }

    // Apply for a job - enforces every rule of the placement policy engine
    public String apply(Student student, Job job) {

        // Rule 1: A student cannot apply twice for the same job
        if (applicationRepository.existsByStudentAndJob(student, job)) {
            return "You have already applied for this job";
        }

        // Rules 2+: deadline, CGPA, department, batch, backlogs, one-offer policy
        List<String> reasons = eligibilityService.check(student, job);
        if (!reasons.isEmpty()) {
            return "You are not eligible: " + String.join(". ", reasons);
        }

        Application application = new Application(student, job, LocalDate.now(), Application.Status.APPLIED);
        try {
            // saveAndFlush runs the INSERT now, so the unique (student_id, job_id)
            // constraint catches two simultaneous requests (e.g. a double-click).
            applicationRepository.saveAndFlush(application);
        } catch (DataIntegrityViolationException e) {
            return "You have already applied for this job";
        }
        historyRepository.save(new ApplicationStatusHistory(application, null,
                Application.Status.APPLIED, student.getEmail(), "Application submitted"));
        notificationService.applicationSubmitted(application);
        return "success";
    }

    // Move an application to a new pipeline stage (admin action), recording who did it
    @Transactional
    public String changeStatus(Long applicationId, Application.Status target, String changedBy, String note) {
        Optional<Application> applicationOpt = applicationRepository.findById(applicationId);
        if (applicationOpt.isEmpty()) {
            return "Application not found";
        }
        Application application = applicationOpt.get();
        Application.Status current = application.getStatus();
        if (!current.canMoveTo(target)) {
            return current.isFinal()
                    ? "This application is already " + current.getLabel() + " and can no longer change"
                    : "Cannot move from " + current.getLabel() + " to " + target.getLabel()
                            + " (the pipeline only moves forward)";
        }
        application.setStatus(target);
        applicationRepository.save(application);
        historyRepository.save(new ApplicationStatusHistory(application, current, target, changedBy,
                note == null || note.isBlank() ? null : note.trim()));
        notificationService.statusChanged(application, current, target, note);
        auditService.record("STATUS_CHANGED", application.getStudent().getName() + " (" + application.getJob().getJobTitle()
                + ", " + application.getJob().getCompany().getName() + "): " + current.getLabel() + " -> "
                + target.getLabel() + (note == null || note.isBlank() ? "" : " - " + note.trim()));
        return "success";
    }

    // The student pulls out of an application that is still in progress. It cannot be undone:
    // the student cannot apply to the same job again.
    @Transactional
    public String withdraw(Student student, Long applicationId, String reason) {
        Optional<Application> applicationOpt = applicationRepository.findById(applicationId)
                .filter(a -> a.getStudent().getId().equals(student.getId()));
        if (applicationOpt.isEmpty()) {
            return "Application not found";
        }
        Application application = applicationOpt.get();
        Application.Status current = application.getStatus();
        if (current.isFinal()) {
            return "This application is already " + current.getLabel() + " and cannot be withdrawn";
        }
        String why = reason == null || reason.isBlank() ? null : reason.trim();
        if (why != null && why.length() > 300) {
            why = why.substring(0, 300);
        }
        application.setStatus(Application.Status.WITHDRAWN);
        applicationRepository.save(application);
        historyRepository.save(new ApplicationStatusHistory(application, current, Application.Status.WITHDRAWN,
                student.getEmail(), why == null ? "Withdrawn by the student" : "Withdrawn: " + why));
        interviewService.cancelUpcomingFor(application);
        notificationService.applicationWithdrawn(application, why);
        auditService.record("APPLICATION_WITHDRAWN", application.getJob().getJobTitle() + " at "
                + application.getJob().getCompany().getName() + (why == null ? "" : " - " + why));
        return "success";
    }

    // Timeline (oldest first) for each of the given applications
    public Map<Long, List<ApplicationStatusHistory>> timelines(Collection<Application> applications) {
        if (applications.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = applications.stream().map(Application::getId).toList();
        return historyRepository.findByApplicationIds(ids).stream()
                .collect(Collectors.groupingBy(h -> h.getApplication().getId(), LinkedHashMap::new,
                        Collectors.toList()));
    }

    // The furthest forward stage each application reached (for the progress bar).
    // A rejected application still shows how far it got before it was rejected.
    public Map<Long, Integer> furthestSteps(Collection<Application> applications,
            Map<Long, List<ApplicationStatusHistory>> timelines) {
        Map<Long, Integer> furthest = new LinkedHashMap<>();
        for (Application a : applications) {
            int step = a.getStatus().getStep();
            for (ApplicationStatusHistory h : timelines.getOrDefault(a.getId(), List.of())) {
                step = Math.max(step, h.getToStatus().getStep());
                if (h.getFromStatus() != null) {
                    step = Math.max(step, h.getFromStatus().getStep());
                }
            }
            furthest.put(a.getId(), Math.max(step, 1)); // every application was at least "Applied"
        }
        return furthest;
    }

    public List<Application> findByStudentWithDetails(Student student) {
        return applicationRepository.findByStudentWithDetails(student);
    }

    // Get all applications (for admin view)
    public List<Application> findAll() {
        return applicationRepository.findAllWithDetails();
    }

    // --- Admin list: search, filter, sort (also used by the exports) ---

    public record Filter(String q, Application.Status status, Long jobId, String sort) {
        public static final List<String> SORTS = List.of("newest", "oldest", "student", "company", "status");
    }

    public List<Application> search(Filter f) {
        String q = f.q() == null ? "" : f.q().trim().toLowerCase(java.util.Locale.ROOT);
        Comparator<Application> order = switch (f.sort() == null ? "newest" : f.sort()) {
            case "oldest" -> Comparator.comparing(Application::getApplicationDate).thenComparing(Application::getId);
            case "student" -> Comparator.comparing((Application a) -> a.getStudent().getName(), String.CASE_INSENSITIVE_ORDER);
            case "company" -> Comparator.comparing((Application a) -> a.getJob().getCompany().getName(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(a -> a.getJob().getJobTitle(), String.CASE_INSENSITIVE_ORDER);
            case "status" -> Comparator.comparing((Application a) -> a.getStatus().isFinal())
                    .thenComparing(a -> -a.getStatus().getStep());
            default -> Comparator.comparing(Application::getApplicationDate).thenComparing(Application::getId).reversed();
        };
        return applicationRepository.findAllWithDetails().stream()
                .filter(a -> f.status() == null || a.getStatus() == f.status())
                .filter(a -> f.jobId() == null || a.getJob().getId().equals(f.jobId()))
                .filter(a -> q.isEmpty() || contains(q, a.getStudent().getName(), a.getStudent().getRollNumber(),
                        a.getStudent().getEmail(), a.getJob().getJobTitle(), a.getJob().getCompany().getName()))
                .sorted(order)
                .toList();
    }

    private static boolean contains(String q, String... fields) {
        for (String field : fields) {
            if (field != null && field.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                return true;
            }
        }
        return false;
    }

    public record BulkResult(int moved, List<String> problems) {
    }

    // Move several applications at once. Each one goes through the normal checks
    // (forward-only pipeline, student email, history); the ones that cannot move are reported.
    public BulkResult bulkChangeStatus(List<Long> ids, Application.Status target, String changedBy, String note) {
        int moved = 0;
        List<String> problems = new java.util.ArrayList<>();
        for (Long id : ids == null ? List.<Long>of() : ids.stream().distinct().toList()) {
            String result = changeStatus(id, target, changedBy, note);
            if (result.equals("success")) {
                moved++;
            } else {
                String who = applicationRepository.findById(id).map(a -> a.getStudent().getName()).orElse("#" + id);
                problems.add(who + ": " + result);
            }
        }
        if (moved > 0) {
            auditService.record("BULK_STATUS_CHANGED", moved + " application(s) moved to " + target.getLabel());
        }
        return new BulkResult(moved, problems);
    }

    public java.util.Set<Long> placedStudentIds() {
        return new java.util.HashSet<>(applicationRepository.findStudentIdsWithStatus(Application.Status.SELECTED));
    }

    public List<Application> findByJobId(Long jobId) {
        return applicationRepository.findByJobIdWithDetails(jobId);
    }

    // Get application by ID
    public Optional<Application> findById(Long id) {
        return applicationRepository.findById(id);
    }

    // Check if a student has already applied for a job
    public boolean hasApplied(Student student, Job job) {
        return applicationRepository.existsByStudentAndJob(student, job);
    }

    // Count all applications (admin dashboard)
    public long countAll() {
        return applicationRepository.count();
    }

    // Count total applications by a student
    public long countByStudent(Student student) {
        return applicationRepository.countByStudent(student);
    }

    // Count applications by student and status
    public long countByStudentAndStatus(Student student, Application.Status status) {
        return applicationRepository.countByStudentAndStatus(student, status);
    }
}
