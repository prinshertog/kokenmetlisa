package be.freedombox.backend.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Beperkt mislukte logins per gebruikersnaam (in het geheugen).
 * Per IP beperken heeft hier weinig zin: de frontend logt aan de serverkant in, dus alle logins
 * komen van hetzelfde adres. IP-blokkering hoort daarom op Caddy-niveau (bijvoorbeeld fail2ban).
 */
@Component
public class LoginRateLimiter {
    private static final int MAX_TRACKED = 10_000;

    private final int maxFailures;
    private final Duration window;
    private final Clock clock;
    private final ConcurrentHashMap<String, Attempts> attempts = new ConcurrentHashMap<>();

    private record Attempts(int failures, Instant windowStart) {}

    @Autowired
    public LoginRateLimiter(@Value("${login.max-failures:5}") int maxFailures,
                            @Value("${login.window:PT15M}") Duration window) {
        this(maxFailures, window, Clock.systemUTC());
    }

    LoginRateLimiter(int maxFailures, Duration window, Clock clock) {
        this.maxFailures = maxFailures;
        this.window = window;
        this.clock = clock;
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isBlocked(String username) {
        Attempts a = attempts.get(key(username));
        if (a == null) return false;
        if (expired(a)) {
            attempts.remove(key(username), a);
            return false;
        }
        return a.failures() >= maxFailures;
    }

    public void recordFailure(String username) {
        if (attempts.size() >= MAX_TRACKED) cleanup();
        attempts.compute(key(username), (k, a) ->
                a == null || expired(a)
                        ? new Attempts(1, clock.instant())
                        : new Attempts(a.failures() + 1, a.windowStart()));
    }

    public void recordSuccess(String username) {
        attempts.remove(key(username));
    }

    private boolean expired(Attempts a) {
        return a.windowStart().plus(window).isBefore(clock.instant());
    }

    private void cleanup() {
        attempts.entrySet().removeIf(e -> expired(e.getValue()));
        if (attempts.size() >= MAX_TRACKED) attempts.clear();
    }
}
