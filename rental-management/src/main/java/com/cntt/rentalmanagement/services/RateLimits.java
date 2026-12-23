package com.cntt.rentalmanagement.services;

import com.cntt.rentalmanagement.exception.RateLimitExceeded;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.TimeMeter;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;
import java.util.function.Supplier;

@Service
public class RateLimits {
    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .maximumSize(20_000)
            .expireAfterAccess(Duration.ofMinutes(10))
            .build();
    private final TimeMeter clock;

    public RateLimits() {
        this(TimeMeter.SYSTEM_NANOTIME);
    }

    RateLimits(TimeMeter clock) {
        this.clock = clock;
    }

    // Keep the previous per-IP rates and initial bursts (one request plus Nginx burst).
    public void loginFrom(String ip) {
        consume("login:ip:" + ip, 6, 10);
    }

    public void mailFrom(String ip, String account) {
        consume("mail:ip:" + ip, 4, 5);
        if (account != null) {
            consume("mail:account:" + account, 5, 5);
        }
    }

    public void uploadFrom(String ip, String account) {
        consume("upload:ip:" + ip, 6, 20);
        if (account != null) {
            consume("upload:account:" + account, 20, 20);
        }
    }

    public String login(String email, Supplier<String> authenticate) {
        // Reserve before authentication so simultaneous attempts cannot all pass the check.
        Bucket failures = consume("login:email:" + normalize(email), 5, 5);
        String token = authenticate.get();
        failures.addTokens(1);
        return token;
    }

    public void accountEmail(String email) {
        consume("auth-mail:" + normalize(email), 3, 3);
    }

    public void contactEmail(String email) {
        consume("contact:" + normalize(email), 3, 3);
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Bucket consume(String key, int capacity, int perMinute) {
        Bucket bucket = buckets.get(key, ignored -> Bucket.builder()
                .withCustomTimePrecision(clock)
                .addLimit(limit -> limit.capacity(capacity).refillGreedy(perMinute, Duration.ofMinutes(1)))
                .build());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            throw new RateLimitExceeded(probe.getNanosToWaitForRefill());
        }
        return bucket;
    }
}
