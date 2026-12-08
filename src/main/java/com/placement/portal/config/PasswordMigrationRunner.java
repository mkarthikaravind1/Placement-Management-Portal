package com.placement.portal.config;

import com.placement.portal.entity.Admin;
import com.placement.portal.entity.Student;
import com.placement.portal.entity.Recruiter;
import com.placement.portal.repository.AdminRepository;
import com.placement.portal.repository.RecruiterRepository;
import com.placement.portal.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Runs once on every startup, after data.sql has been executed.
// Any password still stored as plain text (old rows, or the sample rows from data.sql)
// is replaced with its BCrypt hash, so no plain-text password stays in the database.
@Component
public class PasswordMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PasswordMigrationRunner.class);

    private final StudentRepository studentRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final RecruiterRepository recruiterRepository;

    public PasswordMigrationRunner(StudentRepository studentRepository,
            AdminRepository adminRepository,
            PasswordEncoder passwordEncoder,
            RecruiterRepository recruiterRepository) {
        this.recruiterRepository = recruiterRepository;
        this.studentRepository = studentRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        int count = 0;
        for (Student student : studentRepository.findAll()) {
            if (!isHashed(student.getPassword())) {
                studentRepository.updatePassword(student.getId(),
                        passwordEncoder.encode(student.getPassword()));
                count++;
            }
        }
        for (Admin admin : adminRepository.findAll()) {
            if (!isHashed(admin.getPassword())) {
                adminRepository.updatePassword(admin.getId(),
                        passwordEncoder.encode(admin.getPassword()));
                count++;
            }
        }
        for (Recruiter recruiter : recruiterRepository.findAll()) {
            if (!isHashed(recruiter.getPassword())) {
                recruiterRepository.updatePassword(recruiter.getId(),
                        passwordEncoder.encode(recruiter.getPassword()));
                count++;
            }
        }
        if (count > 0) {
            log.info("Hashed {} plain-text password(s) with BCrypt", count);
        }
    }

    // BCrypt hashes always look like $2a$10$... (60 characters)
    static boolean isHashed(String password) {
        return password != null && password.length() == 60 && password.startsWith("$2");
    }
}
