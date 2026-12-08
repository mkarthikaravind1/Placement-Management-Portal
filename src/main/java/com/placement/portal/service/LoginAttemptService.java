package com.placement.portal.service;

import com.placement.portal.entity.LoginAttempt;
import com.placement.portal.repository.LoginAttemptRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

// Login lockout: after max-failures wrong passwords for the same email in the same login area
// within window-minutes, that email is locked for lock-minutes (web pages and API alike).
// Unknown emails are counted the same way, so the lockout never reveals whether an account exists.
// Kept in the database, so restarting the server does not unlock anyone.
@Service
public class LoginAttemptService {

    private final LoginAttemptRepository repository;
    private final Clock clock;
    private final int maxFailures;
    private final Duration window;
    private final Duration lock;

    @Autowired
    public LoginAttemptService(LoginAttemptRepository repository,
            @Value("${portal.login.max-failures:5}") int maxFailures,
            @Value("${portal.login.window-minutes:15}") int windowMinutes,
            @Value("${portal.login.lock-minutes:15}") int lockMinutes) {
        this(repository, Clock.systemDefaultZone(), maxFailures, windowMinutes, lockMinutes);
    }

    public LoginAttemptService(LoginAttemptRepository repository, Clock clock, int maxFailures,
            int windowMinutes, int lockMinutes) {
        this.repository = repository;
        this.clock = clock;
        this.maxFailures = Math.max(1, maxFailures);
        this.window = Duration.ofMinutes(Math.max(1, windowMinutes));
        this.lock = Duration.ofMinutes(Math.max(1, lockMinutes));
    }

    public int getLockMinutes() {
        return (int) lock.toMinutes();
    }

    // When the email is locked, the time the lock ends. Read outside any caller's transaction,
    // so it always sees the latest saved count (recordFailure saves in its own transaction).
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<LocalDateTime> lockedUntil(String area, String email) {
        LocalDateTime now = LocalDateTime.now(clock);
        return repository.findByAccountTypeAndEmail(area, normalize(email))
                .map(LoginAttempt::getLockedUntil)
                .filter(until -> until.isAfter(now));
    }

    // A wrong password (or unknown email). Its own transaction, so it is saved even though
    // the login itself fails. Returns true if this failure locked the email.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean recordFailure(String area, String email) {
        LocalDateTime now = LocalDateTime.now(clock);
        String key = normalize(email);
        LoginAttempt attempt = repository.findByAccountTypeAndEmail(area, key)
                .orElseGet(() -> new LoginAttempt(area, key, now));
        if (attempt.getWindowStart().plus(window).isBefore(now)
                || (attempt.getLockedUntil() != null && !attempt.getLockedUntil().isAfter(now))) {
            // the old window (or an old lock) is over: start counting again
            attempt.setFailures(0);
            attempt.setWindowStart(now);
            attempt.setLockedUntil(null);
        }
        attempt.setFailures(attempt.getFailures() + 1);
        boolean lockedNow = attempt.getFailures() >= maxFailures;
        if (lockedNow) {
            attempt.setLockedUntil(now.plus(lock));
        }
        try {
            repository.saveAndFlush(attempt);
        } catch (DataIntegrityViolationException e) {
            // two failures for a new email at the same moment: the other one created the row
            return false;
        }
        return lockedNow;
    }

    // A successful login clears the count
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(String area, String email) {
        repository.deleteByAccountTypeAndEmail(area, normalize(email));
    }

    // Every hour: forget windows and locks that are over
    @Scheduled(cron = "${portal.login.cleanup-cron:0 17 * * * *}")
    @Transactional
    public void cleanUp() {
        LocalDateTime now = LocalDateTime.now(clock);
        repository.deleteStale(now.minus(window), now);
    }

    static String normalize(String email) {
        String e = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return e.length() > 255 ? e.substring(0, 255) : e;
    }
}
