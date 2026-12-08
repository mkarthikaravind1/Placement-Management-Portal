package com.placement.portal.service;

import com.placement.portal.entity.LoginAttempt;
import com.placement.portal.repository.LoginAttemptRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// The lockout rule (5 failures in 15 minutes -> locked for 15 minutes) with a clock the test moves
class LoginAttemptServiceTest {

    private final Map<String, LoginAttempt> rows = new HashMap<>();
    private MutableClock clock;
    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        LoginAttemptRepository repository = mock(LoginAttemptRepository.class);
        when(repository.findByAccountTypeAndEmail(anyString(), anyString()))
                .thenAnswer(inv -> Optional.ofNullable(rows.get(inv.getArgument(0) + "|" + inv.getArgument(1))));
        when(repository.saveAndFlush(any(LoginAttempt.class))).thenAnswer(inv -> {
            LoginAttempt a = inv.getArgument(0);
            rows.put(a.getAccountType() + "|" + a.getEmail(), a);
            return a;
        });
        when(repository.deleteByAccountTypeAndEmail(anyString(), anyString()))
                .thenAnswer(inv -> rows.remove(inv.getArgument(0) + "|" + inv.getArgument(1)) == null ? 0 : 1);
        clock = new MutableClock(Instant.parse("2026-12-08T10:00:00Z"));
        service = new LoginAttemptService(repository, clock, 5, 15, 15);
    }

    private void fail(int times, String email) {
        for (int i = 0; i < times; i++) {
            service.recordFailure("STUDENT", email);
        }
    }

    @Test
    void fourFailuresDoNotLockTheFifthDoes() {
        fail(4, "asha@test.local");
        assertTrue(service.lockedUntil("STUDENT", "asha@test.local").isEmpty());
        assertTrue(service.recordFailure("STUDENT", "asha@test.local"));
        assertTrue(service.lockedUntil("STUDENT", "asha@test.local").isPresent());
    }

    @Test
    void emailIsMatchedWithoutCaseOrSpaces() {
        fail(5, "  Asha@Test.Local ");
        assertTrue(service.lockedUntil("STUDENT", "asha@test.local").isPresent());
    }

    @Test
    void lockIsPerLoginArea() {
        fail(5, "asha@test.local");
        assertTrue(service.lockedUntil("ADMIN", "asha@test.local").isEmpty());
    }

    @Test
    void lockEndsAfterFifteenMinutesAndCountingStartsAgain() {
        fail(5, "asha@test.local");
        clock.advance(Duration.ofMinutes(14));
        assertTrue(service.lockedUntil("STUDENT", "asha@test.local").isPresent());
        clock.advance(Duration.ofMinutes(2));
        assertTrue(service.lockedUntil("STUDENT", "asha@test.local").isEmpty());
        assertFalse(service.recordFailure("STUDENT", "asha@test.local"));
        assertEquals(1, rows.get("STUDENT|asha@test.local").getFailures());
    }

    @Test
    void failuresOutsideTheWindowDoNotAddUp() {
        fail(4, "asha@test.local");
        clock.advance(Duration.ofMinutes(16));
        assertFalse(service.recordFailure("STUDENT", "asha@test.local"));
        assertEquals(1, rows.get("STUDENT|asha@test.local").getFailures());
    }

    @Test
    void successfulLoginClearsTheCount() {
        fail(4, "asha@test.local");
        service.recordSuccess("STUDENT", "asha@test.local");
        assertFalse(service.recordFailure("STUDENT", "asha@test.local"));
        assertTrue(service.lockedUntil("STUDENT", "asha@test.local").isEmpty());
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
