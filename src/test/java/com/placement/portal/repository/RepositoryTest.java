package com.placement.portal.repository;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.AuditLog;
import com.placement.portal.entity.Company;
import com.placement.portal.entity.Interview;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The custom queries of the repositories, run against an in-memory H2 database in MySQL mode
// (its own database, not the one the @SpringBootTest classes share)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:repository-test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
class RepositoryTest {

    @Autowired
    private CompanyRepository companies;
    @Autowired
    private JobRepository jobs;
    @Autowired
    private StudentRepository students;
    @Autowired
    private ApplicationRepository applications;
    @Autowired
    private InterviewRepository interviews;
    @Autowired
    private AuditLogRepository auditLogs;

    private Company acme;
    private Company globex;
    private Job open;
    private Job closed;
    private Job globexJob;
    private Student asha;
    private Student ben;

    @BeforeEach
    void seed() {
        acme = companies.save(new Company("Acme", "a@acme.test", "Chennai", null));
        globex = companies.save(new Company("Globex", "g@globex.test", "Pune", null));
        open = jobs.save(new Job("Dev", null, "Chennai", 6.0, 6.0, LocalDate.now().plusDays(3), acme));
        closed = jobs.save(new Job("Old", null, "Chennai", 6.0, 6.0, LocalDate.now().minusDays(1), acme));
        globexJob = jobs.save(new Job("Analyst", null, "Pune", 5.0, 6.0, LocalDate.now().plusDays(9), globex));
        asha = students.save(student("R1", "Asha", "asha@test.local"));
        ben = students.save(student("R2", "Ben", "ben@test.local"));
    }

    private static Student student(String roll, String name, String email) {
        Student s = new Student(roll, name, email, "hash-not-used", "9876500000", "CSE", 8.0);
        s.setActiveBacklogs(0);
        return s;
    }

    @Test
    void activeJobsAreThoseWhoseDeadlineHasNotPassed() {
        List<Job> active = jobs.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now());
        assertEquals(List.of(open.getId(), globexJob.getId()), active.stream().map(Job::getId).toList());
        assertEquals(2, jobs.findByCompanyId(acme.getId()).size());
    }

    @Test
    void aStudentCannotApplyTwiceToTheSameJob() {
        applications.saveAndFlush(new Application(asha, open, LocalDate.now(), Application.Status.APPLIED));
        assertTrue(applications.existsByStudentAndJob(asha, open));
        assertFalse(applications.existsByStudentAndJob(ben, open));
        assertThrows(DataIntegrityViolationException.class, () -> applications.saveAndFlush(
                new Application(asha, open, LocalDate.now(), Application.Status.APPLIED)));
    }

    @Test
    void studentApplicationsComeNewestFirstWithJobAndCompany() {
        applications.save(new Application(asha, closed, LocalDate.now().minusDays(5), Application.Status.REJECTED));
        applications.save(new Application(asha, open, LocalDate.now(), Application.Status.APPLIED));
        applications.save(new Application(ben, open, LocalDate.now(), Application.Status.APPLIED));
        List<Application> mine = applications.findByStudentWithDetails(asha);
        assertEquals(List.of("Dev", "Old"), mine.stream().map(a -> a.getJob().getJobTitle()).toList());
        assertEquals("Acme", mine.get(0).getJob().getCompany().getName());
        assertEquals(1, applications.countByStudentAndStatus(asha, Application.Status.REJECTED));
    }

    @Test
    void placedStudentsAreThoseWithASelectedApplication() {
        applications.save(new Application(asha, open, LocalDate.now(), Application.Status.SELECTED));
        applications.save(new Application(ben, open, LocalDate.now(), Application.Status.HR));
        assertEquals(List.of(asha.getId()), applications.findStudentIdsWithStatus(Application.Status.SELECTED));
    }

    @Test
    void deletingByCompanyOnlyRemovesThatCompanysApplications() {
        applications.save(new Application(asha, open, LocalDate.now(), Application.Status.APPLIED));
        applications.save(new Application(ben, globexJob, LocalDate.now(), Application.Status.APPLIED));
        applications.flush();
        applications.deleteByCompanyId(acme.getId());
        List<Application> left = applications.findAllWithDetails();
        assertEquals(1, left.size());
        assertEquals("Globex", left.get(0).getJob().getCompany().getName());
    }

    @Test
    void interviewQueriesSkipCancelledAndFindOverlaps() {
        Application app = applications.save(new Application(asha, open, LocalDate.now(), Application.Status.TECHNICAL));
        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        interviews.save(new Interview(app, Application.Status.TECHNICAL, start, 60, Interview.Mode.ONLINE,
                "https://meet.example/1", null, "admin"));
        Interview cancelled = new Interview(app, Application.Status.TECHNICAL, start.plusDays(1), 60,
                Interview.Mode.IN_PERSON, "Room 4", null, "admin");
        cancelled.cancel();
        interviews.save(cancelled);

        assertEquals(1, interviews.findUpcomingForStudent(asha.getId(), LocalDateTime.now()).size());
        assertEquals(2, interviews.findBetween(start.minusHours(1), start.plusDays(2)).size());
        // a new 30-minute slot starting 30 minutes into the first interview overlaps it
        assertEquals(1, interviews.findPossiblyOverlapping(asha.getId(), start.minusHours(4),
                start.plusMinutes(60)).size());
        assertTrue(interviews.findPossiblyOverlapping(ben.getId(), start.minusHours(4), start.plusMinutes(60)).isEmpty());
    }

    @Test
    void auditSearchFiltersByRoleActionAndText() {
        auditLogs.save(new AuditLog("ADMIN", "admin@test.local", "STATUS_CHANGED", "Asha moved to HR", "127.0.0.1"));
        auditLogs.save(new AuditLog("STUDENT", "asha@test.local", "LOGIN", "Signed in", "127.0.0.1"));
        PageRequest page = PageRequest.of(0, 10);
        assertEquals(1, auditLogs.search("ADMIN", null, null, page).getTotalElements());
        assertEquals(1, auditLogs.search(null, "LOGIN", null, page).getTotalElements());
        assertEquals(1, auditLogs.search(null, null, "%moved%", page).getTotalElements());
        assertEquals(2, auditLogs.search(null, null, "%test.local%", page).getTotalElements());
        assertEquals(List.of("LOGIN", "STATUS_CHANGED"), auditLogs.findActions());
    }
}
