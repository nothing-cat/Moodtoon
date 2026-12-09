package com.moodtoon.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptServiceTest {
    private final TestClock clock = new TestClock();
    private final LoginAttemptService attempts = new LoginAttemptService(clock);

    @Test
    void tenthFailureStartsLockout() {
        failNineTimes("reader");
        assertDoesNotThrow(() -> attempts.checkAllowed("reader"));
        assertLimited(() -> attempts.recordFailure("reader"));
        assertLimited(() -> attempts.checkAllowed("reader"));
    }

    @Test
    void retryDuringLockoutDoesNotExtendIt() {
        lock("reader");
        clock.advance(Duration.ofMinutes(4));
        assertLimited(() -> attempts.recordFailure("reader"));
        clock.advance(Duration.ofSeconds(59));
        assertLimited(() -> attempts.checkAllowed("reader"));
        clock.advance(Duration.ofSeconds(1));
        assertDoesNotThrow(() -> attempts.checkAllowed("reader"));
        failNineTimes("reader");
    }

    @Test
    void failuresExactlyFifteenMinutesOldNoLongerCount() {
        failNineTimes("reader");
        clock.advance(Duration.ofMinutes(15));
        assertDoesNotThrow(() -> attempts.recordFailure("reader"));
        assertDoesNotThrow(() -> attempts.checkAllowed("reader"));
    }

    @Test
    void recentFailuresRemainWhenOlderFailuresExpire() {
        attempts.recordFailure("reader");
        clock.advance(Duration.ofMinutes(1));
        for (int i = 0; i < 8; i++) attempts.recordFailure("reader");
        clock.advance(Duration.ofMinutes(14));
        assertDoesNotThrow(() -> attempts.recordFailure("reader"));
        assertLimited(() -> attempts.recordFailure("reader"));
    }

    @Test
    void successResetsFailuresBeforeLockout() {
        failNineTimes("reader");
        attempts.recordSuccess("reader");
        failNineTimes("reader");
        assertDoesNotThrow(() -> attempts.checkAllowed("reader"));
    }

    @Test
    void lateSuccessfulVerificationCannotClearAnActiveLockout() {
        attempts.checkAllowed("reader");
        lock("reader");
        assertLimited(() -> attempts.recordSuccess("reader"));
        assertLimited(() -> attempts.checkAllowed("reader"));
    }

    @Test
    void anotherUserIsNotLockedOut() {
        lock("reader");
        assertDoesNotThrow(() -> attempts.checkAllowed("other"));
        assertDoesNotThrow(() -> attempts.recordFailure("other"));
    }

    private void failNineTimes(String username) {
        for (int i = 0; i < 9; i++) attempts.recordFailure(username);
    }

    private void lock(String username) {
        failNineTimes(username);
        assertLimited(() -> attempts.recordFailure(username));
    }

    private static void assertLimited(org.junit.jupiter.api.function.Executable action) {
        assertEquals(429, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }

    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-12-09T00:00:00Z");
        void advance(Duration duration) { now = now.plus(duration); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        @Override public Instant instant() { return now; }
    }
}
