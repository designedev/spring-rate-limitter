package io.github.designedev.ratelimiter.internal;

import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.designedev.ratelimiter.exception.RateLimitExceededException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

final class RedisPolicyRateLimiter implements PolicyRateLimiter {

    private final ResolvedRateLimitPolicy policy;
    private final ProxyManager<byte[]> proxyManager;

    RedisPolicyRateLimiter(ResolvedRateLimitPolicy policy, ProxyManager<byte[]> proxyManager) {
        this.policy = policy;
        this.proxyManager = proxyManager;
    }

    @Override
    public void consume(String subjectKey) {
        byte[] storageKey = policy.storageKey(subjectKey).getBytes(StandardCharsets.UTF_8);
        ConsumptionProbe probe = proxyManager
                .getProxy(storageKey, () -> policy.bucketConfiguration())
                .tryConsumeAndReturnRemaining(policy.tokensPerConsume());
        if (!probe.isConsumed()) {
            throw new RateLimitExceededException(policy.name(), Duration.ofNanos(probe.getNanosToWaitForRefill()));
        }
    }
}
