package io.github.designedev.ratelimiter.exception;

import java.time.Duration;

public class RateLimitExceededException extends RuntimeException {

    private final String policyName;
    private final Duration retryAfter;

    public RateLimitExceededException(String message) {
        super(message);
        this.policyName = null;
        this.retryAfter = null;
    }

    public RateLimitExceededException(String policyName, Duration retryAfter) {
        super("Rate limit exceeded for policy '" + policyName + "'");
        this.policyName = policyName;
        this.retryAfter = retryAfter;
    }

    public String getPolicyName() {
        return policyName;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }

    public long getRetryAfterSeconds() {
        if (retryAfter == null || retryAfter.isZero() || retryAfter.isNegative()) {
            return 0L;
        }

        long seconds = retryAfter.getSeconds();
        if (retryAfter.getNano() > 0) {
            seconds += 1L;
        }
        return Math.max(1L, seconds);
    }
}
