package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.JobRepository;
import com.placement.portal.repository.PasswordResetCodeRepository;
import com.placement.portal.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// "Applications close soon" reminders. Runs every morning (portal.reminders.cron) and can also be
// started from the admin Jobs page. Each eligible student who has not applied gets one email per
// job; if the admin moves the deadline, a reminder goes out again for the new date.
@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private final JobRepository jobRepository;
    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final PasswordResetCodeRepository resetCodeRepository;
    private final EligibilityService eligibilityService;
    private final NotificationService notificationService;
    private final int daysBefore;
    private final BellService bellService;

    public ReminderService(JobRepository jobRepository, StudentRepository studentRepository,
            ApplicationRepository applicationRepository, PasswordResetCodeRepository resetCodeRepository,
            EligibilityService eligibilityService, NotificationService notificationService,
            BellService bellService,
            @Value("${portal.reminders.days-before:2}") int daysBefore) {
        this.bellService = bellService;
        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
        this.resetCodeRepository = resetCodeRepository;
        this.eligibilityService = eligibilityService;
        this.notificationService = notificationService;
        this.daysBefore = daysBefore;
    }

    @Scheduled(cron = "${portal.reminders.cron:0 0 9 * * *}")
    public void dailyJob() {
        int sent = sendDeadlineReminders(LocalDate.now());
        int expired = resetCodeRepository.deleteExpired(LocalDateTime.now());
        int old = bellService.deleteOld();
        log.info("Daily job: {} deadline reminder(s) sent, {} expired reset code(s) and {} old notification(s) removed",
                sent, expired, old);
    }

    // Returns how many reminder emails were sent
    public int sendDeadlineReminders(LocalDate today) {
        List<Job> closingSoon = jobRepository.findByDeadlineBetweenOrderByDeadlineAsc(today, today.plusDays(daysBefore));
        if (closingSoon.isEmpty()) {
            return 0;
        }
        List<Student> students = studentRepository.findAll();
        int sent = 0;
        for (Job job : closingSoon) {
            if (job.getDeadline().equals(job.getReminderSentFor())) {
                continue; // already reminded for this deadline
            }
            Set<Long> applied = applicationRepository.findByJobIdWithDetails(job.getId()).stream()
                    .map(Application::getStudent).map(Student::getId).collect(Collectors.toSet());
            long daysLeft = ChronoUnit.DAYS.between(today, job.getDeadline());
            for (Student student : students) {
                if (!applied.contains(student.getId()) && eligibilityService.check(student, job).isEmpty()) {
                    notificationService.deadlineReminder(student, job, daysLeft);
                    sent++;
                }
            }
            job.setReminderSentFor(job.getDeadline());
            jobRepository.save(job);
        }
        return sent;
    }
}
