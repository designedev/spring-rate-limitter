package io.github.designedev.ratelimiter.internal;

final class NoOpPolicyRateLimiter implements PolicyRateLimiter {

    @Override
    public void consume(String subjectKey) {
        // no-op
    }
}

