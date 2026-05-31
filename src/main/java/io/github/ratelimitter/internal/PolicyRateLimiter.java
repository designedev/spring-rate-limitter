package io.github.ratelimitter.internal;

interface PolicyRateLimiter {

    void consume(String subjectKey);
}

