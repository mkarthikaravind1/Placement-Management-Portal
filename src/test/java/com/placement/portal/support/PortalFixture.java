package com.placement.portal.support;

import com.placement.portal.entity.Admin;
import com.placement.portal.entity.Application;
import com.placement.portal.entity.Company;
import com.placement.portal.entity.Interview;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Recruiter;
import com.placement.portal.entity.Student;
import com.placement.portal.repository.AdminRepository;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.CompanyRepository;
import com.placement.portal.repository.InterviewRepository;
import com.placement.portal.repository.JobRepository;
import com.placement.portal.repository.LoginAttemptRepository;
import com.placement.portal.repository.RecruiterRepository;
import com.placement.portal.repository.StudentRepository;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Test data for the web and API tests: one admin, two companies with a recruiter and
// an open job each (plus a closed job at Acme), two students with one application each,
// and an upcoming interview for Asha.
// Every account's password is PASSWORD. Tests run in a rolled-back transaction.
public final class PortalFixture {

    public static final String PASSWORD = "secret123";

    public static final String ADMIN = "admin@test.local";
    public static final String RECRUITER_ACME = "hr@acme.test";
    public static final String RECRUITER_GLOBEX = "hr@globex.test";
    public static final String STUDENT_ASHA = "asha@student.test";
    public static final String STUDENT_BEN = "ben@student.test";

    public Company acme;
    public Company globex;
    public Job acmeOpenJob;
    public Job acmeClosedJob;
    public Job globexOpenJob;
    public Student asha;
    public Student ben;
    public Application ashaAtAcme;
    public Application benAtGlobex;
    public Interview ashaInterview;

    public static PortalFixture seed(ApplicationContext ctx) {
        clearLoginAttempts(ctx);
        PortalFixture f = new PortalFixture();
        String hash = ctx.getBean(PasswordEncoder.class).encode(PASSWORD);
        CompanyRepository companies = ctx.getBean(CompanyRepository.class);
        JobRepository jobs = ctx.getBean(JobRepository.class);
        StudentRepository students = ctx.getBean(StudentRepository.class);
        ApplicationRepository applications = ctx.getBean(ApplicationRepository.class);

        ctx.getBean(AdminRepository.class).save(new Admin("Test Admin", ADMIN, hash));

        f.acme = companies.save(new Company("Acme Corp", "jobs@acme.test", "Chennai", "Rockets"));
        f.globex = companies.save(new Company("Globex", "jobs@globex.test", "Pune", "Everything"));
        RecruiterRepository recruiters = ctx.getBean(RecruiterRepository.class);
        recruiters.save(new Recruiter("Acme HR", RECRUITER_ACME, hash, f.acme));
        recruiters.save(new Recruiter("Globex HR", RECRUITER_GLOBEX, hash, f.globex));

        f.acmeOpenJob = jobs.save(new Job("Java Developer", "Spring work", "Chennai", 7.5, 6.0,
                LocalDate.now().plusDays(10), f.acme));
        f.acmeClosedJob = jobs.save(new Job("Old Role", "Closed", "Chennai", 5.0, 6.0,
                LocalDate.now().minusDays(3), f.acme));
        f.globexOpenJob = jobs.save(new Job("Data Analyst", "SQL work", "Pune", 6.0, 6.0,
                LocalDate.now().plusDays(5), f.globex));

        f.asha = students.save(student("T001", "Asha Rao", STUDENT_ASHA, hash, 8.4));
        f.ben = students.save(student("T002", "Ben Thomas", STUDENT_BEN, hash, 7.1));

        f.ashaAtAcme = applications.save(new Application(f.asha, f.acmeOpenJob, LocalDate.now().minusDays(2),
                Application.Status.APPLIED));
        f.benAtGlobex = applications.save(new Application(f.ben, f.globexOpenJob, LocalDate.now().minusDays(1),
                Application.Status.APPLIED));

        f.ashaInterview = ctx.getBean(InterviewRepository.class).save(new Interview(f.ashaAtAcme,
                Application.Status.TECHNICAL, LocalDateTime.now().plusDays(2).withNano(0), 45,
                Interview.Mode.ONLINE, "https://meet.example/abc", null, ADMIN));
        return f;
    }

    // Failed logins are saved in their own transaction (so they count even though the login
    // fails), which the test rollback does not undo: start every test with a clean slate.
    public static void clearLoginAttempts(ApplicationContext ctx) {
        new TransactionTemplate(ctx.getBean(PlatformTransactionManager.class),
                new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW))
                .executeWithoutResult(status -> ctx.getBean(LoginAttemptRepository.class).deleteAllInBatch());
    }

    private static Student student(String roll, String name, String email, String hash, double cgpa) {
        Student s = new Student(roll, name, email, hash, "9876500000", "Computer Science Engineering", cgpa);
        s.setBatchYear(2027);
        s.setActiveBacklogs(0);
        s.setSkills("Java, SQL");
        return s;
    }
}
