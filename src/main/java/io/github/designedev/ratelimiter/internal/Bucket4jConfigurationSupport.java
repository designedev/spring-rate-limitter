package io.github.designedev.ratelimiter.internal;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import java.util.List;

final class Bucket4jConfigurationSupport {

    private Bucket4jConfigurationSupport() {
    }

    static BucketConfiguration buildConfiguration(List<ResolvedRateLimitBandwidth> bandwidths) {
        var builder = BucketConfiguration.builder();
        for (ResolvedRateLimitBandwidth bandwidth : bandwidths) {
            builder.addLimit(toBandwidth(bandwidth));
        }
        return builder.build();
    }

    static Bucket buildLocalBucket(List<ResolvedRateLimitBandwidth> bandwidths) {
        var builder = Bucket.builder();
        for (ResolvedRateLimitBandwidth bandwidth : bandwidths) {
            builder.addLimit(toBandwidth(bandwidth));
        }
        return builder.build();
    }

    private static Bandwidth toBandwidth(ResolvedRateLimitBandwidth bandwidth) {
        Refill refill = switch (bandwidth.refillStyle()) {
            case GREEDY -> Refill.greedy(bandwidth.refillTokens(), bandwidth.period());
            case INTERVALLY -> Refill.intervally(bandwidth.refillTokens(), bandwidth.period());
        };
        return Bandwidth.classic(bandwidth.capacity(), refill);
    }
}
