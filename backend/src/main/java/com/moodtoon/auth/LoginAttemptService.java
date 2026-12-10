package com.moodtoon.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LoginAttemptService {
    private static final int FAILURE_LIMIT = 10;
    private static final int MAX_TRACKED_USERNAMES = 10_000;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Duration LOCKOUT = Duration.ofMinutes(5);
    private static final Duration CLEANUP_INTERVAL = Duration.ofMinutes(1);

    private final Clock clock;
    private final Map<String, Attempts> attemptsByUsername = new HashMap<>();
    private Instant nextCleanup = Instant.MIN;

    private static final class Attempts {
        private final ArrayDeque<Instant> failures = new ArrayDeque<>();
        private Instant lockedUntil;

        private boolean expired(Instant now) {
            if (lockedUntil != null) return !now.isBefore(lockedUntil);
            return failures.isEmpty() || !failures.getLast().isAfter(now.minus(WINDOW));
        }
    }

    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public synchronized void checkAllowed(String username) {
        Instant now = clock.instant();
        Attempts attempts = currentAttempts(username, now);
        if (attempts == null && attemptsByUsername.size() >= MAX_TRACKED_USERNAMES) {
            throw limited();
        }
    }

    public synchronized void recordFailure(String username) {
        Instant now = clock.instant();
        Attempts attempts = currentAttempts(username, now);
        if (attempts == null) {
            if (attemptsByUsername.size() >= MAX_TRACKED_USERNAMES) throw limited();
            attempts = new Attempts();
            attemptsByUsername.put(username, attempts);
        }

        Instant cutoff = now.minus(WINDOW);
        while (!attempts.failures.isEmpty() && !attempts.failures.getFirst().isAfter(cutoff)) {
            attempts.failures.removeFirst();
        }
        attempts.failures.addLast(now);
        if (attempts.failures.size() >= FAILURE_LIMIT) {
            attempts.lockedUntil = now.plus(LOCKOUT);
            attempts.failures.clear();
            throw limited();
        }
    }

    public synchronized void recordSuccess(String username) {
        // A concurrent failed request may have started a lockout during password verification.
        currentAttempts(username, clock.instant());
        attemptsByUsername.remove(username);
    }

    private Attempts currentAttempts(String username, Instant now) {
        if (!now.isBefore(nextCleanup)) {
            attemptsByUsername.values().removeIf(entry -> entry.expired(now));
            nextCleanup = now.plus(CLEANUP_INTERVAL);
        }
        Attempts attempts = attemptsByUsername.get(username);
        if (attempts == null) return null;
        if (attempts.expired(now)) {
            attemptsByUsername.remove(username);
            return null;
        }
        if (attempts.lockedUntil != null) throw limited();
        return attempts;
    }

    private static ResponseStatusException limited() {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
            "로그인 시도가 너무 많습니다. 잠시 후 다시 시도해 주세요.");
    }
}
