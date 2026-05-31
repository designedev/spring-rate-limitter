package io.github.designedev.ratelimiter.internal;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import io.github.designedev.ratelimiter.exception.RateLimitExceededException;
import java.time.Duration;

final class LocalPolicyRateLimiter implements PolicyRateLimiter {

    private final ResolvedRateLimitPolicy policy;
    private final Cache<String, Bucket> buckets;

    LocalPolicyRateLimiter(ResolvedRateLimitPolicy policy) {
        this.policy = policy;
        Duration expiration = policy.localExpirationAfterAccess();
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(expiration)
                .build();
    }

    @Override
    public void consume(String subjectKey) {
        String storageKey = policy.storageKey(subjectKey);
        Bucket bucket = buckets.get(storageKey, key -> Bucket4jConfigurationSupport.buildLocalBucket(policy.bandwidths()));
        if (!bucket.tryConsume(policy.tokensPerConsume())) {
            throw new RateLimitExceededException("Rate limit exceeded for policy '" + policy.name() + "'");
        }
    }
}

