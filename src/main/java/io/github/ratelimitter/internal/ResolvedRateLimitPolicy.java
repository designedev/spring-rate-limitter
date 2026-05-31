package io.github.ratelimitter.internal;

import io.github.bucket4j.BucketConfiguration;
import io.github.ratelimitter.config.RateLimiterProperties.Backend;
import java.time.Duration;
import java.util.List;

record ResolvedRateLimitPolicy(
        String name,
        boolean enabled,
        Backend backend,
        int tokensPerConsume,
        String cacheName,
        Duration bucketStateExpiration,
        Duration localExpirationAfterAccess,
        List<ResolvedRateLimitBandwidth> bandwidths,
        BucketConfiguration bucketConfiguration
) {

    String storageKey(String subjectKey) {
        return cacheName + ":" + name + ":" + subjectKey;
    }
}
