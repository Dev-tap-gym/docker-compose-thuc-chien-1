package com.cntt.rentalmanagement.exception;

public class RateLimitExceeded extends RuntimeException {
    private final long retryAfterSeconds;

    public RateLimitExceeded(long waitNanos) {
        retryAfterSeconds = 1 + (waitNanos - 1) / 1_000_000_000L;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
