package io.github.designedev.ratelimiter.internal;

interface PolicyRateLimiter {

    void consume(String subjectKey);
}

