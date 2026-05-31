package io.github.designedev.ratelimiter.internal;

import io.github.designedev.ratelimiter.config.RateLimiterProperties.RefillStyle;
import java.time.Duration;

record ResolvedRateLimitBandwidth(long capacity, long refillTokens, Duration period, RefillStyle refillStyle) {

    Duration fullRefillHorizon() {
        long refillSteps = Math.max(1L, (capacity + refillTokens - 1L) / refillTokens);
        return period.multipliedBy(refillSteps);
    }
}

