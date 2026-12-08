package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Company;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Unit tests for the three application business rules (no database needed)
@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @InjectMocks
    private ApplicationService applicationService;

    private Student student;
    private Job job;

    @BeforeEach
    void setUp() {
        student = new Student("21CSE002", "Priya Sharma", "priya@student.com", "secret1",
                "9876543211", "Computer Science Engineering", 8.0);
        Company company = new Company("Zoho", "hr@zoho.com", "Chennai", "Product company");
        job = new Job("Software Developer", "Build products", "Chennai", "8 LPA",
                7.5, LocalDate.now().plusDays(10), company);
    }

    @Test
    void eligibleStudentCanApply() {
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);

        assertEquals("success", applicationService.apply(student, job));

        ArgumentCaptor<Application> saved = ArgumentCaptor.forClass(Application.class);
        verify(applicationRepository).saveAndFlush(saved.capture());
        assertEquals(Application.Status.APPLIED, saved.getValue().getStatus());
        assertEquals(LocalDate.now(), saved.getValue().getApplicationDate());
    }

    @Test
    void cannotApplyTwice() {
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(true);

        assertEquals("You have already applied for this job", applicationService.apply(student, job));
        verify(applicationRepository, never()).saveAndFlush(any());
    }

    @Test
    void simultaneousDuplicateIsCaughtByUniqueConstraint() {
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);
        when(applicationRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("uk_applications_student_job"));

        assertEquals("You have already applied for this job", applicationService.apply(student, job));
    }

    @Test
    void cgpaBelowMinimumIsRejected() {
        student.setCgpa(7.0);
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);

        assertTrue(applicationService.apply(student, job).startsWith("Your CGPA does not meet"));
        verify(applicationRepository, never()).saveAndFlush(any());
    }

    @Test
    void cgpaExactlyAtMinimumIsAccepted() {
        student.setCgpa(7.5);
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);

        assertEquals("success", applicationService.apply(student, job));
    }

    @Test
    void cannotApplyAfterDeadline() {
        job.setDeadline(LocalDate.now().minusDays(1));
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);

        assertEquals("The application deadline for this job has passed",
                applicationService.apply(student, job));
        verify(applicationRepository, never()).saveAndFlush(any());
    }

    @Test
    void canApplyOnDeadlineDay() {
        job.setDeadline(LocalDate.now());
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);

        assertEquals("success", applicationService.apply(student, job));
    }

    @Test
    void updateStatusOfMissingApplication() {
        when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals("Application not found",
                applicationService.updateStatus(99L, Application.Status.SELECTED));
    }
}
