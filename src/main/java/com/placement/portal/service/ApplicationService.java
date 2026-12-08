package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;

    public ApplicationService(ApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    // Apply for a job - enforces all business rules
    public String apply(Student student, Job job) {

        // Rule 1: A student cannot apply twice for the same job
        if (applicationRepository.existsByStudentAndJob(student, job)) {
            return "You have already applied for this job";
        }

        // Rule 2: Student CGPA must meet the minimum requirement
        if (student.getCgpa() < job.getMinimumCgpa()) {
            return "Your CGPA does not meet the minimum requirement of "
                    + job.getMinimumCgpa();
        }

        // Rule 3: Cannot apply after the deadline
        if (LocalDate.now().isAfter(job.getDeadline())) {
            return "The application deadline for this job has passed";
        }

        // All rules passed - create the application
        Application application = new Application(
                student,
                job,
                LocalDate.now(),
                Application.Status.APPLIED);

        try {
            // saveAndFlush runs the INSERT now, so the unique (student_id, job_id)
            // constraint catches two simultaneous requests (e.g. a double-click).
            applicationRepository.saveAndFlush(application);
        } catch (DataIntegrityViolationException e) {
            return "You have already applied for this job";
        }
        return "success";
    }

    public List<Application> findByStudentWithDetails(Student student) {
        return applicationRepository.findByStudentWithDetails(student);
    }

    // Get all applications (for admin view)
    public List<Application> findAll() {
        return applicationRepository.findAll();
    }

    // Get application by ID
    public Optional<Application> findById(Long id) {
        return applicationRepository.findById(id);
    }

    // Check if a student has already applied for a job
    public boolean hasApplied(Student student, Job job) {
        return applicationRepository.existsByStudentAndJob(student, job);
    }

    // Update application status (admin action)
    public String updateStatus(Long applicationId, Application.Status newStatus) {
        Optional<Application> applicationOpt = applicationRepository.findById(applicationId);
        if (applicationOpt.isEmpty()) {
            return "Application not found";
        }
        Application application = applicationOpt.get();
        application.setStatus(newStatus);
        applicationRepository.save(application);
        return "success";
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
