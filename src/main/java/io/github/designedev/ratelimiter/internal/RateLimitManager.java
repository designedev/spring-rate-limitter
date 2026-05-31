package io.github.designedev.ratelimiter.internal;

import io.github.bucket4j.BucketConfiguration;
import io.github.designedev.ratelimiter.config.RateLimiterProperties;
import io.github.designedev.ratelimiter.config.RateLimiterProperties.BandwidthProperties;
import io.github.designedev.ratelimiter.config.RateLimiterProperties.Backend;
import io.github.designedev.ratelimiter.exception.RateLimitConfigurationException;
import io.github.designedev.ratelimiter.resolver.ClientIpResolver;
import io.github.designedev.ratelimiter.resolver.RateLimitUserIdResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.util.StringUtils;

public class RateLimitManager {

    private static final String DEFAULT_CACHE_NAME = "ratelimiter";

    private final Map<String, PolicyRateLimiter> policyLimiters;
    private final ClientIpResolver clientIpResolver;
    private final IpWhitelist ipWhitelist;
    private final RateLimitSubjectKeyResolver subjectKeyResolver;

    private RateLimitManager(
            Map<String, PolicyRateLimiter> policyLimiters,
            ClientIpResolver clientIpResolver,
            IpWhitelist ipWhitelist,
            RateLimitSubjectKeyResolver subjectKeyResolver) {
        this.policyLimiters = policyLimiters;
        this.clientIpResolver = clientIpResolver;
        this.ipWhitelist = ipWhitelist;
        this.subjectKeyResolver = subjectKeyResolver;
    }

    public static RateLimitManager create(
            RateLimiterProperties properties,
            ClientIpResolver clientIpResolver,
            RateLimitUserIdResolver userIdResolver,
            RedisProxyManagerFactory redisProxyManagerFactory
    ) {
        Map<String, PolicyRateLimiter> policyLimiters = new LinkedHashMap<>();
        IpWhitelist ipWhitelist = IpWhitelist.from(properties.getWhitelist());

        for (Map.Entry<String, RateLimiterProperties.PolicyProperties> entry : properties.getPolicies().entrySet()) {
            String policyName = entry.getKey();
            RateLimiterProperties.PolicyProperties policyProperties = entry.getValue();
            ResolvedRateLimitPolicy policy = resolvePolicy(policyName, policyProperties);

            PolicyRateLimiter limiter;
            if (!policy.enabled()) {
                limiter = new NoOpPolicyRateLimiter();
            } else if (policy.backend() == Backend.LOCAL) {
                limiter = new LocalPolicyRateLimiter(policy);
            } else {
                if (redisProxyManagerFactory == null) {
                    throw new RateLimitConfigurationException(
                            "Policy '" + policyName + "' requires Redis, but no Lettuce-backed Redis support is available"
                    );
                }
                limiter = new RedisPolicyRateLimiter(policy, redisProxyManagerFactory.getProxyManager(policy.bucketStateExpiration()));
            }
            policyLimiters.put(policyName, limiter);
        }

        return new RateLimitManager(
                Collections.unmodifiableMap(policyLimiters),
                clientIpResolver,
                ipWhitelist,
                new RateLimitSubjectKeyResolver(clientIpResolver, userIdResolver)
        );
    }

    public void consume(String policyName, HttpServletRequest request) {
        PolicyRateLimiter limiter = policyLimiters.get(policyName);
        if (limiter == null) {
            throw new RateLimitConfigurationException("No rate limit policy named '" + policyName + "' is configured");
        }

        String clientIp = clientIpResolver.resolve(request);
        if (ipWhitelist.matches(clientIp)) {
            return;
        }

        limiter.consume(subjectKeyResolver.resolve(clientIp, request));
    }

    static ResolvedRateLimitPolicy resolvePolicy(String policyName, RateLimiterProperties.PolicyProperties policyProperties) {
        if (policyProperties.getTokensPerConsume() < 1) {
            throw new RateLimitConfigurationException(
                    "Policy '" + policyName + "' must declare tokens-per-consume >= 1"
            );
        }

        List<ResolvedRateLimitBandwidth> bandwidths = new ArrayList<>();
        for (BandwidthProperties bandwidthProperties : policyProperties.getBandwidths()) {
            bandwidths.add(resolveBandwidth(policyName, bandwidthProperties));
        }

        if (policyProperties.isEnabled() && bandwidths.isEmpty()) {
            throw new RateLimitConfigurationException(
                    "Policy '" + policyName + "' must declare at least one bandwidth when enabled"
            );
        }

        Duration bucketStateExpiration = bandwidths.isEmpty()
                ? Duration.ofMinutes(1)
                : bandwidths.stream()
                        .map(ResolvedRateLimitBandwidth::fullRefillHorizon)
                        .max(Duration::compareTo)
                        .orElse(Duration.ofMinutes(1));

        Duration localExpirationAfterAccess = policyProperties.getLocalExpirationAfterAccess();
        if (localExpirationAfterAccess == null) {
            localExpirationAfterAccess = bucketStateExpiration;
        }

        String cacheName = StringUtils.hasText(policyProperties.getCacheName())
                ? policyProperties.getCacheName().trim()
                : DEFAULT_CACHE_NAME;

        BucketConfiguration configuration = bandwidths.isEmpty()
                ? null
                : Bucket4jConfigurationSupport.buildConfiguration(bandwidths);

        return new ResolvedRateLimitPolicy(
                policyName,
                policyProperties.isEnabled(),
                policyProperties.getBackend(),
                policyProperties.getTokensPerConsume(),
                cacheName,
                bucketStateExpiration,
                localExpirationAfterAccess,
                List.copyOf(bandwidths),
                configuration
        );
    }

    private static ResolvedRateLimitBandwidth resolveBandwidth(String policyName, BandwidthProperties properties) {
        if (properties.getCapacity() < 1) {
            throw new RateLimitConfigurationException(
                    "Policy '" + policyName + "' must declare bandwidth capacity >= 1"
            );
        }
        long refillTokens = properties.getRefillTokens() == null ? properties.getCapacity() : properties.getRefillTokens();
        if (refillTokens < 1) {
            throw new RateLimitConfigurationException(
                    "Policy '" + policyName + "' must declare refill-tokens >= 1"
            );
        }
        if (properties.getPeriod() == null || properties.getPeriod().isZero() || properties.getPeriod().isNegative()) {
            throw new RateLimitConfigurationException(
                    "Policy '" + policyName + "' must declare a positive bandwidth period"
            );
        }

        return new ResolvedRateLimitBandwidth(
                properties.getCapacity(),
                refillTokens,
                properties.getPeriod(),
                properties.getRefillStyle()
        );
    }
}
