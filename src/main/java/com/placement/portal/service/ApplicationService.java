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

    public ApplicationService(ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            EligibilityService eligibilityService,
            NotificationService notificationService) {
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
