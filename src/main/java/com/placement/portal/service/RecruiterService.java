package com.placement.portal.service;

import com.placement.portal.entity.Company;
import com.placement.portal.entity.Recruiter;
import com.placement.portal.repository.CompanyRepository;
import com.placement.portal.repository.RecruiterRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Recruiter accounts are created by the placement admin, one or more per company.
// A new account gets a random temporary password, emailed to the recruiter (and shown
// once to the admin in case email is not set up).
@Service
public class RecruiterService {

    // No look-alike characters (0/O, 1/l/I) so the password is easy to type from an email
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RecruiterRepository recruiterRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public RecruiterService(RecruiterRepository recruiterRepository, CompanyRepository companyRepository,
            PasswordEncoder passwordEncoder, NotificationService notificationService) {
        this.recruiterRepository = recruiterRepository;
        this.companyRepository = companyRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    // Outcome of creating an account or resetting its password
    public record Result(String error, String temporaryPassword) {
        public boolean ok() {
            return error == null;
        }
    }

    public List<Recruiter> findByCompany(Long companyId) {
        return recruiterRepository.findByCompanyIdOrderByNameAsc(companyId);
    }

    public Optional<Recruiter> findById(Long id) {
        return recruiterRepository.findById(id);
    }

    public Result create(Long companyId, String name, String rawEmail) {
        Optional<Company> company = companyRepository.findById(companyId);
        if (company.isEmpty()) {
            return new Result("Company not found", null);
        }
        if (name == null || name.isBlank()) {
            return new Result("Name is required", null);
        }
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return new Result("Enter a valid email", null);
        }
        if (recruiterRepository.existsByEmail(email)) {
            return new Result("A recruiter with this email already exists", null);
        }
        String password = temporaryPassword();
        Recruiter recruiter = recruiterRepository.save(
                new Recruiter(name.trim(), email, passwordEncoder.encode(password), company.get()));
        notificationService.recruiterInvite(recruiter, password);
        return new Result(null, password);
    }

    public Result resetPassword(Long recruiterId) {
        Optional<Recruiter> recruiter = recruiterRepository.findById(recruiterId);
        if (recruiter.isEmpty()) {
            return new Result("Recruiter not found", null);
        }
        String password = temporaryPassword();
        recruiterRepository.updatePassword(recruiterId, passwordEncoder.encode(password));
        notificationService.recruiterInvite(recruiter.get(), password);
        return new Result(null, password);
    }

    // Switch an account on or off; returns the new state, or empty if not found
    public Optional<Boolean> toggleActive(Long recruiterId) {
        return recruiterRepository.findById(recruiterId).map(r -> {
            r.setActive(!r.isActive());
            recruiterRepository.save(r);
            return r.isActive();
        });
    }

    public boolean delete(Long recruiterId) {
        if (!recruiterRepository.existsById(recruiterId)) {
            return false;
        }
        recruiterRepository.deleteById(recruiterId);
        return true;
    }

    // The account as it is now (null if deleted or switched off), checked on every recruiter page
    public Optional<Recruiter> activeAccount(Long recruiterId) {
        return recruiterRepository.findById(recruiterId).filter(Recruiter::isActive);
    }

    // Also used for students created by the CSV import
    public static String temporaryPassword() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
