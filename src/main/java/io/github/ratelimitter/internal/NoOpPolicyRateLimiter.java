package io.github.ratelimitter.internal;

final class NoOpPolicyRateLimiter implements PolicyRateLimiter {

    @Override
    public void consume(String subjectKey) {
        // no-op
    }
}

