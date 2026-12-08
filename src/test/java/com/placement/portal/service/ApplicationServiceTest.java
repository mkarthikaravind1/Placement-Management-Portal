package com.placement.portal.service;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.ApplicationStatusHistory;
import com.placement.portal.entity.Company;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.ApplicationStatusHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Unit tests for applying and moving applications through the pipeline (no database needed)
@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private ApplicationStatusHistoryRepository historyRepository;
    @Mock
    private EligibilityService eligibilityService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private InterviewService interviewService;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private ApplicationService applicationService;

    private Student student;
    private Job job;

    @BeforeEach
    void setUp() {
        student = new Student("21CSE002", "Priya Sharma", "priya@student.com", "secret1",
                "9876543211", "Computer Science Engineering", 8.0);
        Company company = new Company("Zoho", "hr@zoho.com", "Chennai", "Product company");
        job = new Job("Software Developer", "Build products", "Chennai", 8.0,
                7.5, LocalDate.now().plusDays(10), company);
    }

    @Test
    void eligibleStudentCanApplyAndHistoryIsRecorded() {
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);
        when(eligibilityService.check(student, job)).thenReturn(List.of());

        assertEquals("success", applicationService.apply(student, job));

        ArgumentCaptor<Application> saved = ArgumentCaptor.forClass(Application.class);
        verify(applicationRepository).saveAndFlush(saved.capture());
        assertEquals(Application.Status.APPLIED, saved.getValue().getStatus());
        assertEquals(LocalDate.now(), saved.getValue().getApplicationDate());

        ArgumentCaptor<ApplicationStatusHistory> history = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals(Application.Status.APPLIED, history.getValue().getToStatus());
        verify(notificationService).applicationSubmitted(saved.getValue());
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
        when(eligibilityService.check(student, job)).thenReturn(List.of());
        when(applicationRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("uk_applications_student_job"));

        assertEquals("You have already applied for this job", applicationService.apply(student, job));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void ineligibleStudentGetsEveryReason() {
        when(applicationRepository.existsByStudentAndJob(student, job)).thenReturn(false);
        when(eligibilityService.check(student, job)).thenReturn(List.of("Reason A", "Reason B"));

        assertEquals("You are not eligible: Reason A. Reason B", applicationService.apply(student, job));
        verify(applicationRepository, never()).saveAndFlush(any());
    }

    @Test
    void changeStatusOfMissingApplication() {
        when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals("Application not found",
                applicationService.changeStatus(99L, Application.Status.SELECTED, "admin@x.com", null));
    }

    @Test
    void changeStatusMovesForwardAndRecordsWhoDidIt() {
        Application app = new Application(student, job, LocalDate.now(), Application.Status.APPLIED);
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(app));

        assertEquals("success",
                applicationService.changeStatus(1L, Application.Status.TECHNICAL, "admin@x.com", " cleared "));

        assertEquals(Application.Status.TECHNICAL, app.getStatus());
        ArgumentCaptor<ApplicationStatusHistory> history = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals(Application.Status.APPLIED, history.getValue().getFromStatus());
        assertEquals("admin@x.com", history.getValue().getChangedBy());
        assertEquals("cleared", history.getValue().getNote());
        verify(notificationService).statusChanged(app, Application.Status.APPLIED, Application.Status.TECHNICAL, " cleared ");
    }

    @Test
    void changeStatusCannotGoBackwards() {
        Application app = new Application(student, job, LocalDate.now(), Application.Status.HR);
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(app));

        assertTrue(applicationService.changeStatus(1L, Application.Status.APTITUDE, "admin@x.com", null)
                .startsWith("Cannot move from"));
        assertEquals(Application.Status.HR, app.getStatus());
        verify(applicationRepository, never()).save(any());
        verify(notificationService, never()).statusChanged(any(), any(), any(), any());
    }

    @Test
    void finalStatusIsLocked() {
        Application app = new Application(student, job, LocalDate.now(), Application.Status.SELECTED);
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(app));

        assertTrue(applicationService.changeStatus(1L, Application.Status.REJECTED, "admin@x.com", null)
                .contains("can no longer change"));
    }

    @Test
    void progressRemembersHowFarARejectedApplicationGot() {
        Application app = new Application(student, job, LocalDate.now(), Application.Status.REJECTED);
        app.setId(7L);
        ApplicationStatusHistory h = new ApplicationStatusHistory(app, Application.Status.TECHNICAL,
                Application.Status.REJECTED, "admin@x.com", null);

        Map<Long, Integer> steps = applicationService.furthestSteps(List.of(app), Map.of(7L, List.of(h)));

        assertEquals(Application.Status.TECHNICAL.getStep(), steps.get(7L));
    }

    @Test
    void studentCanWithdrawAnOpenApplication() {
        student.setId(1L);
        Application app = new Application(student, job, LocalDate.now(), Application.Status.TECHNICAL);
        when(applicationRepository.findById(5L)).thenReturn(Optional.of(app));

        assertEquals("success", applicationService.withdraw(student, 5L, " Took another offer "));

        assertEquals(Application.Status.WITHDRAWN, app.getStatus());
        verify(interviewService).cancelUpcomingFor(app);
        verify(notificationService).applicationWithdrawn(app, "Took another offer");
    }

    @Test
    void cannotWithdrawSomeoneElsesOrAFinishedApplication() {
        student.setId(1L);
        Student other = new Student("X1", "Other", "o@x.com", "secret1", "9876543219", "IT", 8.0);
        other.setId(2L);
        when(applicationRepository.findById(5L))
                .thenReturn(Optional.of(new Application(other, job, LocalDate.now(), Application.Status.APPLIED)));
        assertEquals("Application not found", applicationService.withdraw(student, 5L, null));

        Application selected = new Application(student, job, LocalDate.now(), Application.Status.SELECTED);
        when(applicationRepository.findById(6L)).thenReturn(Optional.of(selected));
        assertTrue(applicationService.withdraw(student, 6L, null).contains("cannot be withdrawn"));
        assertEquals(Application.Status.SELECTED, selected.getStatus());
    }
}
