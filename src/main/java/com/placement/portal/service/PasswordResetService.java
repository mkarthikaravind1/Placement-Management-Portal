package com.placement.portal.service;

import com.placement.portal.entity.PasswordResetCode;
import com.placement.portal.entity.PasswordResetCode.AccountType;
import com.placement.portal.repository.PasswordResetCodeRepository;
import com.placement.portal.repository.RecruiterRepository;
import com.placement.portal.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

// "Forgot password" with a 6-digit code sent by email.
//  - The page never says whether an email address has an account (no account fishing).
//  - Only a BCrypt hash of the code is stored; it expires after CODE_MINUTES.
//  - At most MAX_ATTEMPTS wrong guesses per code, and one new code per minute per address.
@Service
public class PasswordResetService {

    public static final int CODE_MINUTES = 10;
    public static final int MAX_ATTEMPTS = 5;
    static final int RESEND_SECONDS = 60;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final PasswordResetCodeRepository codeRepository;
    private final StudentRepository studentRepository;
    private final RecruiterRepository recruiterRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public PasswordResetService(PasswordResetCodeRepository codeRepository,
            StudentRepository studentRepository,
            RecruiterRepository recruiterRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService,
            AuditService auditService) {
        this.auditService = auditService;
        this.codeRepository = codeRepository;
        this.studentRepository = studentRepository;
        this.recruiterRepository = recruiterRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    private record Account(Long id, String name, String email) {
    }

    // Emails a code if the account exists. Says nothing either way.
    public void requestCode(AccountType type, String rawEmail) {
        String email = clean(rawEmail);
        Optional<Account> account = find(type, email);
        if (account.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        Optional<PasswordResetCode> latest = codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc(email, type);
        if (latest.isPresent() && latest.get().getCreatedAt().isAfter(now.minusSeconds(RESEND_SECONDS))) {
            return; // a code was sent less than a minute ago
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        codeRepository.deleteAllFor(email, type);
        codeRepository.save(new PasswordResetCode(email, type, passwordEncoder.encode(code), now,
                now.plusMinutes(CODE_MINUTES)));
        notificationService.passwordResetCode(account.get().email(), account.get().name(), code, CODE_MINUTES);
    }

    // Returns "success" or a message to show
    public String resetPassword(AccountType type, String rawEmail, String code, String newPassword,
            String confirmPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            return "The new password must be at least 6 characters";
        }
        if (!newPassword.equals(confirmPassword)) {
            return "The two passwords do not match";
        }
        String email = clean(rawEmail);
        Optional<PasswordResetCode> codeOpt = codeRepository.findTopByEmailAndAccountTypeOrderByCreatedAtDesc(email, type);
        Optional<Account> account = find(type, email);
        String invalid = "The code is wrong or has expired. Request a new code and try again";
        if (codeOpt.isEmpty() || account.isEmpty()) {
            return invalid;
        }
        PasswordResetCode saved = codeOpt.get();
        if (saved.getExpiresAt().isBefore(LocalDateTime.now()) || saved.getAttempts() >= MAX_ATTEMPTS) {
            return invalid;
        }
        String typed = code == null ? "" : code.trim();
        if (!typed.matches("\\d{6}") || !passwordEncoder.matches(typed, saved.getCodeHash())) {
            saved.setAttempts(saved.getAttempts() + 1);
            codeRepository.save(saved);
            int left = MAX_ATTEMPTS - saved.getAttempts();
            return left > 0 ? "That code is not correct. " + left + " attempt(s) left" : invalid;
        }

        String hash = passwordEncoder.encode(newPassword);
        if (type == AccountType.STUDENT) {
            studentRepository.updatePassword(account.get().id(), hash);
        } else {
            recruiterRepository.updatePassword(account.get().id(), hash);
        }
        codeRepository.deleteAllFor(email, type); // a code works only once
        auditService.recordAs(type.name(), email, "PASSWORD_RESET", "Password changed with an emailed code");
        return "success";
    }

    private Optional<Account> find(AccountType type, String email) {
        if (email.isEmpty()) {
            return Optional.empty();
        }
        if (type == AccountType.STUDENT) {
            return studentRepository.findByEmail(email).map(s -> new Account(s.getId(), s.getName(), s.getEmail()));
        }
        return recruiterRepository.findByEmail(email)
                .filter(r -> r.isActive())
                .map(r -> new Account(r.getId(), r.getName(), r.getEmail()));
    }

    private static String clean(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
