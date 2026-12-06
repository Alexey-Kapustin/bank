package dev.riverbank.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.stereotype.Component;

/** Prevents the public password reset endpoint from becoming an email flood. */
@Component
public class ResetThrottle {
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final Map<String, Instant> lastRequest = new ConcurrentHashMap<>();

    public boolean allow(String identity) {
        String key = identity.toLowerCase(Locale.ROOT);
        Instant now = Instant.now();
        AtomicBoolean allowed = new AtomicBoolean();
        lastRequest.compute(key, (ignored, previous) -> {
            if (previous == null || previous.plus(WINDOW).isBefore(now)) {
                allowed.set(true);
                return now;
            }
            return previous;
        });
        if (lastRequest.size() > 10_000) {
            lastRequest.entrySet().removeIf(entry -> entry.getValue().plus(WINDOW).isBefore(now));
        }
        return allowed.get();
    }
}
