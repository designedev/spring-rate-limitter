package io.github.designedev.ratelimiter.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.designedev.ratelimiter.config.RateLimiterProperties;
import io.github.designedev.ratelimiter.config.RateLimiterProperties.BandwidthProperties;
import io.github.designedev.ratelimiter.config.RateLimiterProperties.PolicyProperties;
import io.github.designedev.ratelimiter.config.RateLimiterProperties.RefillStyle;
import io.github.designedev.ratelimiter.exception.RateLimitConfigurationException;
import io.github.designedev.ratelimiter.exception.RateLimitExceededException;
import io.github.designedev.ratelimiter.exception.RateLimitKeyResolutionException;
import io.github.designedev.ratelimiter.resolver.ClientIpResolver;
import io.github.designedev.ratelimiter.resolver.RateLimitUserIdResolver;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class RateLimitManagerTest {

    @Test
    void sameCompositeIdentitySharesOneBucket() {
        RateLimitManager manager = localManager(
                request -> request.getHeader("X-Client-Ip"),
                request -> request.getHeader("X-User-Id"),
                2,
                2,
                Duration.ofHours(1)
        );

        MockHttpServletRequest request = request("10.0.0.1", "alice");

        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatThrownBy(() -> manager.consume("demo", request))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void ipOnlyIdentityStillConsumesBucket() {
        RateLimitManager manager = localManager(
                request -> request.getHeader("X-Client-Ip"),
                request -> null,
                1,
                1,
                Duration.ofHours(1)
        );

        MockHttpServletRequest request = request("10.0.0.1", null);

        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatThrownBy(() -> manager.consume("demo", request))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void userOnlyIdentityStillConsumesBucket() {
        RateLimitManager manager = localManager(
                request -> null,
                request -> request.getHeader("X-User-Id"),
                1,
                1,
                Duration.ofHours(1)
        );

        MockHttpServletRequest request = request(null, "alice");

        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatThrownBy(() -> manager.consume("demo", request))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void missingIpAndUserIdFailsClosed() {
        RateLimitManager manager = localManager(
                request -> null,
                request -> null,
                1,
                1,
                Duration.ofHours(1)
        );

        assertThatThrownBy(() -> manager.consume("demo", new MockHttpServletRequest()))
                .isInstanceOf(RateLimitKeyResolutionException.class);
    }

    @Test
    void multipleBandwidthsHonorShortBurstLimit() {
        RateLimiterProperties properties = new RateLimiterProperties();
        PolicyProperties policy = new PolicyProperties();
        policy.setTokensPerConsume(1);
        policy.getBandwidths().add(bandwidth(2, 2, Duration.ofSeconds(1), RefillStyle.GREEDY));
        policy.getBandwidths().add(bandwidth(100, 100, Duration.ofHours(1), RefillStyle.GREEDY));
        properties.getPolicies().put("demo", policy);

        RateLimitManager manager = RateLimitManager.create(
                properties,
                request -> request.getHeader("X-Client-Ip"),
                request -> request.getHeader("X-User-Id"),
                null
        );

        MockHttpServletRequest request = request("10.0.0.1", "alice");

        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatThrownBy(() -> manager.consume("demo", request))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void whitelistedIpBypassesConsumption() {
        RateLimiterProperties properties = new RateLimiterProperties();
        properties.setWhitelist(List.of("10.0.0.0/8", "127.0.0.1"));

        PolicyProperties policy = new PolicyProperties();
        policy.setTokensPerConsume(1);
        policy.getBandwidths().add(bandwidth(1, 1, Duration.ofHours(1), RefillStyle.GREEDY));
        properties.getPolicies().put("demo", policy);

        RateLimitManager manager = RateLimitManager.create(
                properties,
                request -> request.getHeader("X-Client-Ip"),
                request -> request.getHeader("X-User-Id"),
                null
        );

        MockHttpServletRequest request = request("10.0.0.42", "alice");

        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
    }

    @Test
    void invalidWhitelistEntryFailsFast() {
        RateLimiterProperties properties = new RateLimiterProperties();
        properties.setWhitelist(List.of("invalid-entry/abc"));

        PolicyProperties policy = new PolicyProperties();
        policy.setTokensPerConsume(1);
        policy.getBandwidths().add(bandwidth(1, 1, Duration.ofHours(1), RefillStyle.GREEDY));
        properties.getPolicies().put("demo", policy);

        assertThatThrownBy(() -> RateLimitManager.create(
                properties,
                request -> request.getHeader("X-Client-Ip"),
                request -> request.getHeader("X-User-Id"),
                null
        )).isInstanceOf(RateLimitConfigurationException.class);
    }

    @Test
    void blockedRequestExposesRetryAfterMetadata() {
        RateLimitManager manager = localManager(
                request -> request.getHeader("X-Client-Ip"),
                request -> request.getHeader("X-User-Id"),
                1,
                1,
                Duration.ofHours(1)
        );

        MockHttpServletRequest request = request("10.0.0.1", "alice");

        assertThatCode(() -> manager.consume("demo", request)).doesNotThrowAnyException();
        assertThatThrownBy(() -> manager.consume("demo", request))
                .isInstanceOfSatisfying(RateLimitExceededException.class, exception -> {
                    org.assertj.core.api.Assertions.assertThat(exception.getPolicyName()).isEqualTo("demo");
                    org.assertj.core.api.Assertions.assertThat(exception.getRetryAfterSeconds()).isGreaterThan(0L);
                });
    }

    private static RateLimitManager localManager(
            ClientIpResolver clientIpResolver,
            RateLimitUserIdResolver userIdResolver,
            long capacity,
            long refillTokens,
            Duration period
    ) {
        RateLimiterProperties properties = new RateLimiterProperties();
        PolicyProperties policy = new PolicyProperties();
        policy.setTokensPerConsume(1);
        policy.getBandwidths().add(bandwidth(capacity, refillTokens, period, RefillStyle.GREEDY));
        properties.getPolicies().put("demo", policy);

        return RateLimitManager.create(properties, clientIpResolver, userIdResolver, null);
    }

    private static BandwidthProperties bandwidth(long capacity, long refillTokens, Duration period, RefillStyle refillStyle) {
        BandwidthProperties bandwidth = new BandwidthProperties();
        bandwidth.setCapacity(capacity);
        bandwidth.setRefillTokens(refillTokens);
        bandwidth.setPeriod(period);
        bandwidth.setRefillStyle(refillStyle);
        return bandwidth;
    }

    private static MockHttpServletRequest request(String ip, String userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (ip != null) {
            request.addHeader("X-Client-Ip", ip);
        }
        if (userId != null) {
            request.addHeader("X-User-Id", userId);
        }
        return request;
    }
}
